package br.com.frxcode.frxworld.guerra;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.guerra.Balanco.Tipo;
import br.com.frxcode.frxworld.guerra.ReinoJogador.Estrutura;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Invasão de saqueadores a um reino (Fatia 2): o teste da defesa, sem outro jogador do outro lado.
 *  - Só acontece com alguém dentro do reino. Se o reino esvaziar, a invasão é anulada, sem prêmio e sem perda.
 *  - 30 s de aviso; depois três ondas que chegam por um dos lados. Com Muralha, os portões fecham e os saqueadores
 *    precisam derrubar o portão daquele lado antes de entrar.
 *  - Lá dentro eles vão ao Castelo: perto do Coração, tiram vida dele. Coração zerado = derrota (levam parte dos recursos).
 *  - Defendem: as tropas (saem de verdade para lutar, e quem morre é perdido), as Torres de Arqueiros e o próprio jogador.
 *  - Vencer as três ondas dá FRX-Coin (só nas duas primeiras invasões de treino do dia).
 */
public final class Invasao {
    static final String TAG_INIMIGO = "frx_gr_inimigo", TAG_SOLDADO = "frx_gr_soldado";
    private static final int AVISO_S = 30, ENTRE_ONDAS_S = 12, LIMITE_S = 12 * 60;

    static final class Estado {
        final UUID reino;
        final int forca;
        final boolean comPremio;
        boolean automatica;
        /** Guerra entre reinos: quem ataca (null numa invasão de monstros), se é guerra de teste e o tipo de cada soldado atacante. */
        UUID atacante;
        boolean teste;
        final Map<UUID, Integer> tipoMob = new HashMap<>();
        /** Decoração que as tropas e os saqueadores abriram para passar: volta inteira no fim. */
        final Map<BlockPos, Object[]> quebrados = new java.util.LinkedHashMap<>();
        final Map<UUID, double[]> ultima = new HashMap<>();
        final List<UUID> montarias = new ArrayList<>();
        /** Ordem do Comandante às tropas da casa, e quem já chamou a Guarda Real nesta batalha. */
        int ordem;
        double ordemX, ordemZ;
        /** Guerra: o coração de cada estrutura (id → {vida, vida máxima}), a tropa que defendia no começo, quantos caíram e o líder. */
        final Map<Integer, double[]> coracoes = new java.util.LinkedHashMap<>();
        int defInicial, defMortos;
        boolean liderVisto, liderMorto;
        final Map<UUID, double[]> retratoPos = new HashMap<>();
        final java.util.Set<UUID> guardaReal = new java.util.HashSet<>();
        int fase;            // 0 aviso, 1 lutando, 2 entre ondas
        int onda;
        long proxima, comecou;
        int lado;            // portão atacado: 0 sul, 1 norte, 2 leste, 3 oeste
        double coracao, coracaoMax, portao, portaoMax;
        boolean temMuralha, portaoAberto;
        final List<UUID> mobs = new ArrayList<>();
        final Map<UUID, Integer> soldados = new HashMap<>();
        final ServerBossEvent barra = new ServerBossEvent(Component.literal("Invasão"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        int relogio;
        /** Quanto o Coração do Castelo já perdeu neste segundo (há um teto, para dar tempo de reagir). */
        double coracaoNoPasso;
        /** Guerra: tropas do atacante que ainda não foram soltas no campo, e se ele já soltou o primeiro grupo. */
        int[] reserva;
        boolean posicionou;
        /** Vigias no topo das torres durante a batalha (os figurantes do dia a dia saem de cena quando ela começa). */
        final List<UUID> vigias = new ArrayList<>();
        /** Distância do "ticket" que mantém a área do reino carregada durante a batalha (0 = nenhum). */
        int ticket;

        Estado(UUID reino, int forca, boolean comPremio) { this.reino = reino; this.forca = forca; this.comPremio = comPremio; }
    }

    private static final Map<UUID, Estado> ATIVAS = new HashMap<>();
    /** Tropas que saíram para atacar outro reino: não defendem o próprio enquanto estão fora. */
    private static final Map<UUID, int[]> FORA = new HashMap<>();
    private static final int AVISO_GUERRA_S = 45;   // tempo para o atacante olhar o reino de cima e posicionar as tropas

    /** O reino está atacando alguém agora? */
    public static boolean atacando(UUID reino) { for (Estado e : ATIVAS.values()) if (reino.equals(e.atacante)) return true; return false; }
    public static boolean guerra(UUID defensor) { Estado e = ATIVAS.get(defensor); return e != null && e.atacante != null; }

    /**
     * Guerra entre reinos: o exército de {@code atk} marcha contra {@code def}. O dono atacante vai junto e aparece no
     * acampamento de cerco, do lado de fora do portão atacado. Devolve o motivo de não poder, ou null se começou.
     */
    public static String atacar(ServerLevel n, ReinoJogador atk, ReinoJogador def, ServerPlayer p) {
        if (ATIVAS.containsKey(def.dono)) return "Esse reino já está em batalha.";
        if (ATIVAS.containsKey(atk.dono)) return "Seu reino está em batalha: resolva isso primeiro.";
        if (atacando(atk.dono)) return "Seu exército já está em outra batalha.";
        if (def.castelo() == null) return "Esse reino não tem Castelo.";
        int[] vai = new int[atk.tropas.length];
        int total = 0;
        for (int t = 0; t < vai.length; t++) { vai[t] = Math.min(atk.tropas[t], Balanco.maxSoldados(atk.nivelCastelo()) - total); total += vai[t]; }
        if (total == 0) return "Você não tem tropas para marchar.";
        Estado e = new Estado(def.dono, 1, false);
        e.atacante = atk.dono;
        e.teste = Ajustes.guerraTeste;
        e.fase = 0;
        e.comecou = System.currentTimeMillis();
        e.proxima = e.comecou + AVISO_GUERRA_S * 1000L;
        e.coracaoMax = e.coracao = Balanco.vidaCoracao(def.nivelCastelo());
        Estrutura m = def.muralha();
        e.temMuralha = m != null && m.nivel > 0 && !m.emObra();
        e.portaoMax = e.temMuralha ? Balanco.vidaPortao(m.nivel) : 0;
        escolherLado(def, e, n.random.nextInt(4));   // vale se o tempo acabar sem nenhum grupo solto; o primeiro grupo solto decide o portão
        e.reserva = vai.clone();
        ATIVAS.put(def.dono, e);
        segurarArea(n, def, e, true);
        FORA.put(atk.dono, vai);
        // o atacante chega voando, afastado, e vê o reino de cima para escolher de onde as tropas partem
        int longe = def.lote() / 2 + 34;
        GuerraReinos.entrarCerco(p);
        p.teleportTo(n, def.cx() + 0.5 + (e.lado == 2 ? longe : e.lado == 3 ? -longe : 0), Terra.CHAO + 28, def.cz() + 0.5 + (e.lado == 0 ? longe : e.lado == 1 ? -longe : 0), e.lado == 0 ? 180 : e.lado == 1 ? 0 : e.lado == 2 ? 90 : -90, 38);
        String[] lados = {"sul", "norte", "leste", "oeste"};
        String teste = e.teste ? " (Guerra de teste: ninguém perde recursos.)" : "";
        p.displayClientMessage(Component.literal("⚔ Cerco ao reino de " + def.nome + ": você tem " + AVISO_GUERRA_S + " segundos para posicionar " + total + " soldados. Voe, olhe para o chão do lado de fora do reino e use a barra de habilidades: 1ª tecla solta o próximo grupo ali · 2ª solta todas · 3ª desce você para lutar. O primeiro grupo decide o portão atacado. Tropa que ficar na reserva volta inteira." + teste).withStyle(ChatFormatting.GOLD), false);
        avisar(n, def, "⚔ O reino de " + atk.nome + " está cercando o reino! O ataque começa em até " + AVISO_GUERRA_S + " segundos." + teste, ChatFormatting.RED);
        ServerPlayer dono = n.getServer().getPlayerList().getPlayer(def.dono);
        if (dono != null && !GuerraReinos.noReino(dono, def)) dono.displayClientMessage(Component.literal("⚔ Seu reino está sendo atacado por " + atk.nome + "! Use /reino para ir defender." + teste).withStyle(ChatFormatting.RED), false);
        for (ServerPlayer x : n.players()) if (GuerraReinos.noReino(x, def)) x.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2f, 0.8f);
        FrxWorld.LOG.info("Guerra dos Reinos: {} atacou {} com {} soldados{}.", atk.nome, def.nome, total, e.teste ? " (teste)" : "");
        registrar(n, e, "começou: " + atk.nome + " (Castelo " + atk.nivelCastelo() + ") cerca o reino com " + tropasTxt(vai) + (e.teste ? " · guerra de teste" : "") + " · defesa: " + tropasTxt(def.tropas) + ", portão " + (e.temMuralha ? (int) e.portao + " de vida" : "sem muralha") + ", Coração " + (int) e.coracao);
        return null;
    }

    /** Força de um soldado conforme o tipo e o Quartel do reino dele. */
    private static void armar(Mob m, Balanco.Tropa t, int quartel, double fraco) {
        AttributeInstance v = m.getAttribute(Attributes.MAX_HEALTH), d = m.getAttribute(Attributes.ATTACK_DAMAGE), vel = m.getAttribute(Attributes.MOVEMENT_SPEED);
        int o = t.ordinal();
        if (v != null) v.setBaseValue((20 + 4 * quartel) * Balanco.TROPA_VIDA[o] * fraco);
        if (d != null) d.setBaseValue((2 + 0.5 * quartel) * Balanco.TROPA_DANO[o] * fraco);
        if (vel != null && Balanco.TROPA_VEL[o] != 1.0) vel.setBaseValue(vel.getBaseValue() * Balanco.TROPA_VEL[o]);
        m.setHealth(m.getMaxHealth());
        m.setPersistenceRequired();
    }

    /** O exército atacante aparece no acampamento de cerco, do lado de fora do portão. */
    private static void escolherLado(ReinoJogador def, Estado e, int lado) {
        e.lado = lado;
        e.portao = e.portaoMax;
        e.portaoAberto = !e.temMuralha;
        if (e.temMuralha && (def.portoesQuebrados & (1 << lado)) != 0) { e.portao = 0; e.portaoAberto = true; }
    }

    private static String reservaTxt(Estado e) { return e.reserva == null ? "nenhuma" : tropasTxt(e.reserva); }
    private static int reservaTotal(Estado e) { int t = 0; if (e.reserva != null) for (int v : e.reserva) t += v; return t; }

    /**
     * Solta no campo as tropas da reserva do atacante, em fileiras a partir do ponto (px, pz), que fica fora do reino.
     * {@code tipo} -1 solta todas. O primeiro grupo solto decide o portão atacado (o do lado em que ele foi posto).
     * Devolve quantos soldados entraram em campo.
     */
    private static int soltar(ServerLevel n, ReinoJogador def, Estado e, int tipo, double px, double pz) {
        ReinoJogador atk = GuerraReinos.reino(e.atacante);
        if (atk == null || e.reserva == null) return 0;
        double ddx = px - def.cx() - 0.5, ddz = pz - def.cz() - 0.5;
        boolean eixoZ = Math.abs(ddz) >= Math.abs(ddx);
        if (!e.posicionou) { escolherLado(def, e, eixoZ ? (ddz > 0 ? 0 : 1) : (ddx > 0 ? 2 : 3)); e.posicionou = true; }
        e.onda = Balanco.ONDAS;   // na guerra há uma leva só
        int quartel = Math.max(1, atk.nivelQuartel()), i = 0, sinal = (eixoZ ? ddz : ddx) > 0 ? 1 : -1;
        for (Balanco.Tropa t : Balanco.Tropa.values()) {
            if (tipo >= 0 && t.ordinal() != tipo) continue;
            int quantos = Math.min(e.reserva[t.ordinal()], atk.tropas[t.ordinal()]);
            e.reserva[t.ordinal()] = 0;
            for (int k = 0; k < quantos; k++, i++) {
                int lx = (i % 6 - 3) * 2 + 1, lz = (i / 6) * 2 * sinal;
                int x = (int) Math.floor(px) + (eixoZ ? lx : lz), z = (int) Math.floor(pz) + (eixoZ ? lz : lx);
                Mob m = GuerraReinos.soldado(n, t, atk.nivelCastelo(), x, z);
                if (m == null) continue;
                GuerraReinos.vestir(m, atk, t, k);
                armar(m, t, quartel, atk.moral());
                m.setCustomName(Component.literal(t.nome + " de " + atk.nome).withStyle(ChatFormatting.RED));
                m.addTag(Terra.TAG); m.addTag(TAG_INIMIGO);
                GuerraReinos.MOBS_VIVOS.add(m.getUUID());
                n.addFreshEntity(m);
                e.mobs.add(m.getUUID());
                e.tipoMob.put(m.getUUID(), t.ordinal());
                if (t == Balanco.Tropa.CAVALEIRO) montar(n, e, m, quartel);
            }
        }
        if (i > 0) {
            String[] lados = {"sul", "norte", "leste", "oeste"};
            avisar(n, def, "⚔ " + i + " soldados de " + atk.nome + " entraram em campo. Portão atacado: " + lados[e.lado] + ".", ChatFormatting.RED);
            n.playSound(null, BlockPos.containing(px, Terra.CHAO + 2, pz), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3f, 0.8f);
            registrar(n, e, "atacante soltou " + i + " soldados em " + (int) ddx + "," + (int) ddz + " (a partir do Castelo) · portão " + lados[e.lado] + " · reserva: " + reservaTxt(e));
        }
        return i;
    }

    /** Mantém a área do reino carregada durante a batalha. */
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> TICKET =
            net.minecraft.server.level.TicketType.create("frx_batalha", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));

    /**
     * Segura (ou solta) a área do reino durante a batalha: todos os chunks do terreno e da faixa de fora, onde os saqueadores
     * nascem e o atacante solta as tropas, ficam ativos mesmo longe do jogador. Sem isso, monstro e soldado a mais de 128 blocos
     * do jogador (a distância de simulação do servidor) paravam no lugar, sem andar nem lutar: em 02/12 uma invasão ficou 10
     * minutos travada do lado de fora do portão leste, e quem estava no Castelo não via ninguém.
     */
    private static void segurarArea(ServerLevel n, ReinoJogador r, Estado e, boolean segurar) {
        try {
            net.minecraft.world.level.ChunkPos c = new net.minecraft.world.level.ChunkPos(new BlockPos(r.cx(), 0, r.cz()));
            if (segurar && e.ticket == 0) {
                e.ticket = Math.min(30, (r.lote() / 2 + 60) / 16 + 3);   // os chunks até (distância − 2) do centro ficam com monstros ativos
                n.getChunkSource().addRegionTicket(TICKET, c, e.ticket, c);
            } else if (!segurar && e.ticket > 0) {
                n.getChunkSource().removeRegionTicket(TICKET, c, e.ticket, c);
                e.ticket = 0;
            }
        } catch (Exception ex) { FrxWorld.LOG.warn("Guerra dos Reinos: não consegui {} a área do reino {}: {}", segurar ? "segurar" : "soltar", r.nome, ex.toString()); }
    }

    /** O jogador está cercando este reino agora (é o atacante da batalha em andamento)? */
    public static boolean cercando(UUID jogador, ReinoJogador def) {
        Estado e = def == null ? null : ATIVAS.get(def.dono);
        return e != null && jogador.equals(e.atacante);
    }

    /** O ponto serve para soltar tropas: do lado de fora do reino, numa faixa de 3 a 50 blocos da borda do terreno. */
    public static boolean pontoDeCerco(ReinoJogador def, double x, double z) {
        double d = Math.max(Math.abs(x - def.cx() - 0.5), Math.abs(z - def.cz() - 0.5)), borda = def.lote() / 2.0;
        // o hexágono do reino tem 200 blocos do centro à borda: além de 185 o ponto já seria de outro reino
        return d >= borda + 3 && d <= borda + 50 && Math.hypot(x - def.cx() - 0.5, z - def.cz() - 0.5) <= 185;
    }

    /** Linha de ajuda para o atacante que ainda está voando sobre o cerco. */
    public static String dicaDoCerco(ReinoJogador def) {
        Estado e = ATIVAS.get(def.dono);
        if (e == null) return "";
        return reservaTotal(e) > 0 ? "Reserva: " + reservaTxt(e) + " · 1ª tecla solta um grupo onde você olha · 2ª solta todas · 3ª desce você"
                : "Tropas em campo · 3ª tecla de habilidade: descer onde você olha para lutar";
    }

    /**
     * Tecla da barra de habilidades do atacante que está voando sobre o cerco. 1ª: solta o próximo grupo da reserva no ponto
     * olhado. 2ª: solta toda a reserva. 3ª: o líder desce ali (se nada foi solto, a reserva desce com ele).
     * Devolve o aviso a mostrar.
     */
    public static String teclaDoCerco(ServerLevel n, ServerPlayer p, ReinoJogador def, int tecla, BlockPos onde) {
        Estado e = ATIVAS.get(def.dono);
        if (e == null || !p.getUUID().equals(e.atacante)) return null;
        if (tecla > 2) return "1ª tecla: solta o próximo grupo onde você olha · 2ª: solta todas · 3ª: desce você para lutar.";
        if (onde == null || !pontoDeCerco(def, onde.getX() + 0.5, onde.getZ() + 0.5)) return "Olhe para o chão do lado de fora do reino, na faixa em volta dele (o círculo fica verde).";
        double x = onde.getX() + 0.5, z = onde.getZ() + 0.5;
        long agora = System.currentTimeMillis();
        if (tecla == 2) {
            int junto = e.posicionou ? 0 : soltar(n, def, e, -1, x, z);
            int ficou = reservaTotal(e);
            GuerraReinos.sairCerco(p);
            p.teleportTo(n, x, Terra.CHAO + 1, z, p.getYRot(), 0);
            p.fallDistance = 0;
            if (e.fase == 0) e.proxima = agora;
            return "⚔ Você desceu para a luta" + (junto > 0 ? " com " + junto + " soldados" : "") + (ficou > 0 ? ". " + ficou + " soldados ficaram na reserva e voltam inteiros." : ".");
        }
        if (reservaTotal(e) == 0) return "Todas as tropas já estão em campo. 3ª tecla: descer para lutar.";
        int tipo = -1;
        if (tecla == 0) for (int t = 0; t < e.reserva.length; t++) if (e.reserva[t] > 0) { tipo = t; break; }
        int soltos = soltar(n, def, e, tipo, x, z);
        if (e.fase == 0) e.proxima = agora;   // o ataque começa no primeiro grupo solto
        return "⚑ " + soltos + (tecla == 0 && tipo >= 0 ? " " + Balanco.Tropa.values()[tipo].nome : " soldados") + " em campo" + (reservaTotal(e) > 0 ? " · reserva: " + reservaTxt(e) : " · reserva vazia: 3ª tecla desce você");
    }

    private static ServerPlayer dono(ServerLevel n, ReinoJogador noReino, UUID quem) {
        ServerPlayer p = quem == null ? null : n.getServer().getPlayerList().getPlayer(quem);
        return p != null && p.isAlive() && !p.isSpectator() && GuerraReinos.noReino(p, noReino) ? p : null;
    }

    private static final int ARQ = Balanco.Tropa.ARQUEIRO.ordinal(), DRU = Balanco.Tropa.DRUIDA.ordinal(), MAG = Balanco.Tropa.MAGO.ordinal(), ENG = Balanco.Tropa.ENGENHEIRO.ordinal();

    /** Um dos lados de uma batalha: os soldados vivos e o dono, se estiver de pé. atacantes: o lado de quem invade. */
    private static List<LivingEntity> lado(ServerLevel n, ReinoJogador r, Estado e, boolean atacantes) {
        List<LivingEntity> l = new ArrayList<>();
        for (UUID id : atacantes ? e.mobs : e.soldados.keySet()) if (n.getEntity(id) instanceof LivingEntity c && c.isAlive()) l.add(c);
        ServerPlayer heroi = dono(n, r, atacantes ? e.atacante : r.dono);
        if (heroi != null) {
            l.add(heroi);
            // as invocações do herói lutam do lado dele: batem e também apanham
            for (UUID id : br.com.frxcode.frxworld.habilidades.Habilidades.invocadosDe(heroi.getUUID())) if (n.getEntity(id) instanceof LivingEntity c && c.isAlive()) l.add(c);
        }
        return l;
    }

    private static void raio(ServerLevel n, LivingEntity de, LivingEntity ate, net.minecraft.core.particles.ParticleOptions tipo) {
        int passos = 6;
        for (int i = 1; i <= passos; i++) {
            double f = i / (double) passos;
            n.sendParticles(tipo, de.getX() + (ate.getX() - de.getX()) * f, de.getEyeY() + (ate.getY() + 1 - de.getEyeY()) * f, de.getZ() + (ate.getZ() - de.getZ()) * f, 1, 0, 0, 0, 0);
        }
    }

    /** O Druida cura, a cada 2 segundos, o aliado mais ferido a até 8 blocos. */
    private static void curar(ServerLevel n, Estado e, Mob druida, List<LivingEntity> aliados) {
        if (e.relogio % 2 != 0) return;
        LivingEntity pior = null;
        double falta = 0.15;
        for (LivingEntity a : aliados) {
            if (a == druida || druida.distanceToSqr(a) > 64) continue;
            double f = 1 - a.getHealth() / Math.max(1, a.getMaxHealth());
            if (f > falta) { falta = f; pior = a; }
        }
        if (pior == null) return;
        pior.heal(4);
        n.sendParticles(ParticleTypes.HEART, pior.getX(), pior.getY() + pior.getBbHeight() + 0.3, pior.getZ(), 3, 0.3, 0.2, 0.3, 0);
        druida.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    /** O Mago atira a cada 3 segundos, a até 12 blocos, e fere também quem está a 2,5 blocos do alvo. Devolve true se tem alvo. */
    private static boolean magia(ServerLevel n, Estado e, Mob mago, List<LivingEntity> inimigos) {
        LivingEntity alvo = null;
        double melhor = 144;
        for (LivingEntity c : inimigos) { double d2 = mago.distanceToSqr(c); if (d2 < melhor && mago.hasLineOfSight(c)) { melhor = d2; alvo = c; } }
        if (alvo == null) return false;
        mago.getNavigation().stop();
        mago.getLookControl().setLookAt(alvo, 30, 30);
        if (e.relogio % 3 != 0) return true;
        AttributeInstance a = mago.getAttribute(Attributes.ATTACK_DAMAGE);
        float dano = (float) (a == null ? 4 : Math.max(1, a.getValue()));
        raio(n, mago, alvo, ParticleTypes.WITCH);
        n.sendParticles(ParticleTypes.EXPLOSION, alvo.getX(), alvo.getY() + 1, alvo.getZ(), 1, 0, 0, 0, 0);
        n.playSound(null, alvo.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 0.7f, 1.3f);
        mago.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        for (LivingEntity c : inimigos) if (c == alvo || c.distanceToSqr(alvo) <= 6.25) c.hurt(n.damageSources().generic(), c == alvo ? dano : dano * 0.6f);
        return true;
    }

    /**
     * Combate da guerra: os soldados dos dois lados são do mesmo tipo e não se atacam sozinhos, então aqui cada um
     * procura o inimigo mais próximo (até {@code visao} blocos), anda até ele e bate. O arqueiro e o mago atacam de longe,
     * o druida cura. Devolve false se não há inimigo à vista.
     */
    private static boolean lutar(ServerLevel n, ReinoJogador r, Estado e, Mob m, int tipo, boolean ladoAtacante, double visao) {
        List<LivingEntity> inimigos = lado(n, r, e, !ladoAtacante);
        if (tipo == DRU) curar(n, e, m, lado(n, r, e, ladoAtacante));
        if (tipo == MAG && magia(n, e, m, inimigos)) return true;
        boolean arqueiro = tipo == ARQ;
        double melhor = visao * visao;
        LivingEntity alvo = null;
        for (LivingEntity c : inimigos) { double d2 = m.distanceToSqr(c); if (d2 < melhor) { melhor = d2; alvo = c; } }
        if (alvo == null) return false;
        double d = Math.sqrt(melhor), alcance = arqueiro ? 14 : m.isPassenger() ? 3.4 : 2.8;
        m.getLookControl().setLookAt(alvo, 30, 30);
        if (d <= alcance && (!arqueiro || m.hasLineOfSight(alvo))) {
            m.getNavigation().stop();
            if (arqueiro && e.relogio % 2 != 0) return true;
            AttributeInstance a = m.getAttribute(Attributes.ATTACK_DAMAGE);
            double dano = a == null ? 3 : Math.max(1, a.getValue());
            if (arqueiro) { raio(n, m, alvo, ParticleTypes.CRIT); n.playSound(null, m.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 0.8f, 1.1f); }
            m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            alvo.hurt(n.damageSources().generic(), (float) dano);
        } else {
            m.getNavigation().moveTo(alvo, 1.15);
            abrirCaminho(n, r, e, m, alvo.getX(), alvo.getZ());
        }
        return true;
    }

    // ------------------------------------------------------------------ registro das batalhas

    /**
     * Diário das batalhas, em {@code <mundo>/frx_reinos/batalhas.log}: começo, portão, ondas, estruturas destruídas, um retrato
     * a cada 15 segundos (quantos de cada lado, vida do portão e do Coração, quem está parado e onde) e o fim.
     * Serve para entender depois o que aconteceu numa batalha, sem depender de quem estava olhando.
     */
    static void registrar(ServerLevel n, Estado e, String texto) {
        try {
            java.nio.file.Path a = Terra.pasta(n.getServer()).resolve("batalhas.log");
            java.nio.file.Files.createDirectories(a.getParent());
            if (java.nio.file.Files.exists(a) && java.nio.file.Files.size(a) > 4_000_000) java.nio.file.Files.move(a, a.resolveSibling("batalhas-antigo.log"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            ReinoJogador r = GuerraReinos.reino(e.reino);
            String linha = java.time.LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo")).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm:ss"))
                    + " [" + (e.atacante != null ? "guerra" : e.automatica ? "invasão do dia" : "invasão") + " em " + (r == null ? "?" : r.nome) + "] " + texto + "\n";
            java.nio.file.Files.writeString(a, linha, java.nio.charset.StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignorado) { }
    }

    private static String tropasTxt(int[] t) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length; i++) if (t[i] > 0) b.append(b.length() > 0 ? ", " : "").append(t[i]).append(' ').append(Balanco.Tropa.values()[i].nome);
        return b.length() == 0 ? "nenhuma" : b.toString();
    }

    /** Retrato da batalha para o diário. Quem não saiu do lugar desde o último retrato aparece como parado, com a posição. */
    private static void retrato(ServerLevel n, ReinoJogador r, Estado e) {
        StringBuilder parados = new StringBuilder();
        int qtd = 0;
        for (int lado = 0; lado < 2; lado++) for (UUID id : lado == 0 ? e.mobs : e.soldados.keySet()) {
            if (!(n.getEntity(id) instanceof Mob m)) continue;
            double[] antes = e.retratoPos.put(id, new double[]{m.getX(), m.getZ()});
            if (antes == null || (m.getX() - antes[0]) * (m.getX() - antes[0]) + (m.getZ() - antes[1]) * (m.getZ() - antes[1]) > 1) continue;
            qtd++;
            if (qtd <= 8) parados.append(parados.length() > 0 ? "; " : "").append(lado == 0 ? "atacante" : "defensor").append(" em ").append((int) (m.getX() - r.cx())).append(',').append((int) (m.getZ() - r.cz()));
        }
        registrar(n, e, "retrato: " + (e.atacante != null ? "" : "onda " + e.onda + " · ") + e.mobs.size() + " atacantes · " + e.soldados.size() + " defensores · portão " + (e.temMuralha ? (e.portaoAberto ? "caído" : (int) Math.max(0, e.portao) + "/" + (int) e.portaoMax) : "sem muralha")
                + " · Coração " + (int) Math.max(0, e.coracao) + "/" + (int) e.coracaoMax + (e.atacante != null ? " · " + (int) Math.round(destruido(e) * 100) + "% destruído" : "")
                + " · parados há 15 s: " + qtd + (qtd > 0 ? " (" + parados + (qtd > 8 ? "; ..." : "") + "; posições a partir do Castelo)" : ""));
    }

    // ------------------------------------------------------------------ placar da guerra

    private static final double PESO_CASTELO = 40, PESO_ESTRUTURAS = 35, PESO_TROPAS = 15, PESO_LIDER = 10;

    /**
     * Quanto do reino já foi destruído nesta guerra (0 a 1). O Coração do Castelo vale 40, os corações das outras
     * estruturas 35 (cada um pela vida que tem), a tropa que defendia 15 e derrubar o líder 10. O que não existe nesta
     * batalha (reino sem outras estruturas, sem tropa, líder ausente) sai da conta, e o resto vale proporcionalmente mais.
     */
    static double destruido(Estado e) {
        double disponivel = PESO_CASTELO, feito = e.coracaoMax <= 0 ? 0 : PESO_CASTELO * (1 - Math.max(0, e.coracao) / e.coracaoMax);
        double max = 0, dano = 0;
        for (double[] c : e.coracoes.values()) { max += c[1]; dano += c[1] - Math.max(0, c[0]); }
        if (max > 0) { disponivel += PESO_ESTRUTURAS; feito += PESO_ESTRUTURAS * dano / max; }
        if (e.defInicial > 0) { disponivel += PESO_TROPAS; feito += PESO_TROPAS * Math.min(1.0, e.defMortos / (double) e.defInicial); }
        if (e.liderVisto) { disponivel += PESO_LIDER; if (e.liderMorto) feito += PESO_LIDER; }
        return Math.max(0, Math.min(1, feito / disponivel));
    }

    /** O dono do reino caiu defendendo: conta no placar da guerra. */
    static void liderCaiu(UUID reino, UUID quem) {
        Estado e = ATIVAS.get(reino);
        if (e != null && e.atacante != null && e.fase > 0 && reino.equals(quem)) { e.liderVisto = true; e.liderMorto = true; }
    }

    /** Texto do letreiro de uma estrutura durante a guerra: a vida do coração dela (null fora de guerra). */
    static String coracaoDe(UUID reino, Estrutura es) {
        Estado e = ATIVAS.get(reino);
        if (e == null || e.atacante == null || e.fase == 0) return null;
        if (es.tipo == Tipo.CASTELO) return e.coracao <= 0 ? "§4✖ Coração destruído" : "§c❤ " + (int) Math.ceil(e.coracao) + "/" + (int) e.coracaoMax;
        double[] c = e.coracoes.get(es.id);
        if (c == null) return null;
        return c[0] <= 0 ? "§4✖ Destruída" : "§c❤ " + (int) Math.ceil(c[0]) + "/" + (int) c[1];
    }

    /**
     * Na guerra, quem ataca e está sem inimigo à vista vai ao coração de pé mais próximo (estrutura ou Castelo) e bate nele.
     * x, z: onde está o atacante. dano: quanto ele tira por segundo. Devolve para onde andar ({x, z}), ou null se já está batendo
     * ou não sobrou nada de pé.
     */
    private static double[] baterNoMaisProximo(ServerLevel n, ReinoJogador r, Estado e, double x, double z, double dano) {
        Estrutura alvo = null;
        double melhor = Double.MAX_VALUE;
        for (Estrutura es : r.estruturas) {
            boolean dePe = es.tipo == Tipo.CASTELO ? e.coracao > 0 : e.coracoes.containsKey(es.id) && e.coracoes.get(es.id)[0] > 0;
            if (!dePe) continue;
            double d = Math.max(Math.abs(x - es.x - 0.5), Math.abs(z - es.z - 0.5)) - es.raio();
            if (d < melhor) { melhor = d; alvo = es; }
        }
        if (alvo == null) return null;
        boolean castelo = alvo.tipo == Tipo.CASTELO;
        if (melhor <= (castelo ? -2.5 : 2.5)) {   // o Castelo tem pátio: é preciso entrar; as outras, basta encostar
            if (castelo) ferirCoracao(e, dano);
            else {
                double[] c = e.coracoes.get(alvo.id);
                c[0] -= dano;
                if (c[0] <= 0) {
                    c[0] = 0;
                    Modelos.danificar(n, alvo.x, alvo.z, alvo.tipo, alvo.nivel);
                    n.sendParticles(ParticleTypes.EXPLOSION, alvo.x + 0.5, Terra.CHAO + 3, alvo.z + 0.5, 6, alvo.raio() * 0.5, 1, alvo.raio() * 0.5, 0);
                    n.playSound(null, new BlockPos(alvo.x, Terra.CHAO + 2, alvo.z), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5f, 0.8f);
                    registrar(n, e, alvo.tipo.nome + " nível " + alvo.nivel + " destruída · " + (int) Math.round(destruido(e) * 100) + "% do reino");
                    avisar(n, r, "✖ " + alvo.tipo.nome + " destruída! " + (int) Math.round(destruido(e) * 100) + "% do reino já caiu.", ChatFormatting.RED);
                }
            }
            return null;
        }
        if (castelo) return new double[]{r.cx() + 0.5, r.cz() + 6.5};
        double lim = alvo.raio() + 1.5;
        return new double[]{alvo.x + 0.5 + Math.max(-lim, Math.min(lim, x - alvo.x - 0.5)), alvo.z + 0.5 + Math.max(-lim, Math.min(lim, z - alvo.z - 0.5))};
    }

    // ------------------------------------------------------------------ ordens do Comandante

    /** Ordem do dono às tropas que defendem o reino: 0 atacar à vontade, 1 reunir no ponto, 2 defender o Castelo. */
    static void ordenar(UUID reino, int ordem, double x, double z) {
        Estado e = ATIVAS.get(reino);
        if (e == null) return;
        e.ordem = ordem; e.ordemX = x; e.ordemZ = z;
    }

    // ------------------------------------------------------------------ habilidades do herói

    /** Habilidades de comando do dono do reino (as do personagem continuam valendo): /reino grito, /reino cura, /reino guarda. */
    private static final String[] HAB_NOME = {"Grito de Guerra", "Cura do Campo", "Guarda Real"};
    private static final int[] HAB_CASTELO = {3, 7, 9}, HAB_RECARGA_S = {45, 60, 0};
    private static final Map<UUID, long[]> RECARGA = new HashMap<>();
    private static final Map<UUID, Long> ESCUDO = new HashMap<>();

    /** Muralha de Escudos ativa: o herói leva metade do dano. */
    public static boolean protegido(ServerPlayer p) { Long ate = ESCUDO.get(p.getUUID()); return ate != null && ate > System.currentTimeMillis(); }

    static String listaHabilidades(int castelo) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < HAB_NOME.length; i++) if (castelo >= HAB_CASTELO[i]) b.append(b.length() > 0 ? " · " : "").append(HAB_NOME[i]).append(" (/reino ").append(new String[]{"grito", "cura", "guarda"}[i]).append(")");
        return b.toString();
    }

    /**
     * O dono usou a tecla {@code tecla} da barra de habilidades dentro do reino. As habilidades do herói só valem em batalha,
     * para quem está lutando nela (o dono que defende ou o dono que ataca). Devolve o aviso a mostrar, ou null.
     */
    public static String habilidade(ServerPlayer p, int tecla, int castelo) {
        if (tecla < 0 || tecla >= HAB_NOME.length) return null;
        if (!(p.level() instanceof ServerLevel n) || p.isSpectator()) return null;
        Estado e = null;
        for (Estado x : ATIVAS.values()) if (x.fase > 0 && (x.reino.equals(p.getUUID()) || p.getUUID().equals(x.atacante))) { e = x; break; }
        ReinoJogador r = e == null ? null : GuerraReinos.reino(e.reino);
        if (e == null || r == null || !GuerraReinos.noReino(p, r)) return "As habilidades de comando só valem durante uma batalha.";
        if (castelo < HAB_CASTELO[tecla]) return HAB_NOME[tecla] + ": precisa do Castelo nível " + HAB_CASTELO[tecla] + ".";
        long agora = System.currentTimeMillis();
        long[] rec = RECARGA.computeIfAbsent(p.getUUID(), k -> new long[HAB_NOME.length]);
        if (rec[tecla] > agora) return HAB_NOME[tecla] + ": pronta em " + ((rec[tecla] - agora + 999) / 1000) + " s.";
        boolean atacante = p.getUUID().equals(e.atacante);
        List<LivingEntity> inimigos = lado(n, r, e, !atacante), aliados = lado(n, r, e, atacante);
        AttributeInstance a = p.getAttribute(Attributes.ATTACK_DAMAGE);
        float ataque = (float) (a == null ? 4 : Math.max(2, a.getValue()));
        switch (tecla) {
            case 0 -> {   // Grito de Guerra: as tropas a 14 blocos batem mais forte por 10 segundos
                int n2 = 0;
                for (LivingEntity c : aliados) if (c != p && c.distanceToSqr(p) <= 196) { c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 200, 0)); n2++; }
                n.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 1.5f, 1.3f);
                n.sendParticles(ParticleTypes.ANGRY_VILLAGER, p.getX(), p.getY() + 2, p.getZ(), 12, 2, 0.5, 2, 0);
                if (n2 == 0) { rec[tecla] = agora + 3000; return "Grito de Guerra: nenhuma tropa por perto."; }
            }
            case 1 -> {   // Cura do Campo: 30% da vida do herói e das tropas a 10 blocos
                for (LivingEntity c : aliados) if (c.distanceToSqr(p) <= 100) { c.heal(c.getMaxHealth() * 0.3f); n.sendParticles(ParticleTypes.HEART, c.getX(), c.getY() + c.getBbHeight() + 0.3, c.getZ(), 2, 0.3, 0.2, 0.3, 0); }
                n.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.4f);
            }
            default -> {   // Guarda Real: dois guardas a mais, uma vez por batalha (não contam como tropa, somem no fim)
                if (e.guardaReal.contains(p.getUUID())) return "Guarda Real: só uma vez por batalha.";
                e.guardaReal.add(p.getUUID());
                ReinoJogador meu = atacante ? GuerraReinos.reino(e.atacante) : r;
                int quartel = meu == null ? 1 : Math.max(1, meu.nivelQuartel());
                for (int i = 0; i < 2; i++) {
                    Mob m = GuerraReinos.soldado(n, Balanco.Tropa.GUERREIRO, meu == null ? 1 : meu.nivelCastelo(), p.getBlockX() + (i == 0 ? 1 : -1), p.getBlockZ());
                    if (m == null) continue;
                    m.moveTo(p.getX() + (i == 0 ? 1.2 : -1.2), p.getY(), p.getZ(), p.getYRot(), 0);
                    armar(m, Balanco.Tropa.GUERREIRO, quartel + 2, 1.0);
                    m.setCustomName(Component.literal("Guarda Real").withStyle(atacante ? ChatFormatting.RED : ChatFormatting.GOLD));
                    m.addTag(Terra.TAG); m.addTag(atacante ? TAG_INIMIGO : TAG_SOLDADO);
                    GuerraReinos.MOBS_VIVOS.add(m.getUUID());
                    n.addFreshEntity(m);
                    if (atacante) e.mobs.add(m.getUUID()); else e.soldados.put(m.getUUID(), -1);
                }
                n.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.5f, 1.2f);
            }
        }
        rec[tecla] = agora + HAB_RECARGA_S[tecla] * 1000L;
        return "✦ " + HAB_NOME[tecla] + "!";
    }

    private Invasao() {}

    public static boolean ativa(UUID reino) { return ATIVAS.containsKey(reino); }
    /** Lutando de verdade (depois do aviso): é quando os jogadores do reino levam dano. */
    public static boolean lutando(UUID reino) { Estado e = ATIVAS.get(reino); return e != null && e.fase > 0; }

    /** Começa uma invasão. Devolve o motivo de não poder, ou null se começou. */
    public static String iniciar(ServerLevel n, ReinoJogador r, int forca, boolean comPremio, boolean automatica) {
        if (ATIVAS.containsKey(r.dono)) return "Já há uma invasão em andamento.";
        if (r.castelo() == null) return "O reino não tem Castelo.";
        Estado e = new Estado(r.dono, Math.max(1, Math.min(5, forca)), comPremio);
        e.fase = 0;
        e.automatica = automatica;
        e.comecou = System.currentTimeMillis();
        e.proxima = e.comecou + AVISO_S * 1000L;
        e.lado = n.random.nextInt(4);
        e.coracaoMax = e.coracao = Balanco.vidaCoracao(r.nivelCastelo());
        Estrutura m = r.muralha();
        e.temMuralha = m != null && m.nivel > 0 && !m.emObra();
        e.portaoMax = e.portao = e.temMuralha ? Balanco.vidaPortao(m.nivel) : 0;
        e.portaoAberto = !e.temMuralha;
        boolean jaCaido = e.temMuralha && (r.portoesQuebrados & (1 << e.lado)) != 0;
        if (jaCaido) { e.portao = 0; e.portaoAberto = true; }
        ATIVAS.put(r.dono, e);
        segurarArea(n, r, e, true);
        String[] lados = {"sul", "norte", "leste", "oeste"};
        avisar(n, r, "⚔ Saqueadores se aproximam pelo " + lados[e.lado] + "! Eles chegam em " + AVISO_S + " segundos." + (jaCaido ? " O portão desse lado está caído e não vai segurar ninguém!" : e.temMuralha ? " Os portões vão fechar." : ""), ChatFormatting.RED);
        registrar(n, e, "começou: força " + e.forca + ", lado " + lados[e.lado] + ", Castelo " + r.nivelCastelo() + ", tropas da casa: " + tropasTxt(r.tropas) + ", portão " + (e.temMuralha ? (jaCaido ? "já caído" : (int) e.portao + " de vida") : "sem muralha") + ", Coração " + (int) e.coracao);
        if (automatica) avisar(n, r, "Esta é a invasão do dia: vencer vale prestígio. Se você sair do reino, ela volta quando você entrar de novo.", ChatFormatting.GOLD);
        for (ServerPlayer p : n.players()) if (GuerraReinos.noReino(p, r)) p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2f, 1f);
        return null;
    }

    private static void avisar(ServerLevel n, ReinoJogador r, String texto, ChatFormatting cor) {
        for (ServerPlayer p : n.players()) if (GuerraReinos.noReino(p, r)) p.displayClientMessage(Component.literal(texto).withStyle(cor), false);
    }

    private static int[] portao(ReinoJogador r, int lado) {
        int[] d = Modelos.portoes(r.raioMuralha())[lado];
        return new int[]{r.cx() + d[0], r.cz() + d[1]};
    }

    /**
     * O dono do reino clicou num portão fechado durante a batalha: ele atravessa para o outro lado (de dentro para fora ou
     * de fora para dentro). O portão continua fechado para todo mundo. Devolve true se o clique era num portão fechado.
     */
    static boolean atravessarPortao(ServerLevel n, ServerPlayer p, ReinoJogador r, BlockPos pos) {
        Estado e = ATIVAS.get(r.dono);
        if (e == null || e.fase == 0 || !e.temMuralha || pos.getY() < Terra.CHAO + 1 || pos.getY() > Terra.CHAO + 5) return false;
        boolean[] f = fechados(e);
        for (int lado = 0; lado < 4; lado++) {
            int[] g = portao(r, lado);
            if (!f[lado] || Math.abs(pos.getX() - g[0]) > 1 || Math.abs(pos.getZ() - g[1]) > 1) continue;
            if (!p.getUUID().equals(r.dono) || p.isSpectator()) { p.displayClientMessage(Component.literal("O portão está fechado. Só o dono do reino atravessa.").withStyle(ChatFormatting.GRAY), true); return true; }
            int ox = lado == 2 ? 1 : lado == 3 ? -1 : 0, oz = lado == 0 ? 1 : lado == 1 ? -1 : 0;   // para fora do reino
            double lado0 = (p.getX() - g[0] - 0.5) * ox + (p.getZ() - g[1] - 0.5) * oz;                // > 0: o dono está do lado de fora
            double passo = lado0 > 0 ? -2.5 : 2.5;
            p.stopRiding();
            int junto = 0;
            if (e.ordem == 3) for (UUID id : e.soldados.keySet()) {   // com a ordem "seguir", as tropas perto do dono atravessam com ele
                if (!(n.getEntity(id) instanceof Mob sd) || sd.distanceToSqr(p) > 14 * 14) continue;
                int lx = (junto % 5 - 2) * 2, lz = 2 + (junto / 5) * 2;
                double tx = g[0] + 0.5 + ox * (passo + Math.signum(passo) * lz) + (ox == 0 ? lx : 0), tz = g[1] + 0.5 + oz * (passo + Math.signum(passo) * lz) + (oz == 0 ? lx : 0);
                sd.stopRiding();
                sd.teleportTo(tx, Terra.CHAO + 1, tz);
                sd.getNavigation().stop();
                junto++;
            }
            p.teleportTo(n, g[0] + 0.5 + ox * passo, Terra.CHAO + 1, g[1] + 0.5 + oz * passo, p.getYRot(), p.getXRot());
            p.fallDistance = 0;
            n.playSound(null, new BlockPos(g[0], Terra.CHAO + 2, g[1]), SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 1f, 1.1f);
            p.displayClientMessage(Component.literal((lado0 > 0 ? "Você entrou pelo portão" : "Você saiu pelo portão") + (junto > 0 ? " com " + junto + " soldados" : "")
                    + (lado0 > 0 ? "." : ". Clique nele de novo para voltar." + (junto == 0 && e.ordem != 3 ? " Para levar as tropas, dê antes a ordem de seguir (/reino seguir)." : ""))).withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        return false;
    }

    private static boolean[] fechados(Estado e) {
        boolean[] f = {true, true, true, true};
        if (e.portaoAberto) f[e.lado] = false;
        return f;
    }

    private static void redesenharMuralha(ServerLevel n, ReinoJogador r, boolean[] fechados) {
        Estrutura m = r.muralha();
        if (m == null || m.nivel <= 0) return;
        Modelos.desenharMuralha(n, r.cx(), r.cz(), r.raioMuralha(), m.nivel, r.cor, fechados);
        m.extra = r.raioMuralha();
    }

    // ------------------------------------------------------------------ quem luta

    private static void forte(Mob m, double vida, double dano) {
        AttributeInstance v = m.getAttribute(Attributes.MAX_HEALTH), d = m.getAttribute(Attributes.ATTACK_DAMAGE);
        if (v != null) v.setBaseValue(v.getBaseValue() * vida);
        if (d != null) d.setBaseValue(d.getBaseValue() * dano);
        m.setHealth(m.getMaxHealth());
    }

    private static void onda(ServerLevel n, ReinoJogador r, Estado e) {
        e.onda++;
        int castelo = r.nivelCastelo(), quantos = Balanco.inimigosPorOnda(castelo, e.forca);
        // invasão do dia mais fraca que a do Castelo (exército pequeno): menos saqueadores por onda, até perto da metade
        if (e.automatica) quantos = Math.max(3, (int) Math.round(quantos * (0.35 + 0.65 * Math.min(1.0, e.forca / (double) Balanco.forcaAuto(castelo)))));
        int[] g = portao(r, e.lado);
        int fora = 12, dx = e.lado == 2 ? fora : e.lado == 3 ? -fora : 0, dz = e.lado == 0 ? fora : e.lado == 1 ? -fora : 0;
        for (int i = 0; i < quantos; i++) {
            EntityType<? extends Mob> tipo = i % 4 == 1 ? EntityType.PILLAGER : e.onda >= 2 && i % 4 == 3 ? EntityType.VINDICATOR : EntityType.HUSK;
            if (e.onda == Balanco.ONDAS && i == 0 && castelo >= 6) tipo = EntityType.RAVAGER;
            Mob m = tipo.create(n);
            if (m == null) continue;
            int lx = (i % 5 - 2) * 2, lz = (i / 5) * 2;
            double x = g[0] + dx + (dz != 0 ? lx : (dx > 0 ? lz : -lz)) + 0.5, z = g[1] + dz + (dx != 0 ? lx : (dz > 0 ? lz : -lz)) + 0.5;
            m.moveTo(x, Terra.CHAO + 1, z, 0, 0);
            try { m.finalizeSpawn(n, n.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.EVENT, null, null); } catch (Exception ignorado) { }
            forte(m, 1 + 0.12 * castelo + 0.15 * (e.forca - 1), 1 + 0.08 * castelo + 0.1 * (e.forca - 1));
            AttributeInstance visao = m.getAttribute(Attributes.FOLLOW_RANGE);
            if (visao != null) visao.setBaseValue(64);
            m.setPersistenceRequired();
            m.addTag(Terra.TAG); m.addTag(TAG_INIMIGO);
            for (EquipmentSlot s : EquipmentSlot.values()) m.setDropChance(s, 0f);
            GuerraReinos.MOBS_VIVOS.add(m.getUUID());
            n.addFreshEntity(m);
            e.mobs.add(m.getUUID());
        }
        avisar(n, r, "⚔ Onda " + e.onda + " de " + Balanco.ONDAS + ": " + quantos + " saqueadores!", ChatFormatting.RED);
        registrar(n, e, "onda " + e.onda + ": " + quantos + " saqueadores");
        n.playSound(null, new BlockPos(g[0], Terra.CHAO + 2, g[1]), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3f, 0.9f);
    }

    /** As tropas saem para lutar: ficam do lado de dentro do portão atacado. */
    private static void soltarSoldados(ServerLevel n, ReinoJogador r, Estado e) {
        int[] g = portao(r, e.lado);
        int dentro = 7, dx = e.lado == 2 ? -dentro : e.lado == 3 ? dentro : 0, dz = e.lado == 0 ? -dentro : e.lado == 1 ? dentro : 0;
        if (!e.temMuralha) { g = new int[]{r.cx() + (e.lado == 2 ? 16 : e.lado == 3 ? -16 : 0), r.cz() + (e.lado == 0 ? 16 : e.lado == 1 ? -16 : 0)}; dx = 0; dz = 0; }
        int i = 0;
        int quartel = Math.max(1, r.nivelQuartel());
        int[] fora = FORA.get(r.dono);
        for (Balanco.Tropa t : Balanco.Tropa.values()) for (int k = 0; k < r.tropas[t.ordinal()] - (fora == null ? 0 : fora[t.ordinal()]) && i < Balanco.maxSoldados(r.nivelCastelo()); k++, i++) {
            int lx = (i % 6 - 3) * 2, lz = (i / 6) * 2;
            int x = g[0] + dx + (dz != 0 || !e.temMuralha && e.lado < 2 ? lx : (e.lado == 3 ? lz : -lz)), z = g[1] + dz + (dz != 0 || !e.temMuralha && e.lado < 2 ? (e.lado == 0 ? -lz : lz) : lx);
            Mob m = GuerraReinos.soldado(n, t, r.nivelCastelo(), x, z);
            if (m == null) continue;
            GuerraReinos.vestir(m, r, t, k + (fora == null ? 0 : fora[t.ordinal()]));   // as primeiras peças foram com quem saiu para atacar
            armar(m, t, quartel, r.moral());
            m.setCustomName(Component.literal(t.nome).withStyle(ChatFormatting.GREEN));
            m.addTag(Terra.TAG); m.addTag(TAG_SOLDADO);
            GuerraReinos.MOBS_VIVOS.add(m.getUUID());
            n.addFreshEntity(m);
            if (t == Balanco.Tropa.CAVALEIRO) montar(n, e, m, quartel);
            e.soldados.put(m.getUUID(), t.ordinal());
        }
    }

    /** O cavaleiro luta montado: cavalo selado, com armadura da era do Quartel. Se o cavalo cair, ele segue a pé. */
    private static void montar(ServerLevel n, Estado e, Mob cavaleiro, int quartel) {
        try {
            net.minecraft.world.entity.animal.horse.Horse h = EntityType.HORSE.create(n);
            if (h == null) return;
            h.moveTo(cavaleiro.getX(), cavaleiro.getY(), cavaleiro.getZ(), cavaleiro.getYRot(), 0);
            h.setTamed(true);
            h.equipSaddle(null);
            int f = Modelos.faixa(Math.max(1, quartel));
            Item[] armadura = {Items.LEATHER_HORSE_ARMOR, Items.LEATHER_HORSE_ARMOR, Items.IRON_HORSE_ARMOR, Items.GOLDEN_HORSE_ARMOR, Items.DIAMOND_HORSE_ARMOR};
            h.getSlot(401).set(new ItemStack(armadura[f]));
            AttributeInstance v = h.getAttribute(Attributes.MAX_HEALTH), vel = h.getAttribute(Attributes.MOVEMENT_SPEED);
            if (v != null) v.setBaseValue(24 + 4 * quartel);
            if (vel != null) vel.setBaseValue(0.3);
            h.setHealth(h.getMaxHealth());
            h.setPersistenceRequired();
            h.addTag(Terra.TAG); h.addTag(TAG_SOLDADO);
            GuerraReinos.MOBS_VIVOS.add(h.getUUID());
            n.addFreshEntity(h);
            cavaleiro.startRiding(h, true);
            e.montarias.add(h.getUUID());
        } catch (Exception ex) { FrxWorld.LOG.warn("Guerra dos Reinos: cavaleiro sem montaria", ex); }
    }

    /**
     * Decoração não é defesa: quem está parado sem conseguir chegar aonde quer abre caminho pelos blocos de decoração.
     * Cada bloco aberto é guardado (com o conteúdo, se for baú) e volta ao lugar quando a invasão acaba.
     */
    private static void abrirCaminho(ServerLevel n, ReinoJogador r, Estado e, Mob m, double gx, double gz) {
        double[] antes = e.ultima.put(m.getUUID(), new double[]{m.getX(), m.getZ()});
        if (antes == null) return;
        double andou = (m.getX() - antes[0]) * (m.getX() - antes[0]) + (m.getZ() - antes[1]) * (m.getZ() - antes[1]);
        double dx = gx - m.getX(), dz = gz - m.getZ();
        if (andou > 0.09 || dx * dx + dz * dz < 6.25) return;   // andando, ou já chegou
        int sx = dx > 0.5 ? 1 : dx < -0.5 ? -1 : 0, sz = dz > 0.5 ? 1 : dz < -0.5 ? -1 : 0;
        BlockPos pe = m.blockPosition();
        int alto = m.getBbHeight() > 2 ? 3 : 2, largo = m.getBbWidth() > 1.2 ? 1 : 0;
        for (int y = 0; y < alto; y++) for (int a = -largo; a <= largo; a++) for (int b = -largo; b <= largo; b++) {
            abrir(n, r, e, pe.offset(a, y, b));
            if (sx != 0) abrir(n, r, e, pe.offset(sx + a, y, b));
            if (sz != 0) abrir(n, r, e, pe.offset(a, y, sz + b));
            if (sx != 0 && sz != 0) abrir(n, r, e, pe.offset(sx + a, y, sz + b));
        }
    }

    private static void abrir(ServerLevel n, ReinoJogador r, Estado e, BlockPos p) {
        net.minecraft.world.level.block.state.BlockState s = n.getBlockState(p);
        if (s.isAir() || !GuerraReinos.decoracao(r, p)) return;
        if (!e.quebrados.containsKey(p)) {
            net.minecraft.world.level.block.entity.BlockEntity be = n.getBlockEntity(p);
            e.quebrados.put(p.immutable(), new Object[]{s, be == null ? null : be.saveWithFullMetadata()});
        }
        n.removeBlockEntity(p);
        n.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
        n.levelEvent(2001, p, net.minecraft.world.level.block.Block.getId(s));
    }

    private static void devolverDecoracao(ServerLevel n, Estado e) {
        List<Map.Entry<BlockPos, Object[]>> l = new ArrayList<>(e.quebrados.entrySet());
        l.sort(java.util.Comparator.comparingInt(x -> x.getKey().getY()));
        for (Map.Entry<BlockPos, Object[]> x : l) {
            try {
                if (!n.getBlockState(x.getKey()).isAir()) continue;
                n.setBlock(x.getKey(), (net.minecraft.world.level.block.state.BlockState) x.getValue()[0], 2 | 16);
                if (x.getValue()[1] instanceof net.minecraft.nbt.CompoundTag t) {
                    net.minecraft.world.level.block.entity.BlockEntity be = n.getBlockEntity(x.getKey());
                    if (be != null) { be.load(t); be.setChanged(); }
                }
            } catch (Exception ex) { FrxWorld.LOG.warn("Guerra dos Reinos: decoração não voltou em {}", x.getKey(), ex); }
        }
        e.quebrados.clear();
    }

    private static boolean atiraDeLonge(Mob m, LivingEntity alvo) {
        return alvo != null && (m instanceof net.minecraft.world.entity.monster.RangedAttackMob || m.getMainHandItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem) && m.hasLineOfSight(alvo);
    }

    /** O herói do reino recebe o equipamento da era do Castelo, se estiver sem (fica no inventário do reino). */
    private static void equiparHeroi(ServerPlayer p, int castelo) {
        int f = Modelos.faixa(castelo);
        Item[][] armadura = {
                {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
                {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
                {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
                {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
                {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS}};
        Item[] espada = {Items.STONE_SWORD, Items.IRON_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD};
        EquipmentSlot[] partes = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) if (p.getItemBySlot(partes[i]).isEmpty()) p.setItemSlot(partes[i], new ItemStack(armadura[f][i]));
        boolean temEspada = false;
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof net.minecraft.world.item.SwordItem) { temEspada = true; break; }
        if (!temEspada) p.getInventory().add(new ItemStack(espada[f]));
        if (p.getOffhandItem().isEmpty()) p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
    }

    // ------------------------------------------------------------------ relógio (uma vez por segundo)

    static void tick(ServerLevel n, long agora, java.util.Set<UUID> reinosComGente) {
        for (Estado e : new ArrayList<>(ATIVAS.values())) {
            ReinoJogador r = GuerraReinos.reino(e.reino);
            if (r == null) { encerrar(n, null, e, 0); continue; }
            // reino vazio: a invasão de monstros é anulada; a guerra que já começou termina pelo que foi feito até ali
            if (!reinosComGente.contains(e.reino)) { encerrar(n, r, e, e.atacante != null && e.fase > 0 ? 2 : 0); continue; }
            try { passo(n, r, e, agora); }
            catch (Exception ex) { FrxWorld.LOG.error("Guerra dos Reinos: erro na invasão do reino {}", r.nome, ex); encerrar(n, r, e, 0); }
        }
    }

    /**
     * Fere o Coração do Castelo com teto por segundo: por mais gente que esteja no pátio, ele leva pelo menos
     * 60 segundos para cair do cheio ao zero.
     */
    private static void ferirCoracao(Estado e, double dano) {
        double pode = Math.max(0, e.coracaoMax / 60.0 - e.coracaoNoPasso);
        double tira = Math.min(dano, pode);
        e.coracaoNoPasso += tira;
        e.coracao -= tira;
    }

    /** Uma seta para o lado onde fica o ponto (x, z), vista por quem olha para {@code yaw}. */
    private static String seta(float yaw, double dx, double dz) {
        double rumo = Math.toDegrees(Math.atan2(-dx, dz));                 // o mesmo jeito do jogo medir o giro (0 = sul)
        double rel = ((rumo - yaw) % 360 + 540) % 360 - 180;               // -180..180: 0 é em frente
        String[] s = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
        return s[(int) Math.floorMod(Math.round(rel / 45.0), 8)];
    }

    private static String rumo(double dx, double dz) {
        if (Math.abs(dz) >= 2 * Math.abs(dx)) return dz < 0 ? "norte" : "sul";
        if (Math.abs(dx) >= 2 * Math.abs(dz)) return dx < 0 ? "oeste" : "leste";
        return (dz < 0 ? "nord" : "sud") + (dx < 0 ? "oeste" : "este");
    }

    /**
     * Onde está o inimigo: a cada segundo, quem está no reino vê na barra de cima dos itens quantos inimigos restam, a que
     * distância está o mais perto e uma seta para ele; a cada 5 segundos o grupo é marcado no JourneyMap (ponto vermelho
     * "Inimigos"), que some quando a batalha acaba. Antes não dava para saber por onde eles vinham nem onde estavam.
     */
    private static void guiar(ServerLevel n, ReinoJogador r, Estado e) {
        if (e.fase == 0) return;
        List<Mob> vivos = new ArrayList<>();
        double sx = 0, sz = 0;
        for (UUID id : e.mobs) if (n.getEntity(id) instanceof Mob m && m.isAlive()) { vivos.add(m); sx += m.getX(); sz += m.getZ(); }
        double cx = vivos.isEmpty() ? 0 : sx / vivos.size(), cz = vivos.isEmpty() ? 0 : sz / vivos.size();
        boolean marcar = e.relogio % 5 == 0;
        String dim = n.dimension().location().toString();
        // radar da batalha: posições a partir do centro do reino; para o atacante, "inimigos" são os soldados da casa
        int[] atk = new int[vivos.size() * 2];
        for (int i = 0; i < vivos.size(); i++) { atk[2 * i] = (int) Math.round(vivos.get(i).getX() - r.cx()); atk[2 * i + 1] = (int) Math.round(vivos.get(i).getZ() - r.cz()); }
        List<int[]> casa = new ArrayList<>();
        for (UUID id : e.soldados.keySet()) if (n.getEntity(id) instanceof Mob s && s.isAlive()) casa.add(new int[]{(int) Math.round(s.getX() - r.cx()), (int) Math.round(s.getZ() - r.cz())});
        int[] def = new int[casa.size() * 2];
        for (int i = 0; i < casa.size(); i++) { def[2 * i] = casa.get(i)[0]; def[2 * i + 1] = casa.get(i)[1]; }
        int caidos = e.temMuralha && e.portaoAberto ? 1 << e.lado : 0;   // em batalha só o portão atacado abre
        for (ServerPlayer p : n.players()) {
            if (!GuerraReinos.noReino(p, r)) continue;
            boolean ehAtacante = p.getUUID().equals(e.atacante);
            net.minecraft.nbt.CompoundTag rd = new net.minecraft.nbt.CompoundTag();
            rd.putBoolean("ativo", true);
            rd.putInt("cx", r.cx()); rd.putInt("cz", r.cz()); rd.putInt("lote", r.lote()); rd.putInt("raio", r.raioMuralha());
            rd.putBoolean("muralha", e.temMuralha); rd.putInt("lado", e.lado); rd.putInt("caidos", caidos);
            rd.putIntArray("inimigos", ehAtacante ? def : atk);
            rd.putIntArray("tropas", ehAtacante ? atk : def);
            br.com.frxcode.frxworld.rede.Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new br.com.frxcode.frxworld.rede.AbrirMenu("radar", rd));
        }
        if (vivos.isEmpty()) return;   // entre uma onda e outra: só o radar
        for (ServerPlayer p : n.players()) {
            if (!GuerraReinos.noReino(p, r) || p.getPersistentData().contains(GuerraReinos.COMANDANTE_TAG) || p.getPersistentData().contains(GuerraReinos.CERCO)) continue;
            Mob perto = null;
            double d2 = Double.MAX_VALUE;
            for (Mob m : vivos) { double q = m.distanceToSqr(p); if (q < d2) { d2 = q; perto = m; } }
            double dx = perto.getX() - p.getX(), dz = perto.getZ() - p.getZ(), dist = Math.sqrt(d2);
            String txt = "⚔ " + vivos.size() + (vivos.size() == 1 ? " inimigo" : " inimigos") + " · o mais perto a " + Math.round(dist) + " blocos, " + rumo(dx, dz) + " " + seta(p.getYRot(), dx, dz);
            p.displayClientMessage(Component.literal(txt).withStyle(dist < 16 ? ChatFormatting.RED : ChatFormatting.GOLD), true);
            if (marcar) marcarNoMapa(p, cx, Terra.CHAO + 1, cz, vivos.size(), dim);
        }
    }

    private static void marcarNoMapa(ServerPlayer p, double x, double y, double z, int quantos, String dim) {
        net.minecraft.nbt.CompoundTag d = new net.minecraft.nbt.CompoundTag();
        d.putString("grupo", "batalha");
        if (quantos <= 0) d.putBoolean("remover", true);
        else { d.putString("nome", "⚔ Inimigos (" + quantos + ")"); d.putInt("x", (int) Math.floor(x)); d.putInt("y", (int) y); d.putInt("z", (int) Math.floor(z)); d.putString("dim", dim); d.putInt("cor", 0xFF3030); }
        br.com.frxcode.frxworld.rede.Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new br.com.frxcode.frxworld.rede.AbrirMenu("marcador", d));
    }

    private static void passo(ServerLevel n, ReinoJogador r, Estado e, long agora) {
        e.relogio++;
        e.coracaoNoPasso = 0;
        try { guiar(n, r, e); } catch (Exception ex) { FrxWorld.LOG.warn("Guerra dos Reinos: guia da batalha falhou: {}", ex.toString()); }
        for (ServerPlayer p : n.players()) { if (GuerraReinos.noReino(p, r)) e.barra.addPlayer(p); else e.barra.removePlayer(p); }
        if (e.fase == 0) {
            long falta = Math.max(0, (e.proxima - agora + 999) / 1000);
            e.barra.setName(Component.literal(e.atacante != null ? "⚔ Cerco: o ataque começa em até " + falta + " s" : "⚔ Saqueadores chegam em " + falta + " s"));
            e.barra.setProgress((float) Math.max(0, Math.min(1, (e.proxima - agora) / ((e.atacante != null ? AVISO_GUERRA_S : AVISO_S) * 1000.0))));
            if (e.atacante != null) { ServerPlayer ap = n.getServer().getPlayerList().getPlayer(e.atacante); if (ap == null || !GuerraReinos.noReino(ap, r)) { encerrar(n, r, e, 0); return; } }
            if (agora < e.proxima) return;
            // começou: portões fecham, aldeões se escondem, tropas e herói se preparam
            if (e.temMuralha) {
                redesenharMuralha(n, r, fechados(e));
                ServerPlayer daCasa = dono(n, r, r.dono);
                if (daCasa != null) daCasa.displayClientMessage(Component.literal("Os portões fecharam. Você, dono do reino, atravessa clicando num portão: dá para sair e lutar lá fora, e voltar do mesmo jeito.").withStyle(ChatFormatting.AQUA), false);
            }
            GuerraReinos.tirarMoradores(n, r.dono);
            soltarSoldados(n, r, e);
            e.vigias.addAll(GuerraReinos.porVigias(n, r));
            e.fase = 1;
            e.comecou = agora;
            if (e.atacante != null) {
                ServerPlayer ap = dono(n, r, e.atacante);
                ReinoJogador atk = GuerraReinos.reino(e.atacante);
                if (!e.posicionou) {   // o tempo acabou sem nenhum grupo solto: a reserva inteira entra pelo lado sorteado
                    int longe = r.lote() / 2 + 20;
                    soltar(n, r, e, -1, r.cx() + 0.5 + (e.lado == 2 ? longe : e.lado == 3 ? -longe : 0), r.cz() + 0.5 + (e.lado == 0 ? longe : e.lado == 1 ? -longe : 0));
                    if (ap == null) { ServerPlayer voando = n.getServer().getPlayerList().getPlayer(e.atacante); if (voando != null) voando.displayClientMessage(Component.literal("O tempo acabou: suas tropas entraram em campo. 3ª tecla de habilidade: descer onde você olha.").withStyle(ChatFormatting.GOLD), false); }
                }
                for (Estrutura es : r.estruturas) if (es.nivel > 0 && es.tipo != Tipo.CASTELO && es.tipo != Tipo.MURALHA) { double v = Balanco.vidaEstrutura(es.nivel) * (es.tipo == Tipo.TORRE ? GuerraReinos.reforcoTorre(r, es) : 1); e.coracoes.put(es.id, new double[]{v, v}); }
                e.defInicial = e.soldados.size();
            } else onda(n, r, e);
            for (ServerPlayer p : n.players()) {
                boolean daCasa = p.getUUID().equals(r.dono), deFora = p.getUUID().equals(e.atacante);
                if (!GuerraReinos.noReino(p, r) || (!daCasa && !deFora)) continue;
                ReinoJogador meu = GuerraReinos.reino(p.getUUID());
                String hab = listaHabilidades(meu == null ? 1 : meu.nivelCastelo());
                if (!hab.isEmpty()) p.displayClientMessage(Component.literal("Comando do reino: " + hab + ". Suas habilidades de sempre continuam nas teclas.").withStyle(ChatFormatting.AQUA), false);
            }
            return;
        }
        // baixas
        if (e.atacante != null) {
            ReinoJogador atk = GuerraReinos.reino(e.atacante);
            for (UUID id : e.mobs) {
                Entity m = n.getEntity(id);
                if (m != null && m.isAlive()) continue;
                Integer t = e.tipoMob.remove(id);
                if (t != null && atk != null && atk.tropas[t] > 0) { atk.tropas[t]--; GuerraReinos.marcarSujo(); }
            }
        }
        e.mobs.removeIf(id -> { Entity m = n.getEntity(id); return m == null || !m.isAlive(); });
        for (UUID id : new ArrayList<>(e.soldados.keySet())) {
            Entity s = n.getEntity(id);
            if (s != null && s.isAlive()) continue;
            int t = e.soldados.remove(id);
            if (t >= 0) e.defMortos++;
            if (t >= 0 && r.tropas[t] > 0) r.tropas[t]--;
            GuerraReinos.marcarSujo();
        }
        if (e.fase == 2) {
            e.barra.setName(Component.literal("⚔ Próxima onda em " + Math.max(0, (e.proxima - agora + 999) / 1000) + " s · Coração " + (int) Math.ceil(e.coracao) + "/" + (int) e.coracaoMax));
            e.barra.setProgress((float) Math.max(0, Math.min(1, e.coracao / e.coracaoMax)));
            if (agora >= e.proxima) { e.fase = 1; onda(n, r, e); }
            return;
        }
        int[] g = portao(r, e.lado);
        int raio = r.raioMuralha(), castelo = r.nivelCastelo();
        double fx = g[0] + 0.5 + (e.lado == 2 ? 1.5 : e.lado == 3 ? -1.5 : 0), fz = g[1] + 0.5 + (e.lado == 0 ? 1.5 : e.lado == 1 ? -1.5 : 0);
        boolean bateuPortao = false;
        for (UUID id : e.mobs) {
            if (!(n.getEntity(id) instanceof Mob m)) continue;
            boolean fora = !e.portaoAberto && (Math.abs(m.getX() - r.cx() - 0.5) > raio + 0.2 || Math.abs(m.getZ() - r.cz() - 0.5) > raio + 0.2);
            if (fora) {   // muralha fechada: vão ao portão e batem nele
                m.setTarget(null);
                double d2 = (m.getX() - fx) * (m.getX() - fx) + (m.getZ() - fz) * (m.getZ() - fz);
                if (d2 > 9) m.getNavigation().moveTo(fx, Terra.CHAO + 1, fz, 1.0);
                else { e.portao -= (2 + castelo * 0.3) * (e.tipoMob.getOrDefault(id, 0) == ENG ? 4 : 1); m.swing(net.minecraft.world.InteractionHand.MAIN_HAND); bateuPortao = true; }
                continue;
            }
            if (e.atacante != null && lutar(n, r, e, m, e.tipoMob.getOrDefault(id, 0), true, 22)) continue;
            if (e.atacante != null) {   // guerra: sem inimigo à vista, bate no coração de pé mais próximo
                double[] ir = baterNoMaisProximo(n, r, e, m.getX(), m.getZ(), (3 + castelo * 0.4) * (e.tipoMob.getOrDefault(id, 0) == ENG ? 2 : 1));
                if (ir == null) { if (e.relogio % 2 == 0) m.swing(net.minecraft.world.InteractionHand.MAIN_HAND); }
                else { m.getNavigation().moveTo(ir[0], Terra.CHAO + 1, ir[1], 1.0); abrirCaminho(n, r, e, m, ir[0], ir[1]); }
                continue;
            }
            LivingEntity alvo = m.getTarget();
            if (alvo != null && alvo.isAlive()) { if (!atiraDeLonge(m, alvo)) abrirCaminho(n, r, e, m, alvo.getX(), alvo.getZ()); continue; }
            double dc = Math.max(Math.abs(m.getX() - r.cx() - 0.5), Math.abs(m.getZ() - r.cz() - 0.5));
            if (dc <= 7.5) { ferirCoracao(e, (3 + castelo * 0.4) * (e.tipoMob.getOrDefault(id, 0) == ENG ? 2 : 1)); if (e.relogio % 2 == 0) m.swing(net.minecraft.world.InteractionHand.MAIN_HAND); }
            else { m.getNavigation().moveTo(r.cx() + 0.5, Terra.CHAO + 1, r.cz() + 6.5, 1.0); abrirCaminho(n, r, e, m, r.cx() + 0.5, r.cz() + 6.5); }
        }
        if (e.atacante != null) {   // o dono atacante também derruba o portão e fere os corações
            if (dono(n, r, r.dono) != null) e.liderVisto = true;
            ServerPlayer ap = dono(n, r, e.atacante);
            if (ap != null) {
                double dp = (ap.getX() - fx) * (ap.getX() - fx) + (ap.getZ() - fz) * (ap.getZ() - fz);
                if (!e.portaoAberto && dp <= 12) { e.portao -= 4 + castelo * 0.4; bateuPortao = true; }
                else baterNoMaisProximo(n, r, e, ap.getX(), ap.getZ(), 4 + castelo * 0.4);
            }
        }
        ServerPlayer chefe = dono(n, r, r.dono);
        int ordem = e.ordem == 3 && chefe == null ? 0 : e.ordem;   // "seguir" sem o dono em campo vira "à vontade"
        for (UUID id : e.soldados.keySet()) {
            if (!(n.getEntity(id) instanceof Mob s)) continue;
            int tipo = e.soldados.get(id);
            // soldado que ficou do lado de fora com os portões fechados (o dono voltou, ou trocou a ordem) volta para dentro
            if (ordem != 3 && e.temMuralha && !e.portaoAberto && (Math.abs(s.getX() - r.cx() - 0.5) > raio + 0.2 || Math.abs(s.getZ() - r.cz() - 0.5) > raio + 0.2)) {
                s.teleportTo(Math.max(r.cx() - raio + 2.5, Math.min(r.cx() + raio - 1.5, s.getX())), Terra.CHAO + 1, Math.max(r.cz() - raio + 2.5, Math.min(r.cz() + raio - 1.5, s.getZ())));
                s.getNavigation().stop();
            }
            // ordem do Comandante: com ordem dada, a tropa só larga o posto para quem chega a 7 blocos
            double ox = ordem == 3 ? chefe.getX() : ordem == 2 ? r.cx() + 0.5 : e.ordemX, oz = ordem == 3 ? chefe.getZ() : ordem == 2 ? r.cz() + 9.5 : e.ordemZ;
            boolean longeDoPosto = ordem != 0 && (s.getX() - ox) * (s.getX() - ox) + (s.getZ() - oz) * (s.getZ() - oz) > 16;
            if (e.atacante != null) {
                if (!lutar(n, r, e, s, tipo, false, ordem == 3 ? 10 : ordem != 0 ? 7 : 22) && longeDoPosto) s.getNavigation().moveTo(ox, Terra.CHAO + 1, oz, 1.15);
                continue;
            }
            // invasão de monstros: o soldado luta pela própria cabeça; o Druida cura e o Mago ataca por aqui
            if (tipo == DRU) curar(n, e, s, lado(n, r, e, false));
            if (tipo == MAG && magia(n, e, s, lado(n, r, e, true))) continue;
            LivingEntity alvo = s.getTarget();
            if (ordem != 0 && (alvo == null || !alvo.isAlive() || s.distanceToSqr(alvo) > 49)) {
                if (longeDoPosto) { s.setTarget(null); s.getNavigation().moveTo(ox, Terra.CHAO + 1, oz, 1.15); }
                continue;
            }
            if (alvo != null && alvo.isAlive() && !atiraDeLonge(s, alvo)) abrirCaminho(n, r, e, s, alvo.getX(), alvo.getZ());
        }
        if (bateuPortao && e.relogio % 2 == 0) n.playSound(null, new BlockPos(g[0], Terra.CHAO + 2, g[1]), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 1.2f, 0.8f);
        if (!e.portaoAberto && e.portao <= 0) {
            e.portaoAberto = true;
            r.portoesQuebrados |= 1 << e.lado;   // fica caído até o dono pagar o conserto
            GuerraReinos.marcarSujo();
            redesenharMuralha(n, r, fechados(e));
            n.playSound(null, new BlockPos(g[0], Terra.CHAO + 2, g[1]), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 2f, 0.8f);
            String[] ladosP = {"sul", "norte", "leste", "oeste"};
            avisar(n, r, (e.atacante != null ? "O portão " + ladosP[e.lado] + " caiu! O inimigo está entrando." : "O portão " + ladosP[e.lado] + " caiu! Os saqueadores estão entrando.")
                    + " Eles estão marcados no seu mapa.", ChatFormatting.RED);
            registrar(n, e, "portão caiu aos " + (agora - e.comecou) / 1000 + " s de luta");
        }
        // torres: um tiro a cada 2 segundos no inimigo mais próximo; quem atira é um dos vigias do topo (eles se revezam)
        if (e.relogio % 2 == 0) for (Estrutura t : r.estruturas) {
            int nv = GuerraReinos.vigiasDaTorre(t);
            if (nv <= 0) continue;
            if (e.coracoes.containsKey(t.id) && e.coracoes.get(t.id)[0] <= 0) {   // torre destruída nesta guerra: os vigias saem
                for (UUID id : e.vigias) { Entity v = n.getEntity(id); if (v != null && v.getPersistentData().getInt("frx_torre") == t.id) v.discard(); }
                continue;
            }
            double alcance = Balanco.alcanceTorre(t.nivel), melhor = alcance * alcance;
            Mob alvo = null;
            for (UUID id : e.mobs) if (n.getEntity(id) instanceof Mob m) {
                double d2 = (m.getX() - t.x - 0.5) * (m.getX() - t.x - 0.5) + (m.getZ() - t.z - 0.5) * (m.getZ() - t.z - 0.5);
                if (d2 < melhor) { melhor = d2; alvo = m; }
            }
            if (alvo == null) continue;
            int qual = (e.relogio / 2) % nv, numero = GuerraReinos.primeiroVigia(r, t) + qual;
            double[] de = GuerraReinos.postoDoVigia(t, qual);
            double ty = de[1] + 1.4;
            for (UUID id : e.vigias) if (n.getEntity(id) instanceof Mob v && v.getPersistentData().getInt("frx_torre") == t.id && v.getPersistentData().getInt("frx_vigia") == qual) {
                v.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, alvo.position().add(0, 1, 0));
                v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            ItemStack flecha = GuerraReinos.gastarFlecha(r);
            int passos = 8;
            for (int i = 1; i <= passos; i++) {
                double f = i / (double) passos;
                n.sendParticles(flecha.isEmpty() ? ParticleTypes.CRIT : ParticleTypes.ENCHANTED_HIT, de[0] + (alvo.getX() - de[0]) * f, ty + (alvo.getY() + 1 - ty) * f, de[2] + (alvo.getZ() - de[2]) * f, 1, 0, 0, 0, 0);
            }
            n.playSound(null, BlockPos.containing(de[0], ty, de[2]), SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 1f, 1f);
            alvo.hurt(n.damageSources().generic(), (float) (Balanco.danoTorre(t.nivel) * GuerraReinos.bonusArco(r, numero)));
            if (GuerraReinos.arcoComChama(r, numero)) alvo.setSecondsOnFire(4);
            if (flecha.is(Items.SPECTRAL_ARROW)) alvo.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200, 0));
            else if (!flecha.isEmpty()) for (net.minecraft.world.effect.MobEffectInstance ef : net.minecraft.world.item.alchemy.PotionUtils.getMobEffects(flecha)) {
                if (ef.getEffect().isInstantenous()) ef.getEffect().applyInstantenousEffect(null, null, alvo, ef.getAmplifier(), 1.0);
                else alvo.addEffect(new net.minecraft.world.effect.MobEffectInstance(ef.getEffect(), Math.max(40, ef.getDuration() / 8), ef.getAmplifier()));
            }
        }
        if (e.relogio % 15 == 0) retrato(n, r, e);
        String portaoTxt = e.temMuralha ? (e.portaoAberto ? " · portão caído" : " · portão " + (int) Math.ceil(Math.max(0, e.portao)) + "/" + (int) e.portaoMax) : "";
        if (e.atacante != null) e.barra.setName(Component.literal("⚔ " + r.nome + ": " + (int) Math.round(destruido(e) * 100) + "% destruído · " + e.mobs.size() + " atacantes · " + e.soldados.size() + " defensores" + portaoTxt));
        else e.barra.setName(Component.literal("⚔ Onda " + e.onda + "/" + Balanco.ONDAS + " · " + e.mobs.size() + " saqueadores · Coração " + (int) Math.ceil(Math.max(0, e.coracao)) + "/" + (int) e.coracaoMax + portaoTxt));
        e.barra.setProgress((float) (e.atacante != null ? destruido(e) : Math.max(0, Math.min(1, e.coracao / e.coracaoMax))));
        if (e.atacante != null ? destruido(e) >= 0.999 : e.coracao <= 0) { encerrar(n, r, e, -1); return; }
        if (e.atacante != null) {   // guerra: acaba quando o atacante fica sem ninguém, vai embora ou o tempo estoura
            ServerPlayer ap = n.getServer().getPlayerList().getPlayer(e.atacante);
            boolean presente = ap != null && GuerraReinos.noReino(ap, r), vivo = presente && ap.isAlive() && !ap.isSpectator();
            boolean aindaSolta = presente && ap.getPersistentData().contains(GuerraReinos.CERCO) && reservaTotal(e) > 0;   // voando, com tropa na reserva
            if (!presente || (e.mobs.isEmpty() && !vivo && !aindaSolta) || agora - e.comecou > Ajustes.guerraMinutos * 60_000L) encerrar(n, r, e, 2);
            return;
        }
        if (e.mobs.isEmpty()) {
            if (e.onda >= Balanco.ONDAS) { encerrar(n, r, e, 1); return; }
            e.fase = 2;
            e.proxima = agora + ENTRE_ONDAS_S * 1000L;
            avisar(n, r, "Onda " + e.onda + " derrotada. A próxima chega em " + ENTRE_ONDAS_S + " segundos.", ChatFormatting.GOLD);
        } else if (agora - e.comecou > LIMITE_S * 1000L) encerrar(n, r, e, 1);
    }

    /** O fim de uma guerra entre reinos: saque proporcional ao estrago no Coração, prestígio e escudo. */
    private static void fimGuerra(ServerLevel n, ReinoJogador def, Estado e, int resultado) {
        ReinoJogador atk = GuerraReinos.reino(e.atacante);
        ServerPlayer ap = n.getServer().getPlayerList().getPlayer(e.atacante), dp = n.getServer().getPlayerList().getPlayer(def.dono);
        if (ap != null && atk != null && GuerraReinos.noReino(ap, def) && !ap.isSpectator()) Terra.levar(ap, atk);   // quem caiu volta pelo levantarCaidos
        if (atk == null || resultado == 0) {
            Component c = Component.literal("A batalha foi anulada. Ninguém perdeu recursos.").withStyle(ChatFormatting.GRAY);
            if (ap != null) ap.displayClientMessage(c, false);
            if (dp != null) dp.displayClientMessage(c, false);
            return;
        }
        double dano = destruido(e);
        int pct = (int) Math.round(dano * 100);
        StringBuilder saque = new StringBuilder();
        double total = 0, fator = Balanco.fatorSaque(atk.nivelCastelo(), def.nivelCastelo());
        if (!e.teste) for (int i = 0; i < 4; i++) {
            double leva = Math.floor(def.rec[i] * Ajustes.saque * dano * fator);
            if (leva < 1) continue;
            def.rec[i] -= leva; atk.rec[i] += leva; total += leva;
            saque.append(saque.length() > 0 ? ", " : "").append(Balanco.numero(leva)).append(' ').append(Balanco.RECURSO[i].toLowerCase(java.util.Locale.ROOT));
        }
        boolean venceu = dano >= 0.5 || e.coracao <= 0;
        int danificadas = 0;
        if (!e.teste) {   // as estruturas que tiveram o coração destruído ficam danificadas: param de funcionar até o conserto
            for (Estrutura x : def.estruturas) { double[] c = e.coracoes.get(x.id); if (c != null && c[0] <= 0 && !x.emObra() && !x.danificada) { x.danificada = true; x.visual = -1; danificadas++; } }
        }
        String estrago = danificadas > 0 ? " " + danificadas + (danificadas == 1 ? " estrutura ficou danificada" : " estruturas ficaram danificadas") + " (conserto na aba Estruturas)." : "";
        if (venceu) { atk.vitorias++; atk.prestigio += dano >= 0.999 ? 5 : 3; def.derrotas++; }
        else { def.resistiu++; def.prestigio += 2; }
        def.perdaSaque += total;
        boolean escudo = !e.teste && (dano > 0.5 || def.perdaSaque >= Ajustes.escudoPerda);
        if (escudo) { def.escudoAte = System.currentTimeMillis() + Ajustes.escudoHoras * 3_600_000L; def.perdaSaque = 0; }
        String levou = e.teste ? " Guerra de teste: nada foi saqueado." : saque.length() > 0 ? " Saque: " + saque + "." : " Nada foi saqueado.";
        String resumo = dano >= 0.999 ? "Reino 100% destruído: vitória total" : venceu ? "Vitória: " + pct + "% do reino destruído" + (e.coracao <= 0 ? " (o Coração do Castelo caiu)" : "") : "Ataque repelido: só " + pct + "% do reino destruído";
        Component paraAtk = Component.literal("⚔ " + resumo + " no reino de " + def.nome + "." + levou + (venceu ? " Prestígio +" + (dano >= 0.999 ? 5 : 3) + "." : "")).withStyle(venceu ? ChatFormatting.GREEN : ChatFormatting.RED);
        Component paraDef = Component.literal("⚔ " + atk.nome + " atacou seu reino. " + resumo + "." + (e.teste ? " Guerra de teste: você não perdeu nada." : saque.length() > 0 ? " Levaram: " + saque + "." : " Não levaram nada.")
                + estrago + (venceu ? "" : " Prestígio +2.") + (escudo ? " Seu reino ganhou um escudo de " + Ajustes.escudoHoras + " horas." : "")).withStyle(venceu ? ChatFormatting.RED : ChatFormatting.GREEN);
        if (ap != null) { ap.displayClientMessage(paraAtk, false); ap.playNotifySound(venceu ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 0.6f, 1f); }
        if (dp != null) dp.displayClientMessage(paraDef, false);
        for (ServerPlayer x : n.players()) if (x != ap && x != dp && GuerraReinos.noReino(x, def)) x.displayClientMessage(paraDef, false);
        FrxWorld.LOG.info("Guerra dos Reinos: {} x {}: {}% destruído, saque {}{}.", atk.nome, def.nome, pct, (long) total, e.teste ? " (teste)" : "");
        registrar(n, e, "resultado: " + resumo + " · saque " + (e.teste ? "nenhum (teste)" : (long) total + " recursos (fator " + fator + " pela diferença de Castelo)") + " · " + danificadas + " estruturas danificadas" + (escudo ? " · escudo dado" : "")
                + " · tropas que restam ao atacante: " + tropasTxt(atk.tropas) + " · ao defensor: " + tropasTxt(def.tropas));
    }

    /** resultado: 1 vitória, -1 derrota, 0 anulada; 2 = guerra encerrada pelo que foi feito até ali. */
    static void encerrar(ServerLevel n, ReinoJogador r, Estado e, int resultado) {
        ATIVAS.remove(e.reino);
        if (r != null) segurarArea(n, r, e, false);
        for (ServerPlayer p : n.getServer().getPlayerList().getPlayers()) marcarNoMapa(p, 0, 0, 0, 0, "");   // tira o ponto "Inimigos" do mapa
        if (e.atacante != null) FORA.remove(e.atacante);
        e.barra.removeAllPlayers();
        for (UUID id : e.mobs) { Entity m = n.getEntity(id); if (m != null) m.discard(); GuerraReinos.MOBS_VIVOS.remove(id); }
        for (UUID id : e.soldados.keySet()) { Entity m = n.getEntity(id); if (m != null) m.discard(); GuerraReinos.MOBS_VIVOS.remove(id); }
        for (UUID id : e.montarias) { Entity m = n.getEntity(id); if (m != null) m.discard(); GuerraReinos.MOBS_VIVOS.remove(id); }
        for (UUID id : e.vigias) { Entity m = n.getEntity(id); if (m != null) m.discard(); GuerraReinos.MOBS_VIVOS.remove(id); }
        int decoAberta = e.quebrados.size();
        devolverDecoracao(n, e);
        if (r == null) return;
        if (e.temMuralha && e.fase > 0) redesenharMuralha(n, r, new boolean[]{false, false, false, false});
        GuerraReinos.tirarMoradores(n, r.dono);   // os figurantes voltam no próximo passo do relógio
        if (e.fase > 0) for (Estrutura es : r.estruturas) if (es.tipo != Tipo.MURALHA) es.visual = -1;   // o que o dono quebrou na luta é refeito
        GuerraReinos.marcarSujo();
        registrar(n, e, "terminou: " + (resultado == 0 ? "anulada" : e.atacante != null ? (int) Math.round(destruido(e) * 100) + "% destruído" : resultado > 0 ? "defesa venceu" : "o Coração caiu")
                + " · " + (e.fase > 0 ? (System.currentTimeMillis() - e.comecou) / 1000 + " s de luta" : "ainda no aviso") + " · sobraram " + e.mobs.size() + " atacantes e " + e.soldados.size() + " defensores"
                + " · Coração " + (int) Math.max(0, e.coracao) + "/" + (int) e.coracaoMax + " · decoração aberta: " + decoAberta + " blocos");
        if (e.atacante != null) { fimGuerra(n, r, e, resultado); return; }
        if (resultado == 0) { avisar(n, r, e.automatica ? "A invasão foi anulada. Ela volta quando o dono estiver no reino." : "A invasão foi anulada.", ChatFormatting.GRAY); return; }
        if (e.automatica) {
            r.autoDia = GuerraReinos.diaDeHoje();
            if (resultado > 0) { r.defesas++; r.prestigio += e.forca; } else r.quedas++;
        }
        String caido = e.temMuralha && (r.portoesQuebrados & (1 << e.lado)) != 0 ? " O portão atacado caiu: conserte na aba Estruturas, em Muralha." : "";
        if (resultado > 0) {
            long premio = e.comPremio ? Balanco.premioInvasao(r.nivelCastelo(), e.forca) : 0;
            r.rec[Balanco.COIN] += premio;
            avisar(n, r, "✦ Vitória! O reino de " + r.nome + " resistiu à invasão." + (premio > 0 ? " Prêmio: " + premio + " FRX-Coin." : e.automatica ? " Prestígio +" + e.forca + " (total " + r.prestigio + ")." : " (Sem prêmio: as invasões de treino premiadas de hoje já foram.)") + caido, ChatFormatting.GREEN);
            for (ServerPlayer p : n.players()) if (GuerraReinos.noReino(p, r)) p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1f);
        } else {
            StringBuilder perdeu = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                double leva = Math.floor(r.rec[i] * Balanco.perdaInvasao());
                r.rec[i] -= leva;
                if (leva >= 1) perdeu.append(perdeu.length() > 0 ? ", " : "").append(Balanco.numero(leva)).append(' ').append(Balanco.RECURSO[i].toLowerCase(java.util.Locale.ROOT));
            }
            avisar(n, r, "✖ O Coração caiu. Os saqueadores levaram " + (perdeu.length() > 0 ? perdeu : "o pouco que havia") + "." + caido, ChatFormatting.RED);
            for (ServerPlayer p : n.players()) if (GuerraReinos.noReino(p, r)) p.playNotifySound(SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 0.4f, 0.8f);
        }
    }

    /** Servidor desligando: toda invasão é anulada, com a decoração e os portões de volta ao lugar. */
    static void encerrarTudo(ServerLevel n) {
        for (Estado e : new ArrayList<>(ATIVAS.values())) {
            try { if (n != null) encerrar(n, GuerraReinos.reino(e.reino), e, 0); } catch (Exception ex) { FrxWorld.LOG.warn("Guerra dos Reinos: invasão não encerrou direito", ex); }
            e.barra.removeAllPlayers();
        }
        ATIVAS.clear();
    }
}
