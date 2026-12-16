package br.com.frxcode.frxworld.guerra;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.guerra.Balanco.Tipo;
import br.com.frxcode.frxworld.guerra.ReinoJogador.Estrutura;
import br.com.frxcode.frxworld.moedas.Moedas;
import br.com.frxcode.frxworld.rede.AbrirMenu;
import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Guerra dos Reinos, Fatia 1: o reino de cada jogador (sem guerra ainda).
 *  - /reino abre o menu. Sem reino, abre a fundação (nome e cor do estandarte). Um reino por conta.
 *  - Reino inicial: Castelo 1, Armazém, Casa (3 aldeões) e 1 construtor, num hexágono livre do mapa (do centro para fora).
 *  - Loja: o jogador compra a planta, clica no chão do terreno e um construtor ergue. Obras levam tempo real e andam offline.
 *  - Produção por conta (não por entidade): cada estrutura acumula e o jogador coleta, até o limite do Armazém.
 *  - FRX-Coin: venda de minérios no Posto de Venda e conversão de ouro do mundo principal (só de ida, com limite diário).
 *  - Enquanto o arquivo frx_reinos/aberto.txt não existir, só admin usa (o sistema está em desenvolvimento).
 * Admin: /frx reinos abrir|fechar|lista|tempo|recursos|nivel|apagar|redesenhar|vitrine|ir.
 */
public class GuerraReinos {
    public static final int ABRIR = 0, COLETAR = 1, MELHORAR = 2, ALDEAO = 3, COMPRAR = 4, VENDER = 5, DECO = 6, SAIR = 7, DISTRIBUIR = 8, ENTRAR = 9, CONVERTER = 10, CASA = 11, MOVER = 12, DEMOLIR = 13, VISITAR = 14, TREINAR = 15, CANCELAR_FILA = 16, DISPENSAR = 17, INVASAO = 18, CONSERTAR = 19, ATACAR = 20, PONTO = 21, COMANDANTE = 22, ORDEM = 23;
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final String PLANTA = "frx_planta", MUDANCA = "frx_mover", TAG_TXT = "frx_gr_txt";

    /** Itens de decoração: nome, item, quantidade, recurso (índice do Balanco) e preço. */
    private record Deco(String nome, Item item, int qtd, int recurso, int preco) {}
    private static final List<Deco> DECOS = new ArrayList<>();
    static {
        DECOS.add(new Deco("Ferramentas de pedra", Items.STONE_PICKAXE, 1, Balanco.PEDRA, 15));
        DECOS.add(new Deco("Tábuas de carvalho", Items.OAK_PLANKS, 32, Balanco.MADEIRA, 8));
        DECOS.add(new Deco("Tábuas de abeto", Items.SPRUCE_PLANKS, 32, Balanco.MADEIRA, 8));
        DECOS.add(new Deco("Troncos de carvalho", Items.OAK_LOG, 16, Balanco.MADEIRA, 12));
        DECOS.add(new Deco("Escadas de carvalho", Items.OAK_STAIRS, 16, Balanco.MADEIRA, 6));
        DECOS.add(new Deco("Lajes de carvalho", Items.OAK_SLAB, 32, Balanco.MADEIRA, 6));
        DECOS.add(new Deco("Cercas", Items.OAK_FENCE, 16, Balanco.MADEIRA, 6));
        DECOS.add(new Deco("Portas", Items.OAK_DOOR, 2, Balanco.MADEIRA, 4));
        DECOS.add(new Deco("Tochas", Items.TORCH, 16, Balanco.MADEIRA, 4));
        DECOS.add(new Deco("Folhas", Items.OAK_LEAVES, 16, Balanco.MADEIRA, 4));
        DECOS.add(new Deco("Pedregulho", Items.COBBLESTONE, 32, Balanco.PEDRA, 8));
        DECOS.add(new Deco("Tijolos de pedra", Items.STONE_BRICKS, 32, Balanco.PEDRA, 12));
        DECOS.add(new Deco("Cascalho", Items.GRAVEL, 32, Balanco.PEDRA, 6));
        DECOS.add(new Deco("Vidro", Items.GLASS, 16, Balanco.PEDRA, 8));
        DECOS.add(new Deco("Lanternas", Items.LANTERN, 8, Balanco.PEDRA, 10));
        DECOS.add(new Deco("Flores", Items.POPPY, 8, Balanco.COMIDA, 4));
        DECOS.add(new Deco("Lã da cor do reino", Items.WHITE_WOOL, 16, Balanco.COMIDA, 8));
    }

    /** Versão dos modelos das estruturas: ao subir, os reinos já desenhados são redesenhados. */
    private static final int MODELOS = 3;
    private static final Map<UUID, ReinoJogador> REINOS = new HashMap<>();
    private static boolean carregado, sujo, aberto;
    /** Reinos com alguém dentro agora, e os letreiros de cada estrutura deles. */
    private static final Map<UUID, Map<Integer, UUID>> LETREIROS = new HashMap<>();
    private static final Map<UUID, Map<Integer, String>> TEXTOS = new HashMap<>();
    /** Letreiros criados desde que o servidor ligou. Os que sobraram de antes somem ao carregar (evita letreiro em dobro). */
    private static final Set<UUID> LETREIROS_VIVOS = new HashSet<>();
    /** Aldeões e construtores à vista nos reinos com alguém dentro: reino → entidades, e a "assinatura" de quem está onde. */
    private static final Map<UUID, List<UUID>> MORADORES = new HashMap<>();
    private static final Map<UUID, String> MORADORES_SIG = new HashMap<>();
    private static final Map<UUID, int[]> MORADOR_CASA = new HashMap<>();
    static final Set<UUID> MOBS_VIVOS = new HashSet<>();
    private static final int MAX_MORADORES = 14, MAX_SOLDADOS = 8;
    private static final String GUARDA_MOD = "guardvillagers:guard";
    /** Vitrine dos modelos (admin): fila de {tipo, nível} a desenhar no hexágono do centro, três por segundo. */
    private static final java.util.ArrayDeque<int[]> VITRINE = new java.util.ArrayDeque<>();

    // ------------------------------------------------------------------ arquivo

    private static Path arquivo(MinecraftServer s) { return Terra.pasta(s).resolve("reinos.dat"); }

    private static void carregar(MinecraftServer s) {
        if (carregado) return;
        carregado = true;
        REINOS.clear();
        aberto = Files.exists(Terra.pasta(s).resolve("aberto.txt"));
        Path a = arquivo(s);
        if (!Files.exists(a)) return;
        try {
            CompoundTag t = NbtIo.readCompressed(a.toFile());
            for (Tag e : t.getList("reinos", Tag.TAG_COMPOUND)) {
                ReinoJogador r = ReinoJogador.ler((CompoundTag) e);
                if (r.hex() != null) REINOS.put(r.dono, r);
            }
            PONTOS.clear();
            for (Tag e : t.getList("pontos", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) e;
                if (!c.hasUUID("dono") || c.getInt("i") < 0 || c.getInt("i") >= Hex.RECURSOS.size()) continue;
                Ponto pt = new Ponto();
                pt.dono = c.getUUID("dono");
                int[] g = c.getIntArray("tropas");
                for (int i = 0; i < g.length && i < pt.tropas.length; i++) pt.tropas[i] = Math.max(0, g[i]);
                PONTOS.put(c.getInt("i"), pt);
            }
            DORMINDO.clear();
            for (Tag e : t.getList("dormindo", Tag.TAG_COMPOUND)) { CompoundTag d = (CompoundTag) e; if (d.hasUUID("dono")) DORMINDO.put(d.getUUID("dono"), d); }
            // se o servidor parou no meio de uma invasão, os portões ficaram fechados: a muralha é desenhada de novo
            for (ReinoJogador r : REINOS.values()) { Estrutura m = r.muralha(); if (m != null) m.visual = -1; }
            if (t.getInt("modelos") != MODELOS) {   // os modelos mudaram: tudo é desenhado de novo quando alguém entrar no reino
                for (ReinoJogador r : REINOS.values()) for (Estrutura e : r.estruturas) e.visual = -1;
                sujo = true;
            }
            FrxWorld.LOG.info("Guerra dos Reinos: {} reino(s) carregado(s).", REINOS.size());
        } catch (Exception e) { FrxWorld.LOG.error("Guerra dos Reinos: não li reinos.dat", e); }
    }

    private static void gravar(MinecraftServer s) {
        if (!carregado) return;
        sujo = false;
        Path a = arquivo(s), temp = a.resolveSibling("reinos.tmp"), copia = a.resolveSibling("reinos.bak");
        try {
            Files.createDirectories(a.getParent());
            CompoundTag t = new CompoundTag();
            ListTag l = new ListTag();
            for (ReinoJogador r : REINOS.values()) l.add(r.salvar());
            t.put("reinos", l);
            ListTag pts = new ListTag();
            for (Map.Entry<Integer, Ponto> x : PONTOS.entrySet()) { CompoundTag c = new CompoundTag(); c.putInt("i", x.getKey()); c.putUUID("dono", x.getValue().dono); c.putIntArray("tropas", x.getValue().tropas); pts.add(c); }
            t.put("pontos", pts);
            ListTag dorm = new ListTag();
            dorm.addAll(DORMINDO.values());
            t.put("dormindo", dorm);
            t.putInt("modelos", MODELOS);
            NbtIo.writeCompressed(t, temp.toFile());
            if (Files.exists(a)) Files.copy(a, copia, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, a, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) { FrxWorld.LOG.error("Guerra dos Reinos: não gravei reinos.dat", e); sujo = true; }
    }

    @SubscribeEvent
    public void aoLigar(ServerStartedEvent ev) { carregado = false; carregar(ev.getServer()); }

    @SubscribeEvent
    public void aoDesligar(ServerStoppingEvent ev) { Invasao.encerrarTudo(Terra.mundo(ev.getServer())); if (carregado) gravar(ev.getServer()); LETREIROS.clear(); TEXTOS.clear(); MORADORES.clear(); MORADORES_SIG.clear(); MORADOR_CASA.clear(); carregado = false; }

    static ReinoJogador reino(UUID dono) { return REINOS.get(dono); }
    static void marcarSujo() { sujo = true; }
    /** O jogador está dentro do hexágono deste reino. */
    static boolean noReino(Player p, ReinoJogador r) { return r != null && Terra.aqui(p.level()) && noHex(Hex.em(p.getX(), p.getZ())) == r; }

    public static ReinoJogador de(ServerPlayer p) { carregar(p.server); return REINOS.get(p.getUUID()); }

    private static ReinoJogador noHex(Hex.Casa c) {
        if (c == null || !c.reino()) return null;
        for (ReinoJogador r : REINOS.values()) if (r.casa == c.indice()) return r;
        return null;
    }

    /** O reino dono do bloco (x, z), se o bloco estiver dentro do terreno de algum. */
    public static ReinoJogador reinoEm(int x, int z) {
        ReinoJogador r = noHex(Hex.em(x, z));
        return r != null && r.noLote(x, z) ? r : null;
    }

    private static boolean liberado(ServerPlayer p) { carregar(p.server); return aberto || p.hasPermissions(2); }

    // ------------------------------------------------------------------ fundar

    /** Vem da tela de fundação: nome do reino e cor do estandarte. */
    public static void fundar(ServerPlayer p, int cor, String texto) {
        if (!liberado(p)) return;
        acordar(p);
        if (de(p) != null) { aviso(p, "Você já tem um reino.", false); return; }
        String nome = texto == null ? "" : texto.trim().replaceAll("\\s+", " ");
        if (!nome.matches("[\\p{L}\\p{N}][\\p{L}\\p{N} ]{1,22}[\\p{L}\\p{N}]")) { fundacao(p, "O nome precisa ter de 3 a 24 letras ou números."); return; }
        for (ReinoJogador o : REINOS.values()) if (o.nome.equalsIgnoreCase(nome)) { fundacao(p, "Já existe um reino com esse nome."); return; }
        String trava = Terra.travaEntrada(p);
        if (trava != null) { fundacao(p, trava); return; }
        int livre = -1;
        for (Hex.Casa c : Hex.REINOS) if (noHex(c) == null) { livre = c.indice(); break; }
        if (livre < 0) { fundacao(p, "A Terra dos Reinos está cheia: os 20 lugares estão ocupados."); return; }
        long agora = System.currentTimeMillis();
        ReinoJogador r = new ReinoJogador();
        r.dono = p.getUUID(); r.nick = p.getGameProfile().getName(); r.nome = nome; r.cor = Math.floorMod(cor, 16); r.casa = livre;
        r.criado = agora; r.ultimoAcesso = agora; r.calculado = agora;
        r.escudoAte = agora + Ajustes.escudoNovoHoras * 3_600_000L;   // reino novo começa protegido
        System.arraycopy(Balanco.INICIAL, 0, r.rec, 0, 4);
        pronta(r, Tipo.CASTELO, 0, 0);
        pronta(r, Tipo.ARMAZEM, -22, 6);
        pronta(r, Tipo.CASA, 22, 6);
        REINOS.put(r.dono, r);
        gravar(p.server);
        ServerLevel terra = Terra.mundo(p.server);
        if (terra != null) {   // o reino inicial já aparece pronto quando o dono chega
            for (Estrutura e : r.estruturas) { Modelos.desenhar(terra, e.x, e.z, e.tipo, e.nivel, r.cor); e.visual = e.nivel; }
            borda(terra, r, r.lote(), true);
            r.loteMarcado = r.lote();
        }
        if (!Terra.entrar(p, r)) { REINOS.remove(r.dono); gravar(p.server); return; }
        darFerramentas(p);
        br.com.frxcode.frxworld.progressao.Sistema.avisar(p, "Reino de " + r.nome + " fundado",
                "Este é o seu reino: Castelo, Armazém, uma Casa com 3 aldeões e 1 construtor. Use /reino para abrir o menu: compre uma Serraria, uma Pedreira e uma Fazenda na Loja e coloque os aldeões para trabalhar. Para voltar ao mundo, /reino sair.",
                br.com.frxcode.frxworld.progressao.Sistema.OURO);
        FrxWorld.LOG.info("Guerra dos Reinos: {} fundou o reino {} no hexágono {}.", r.nick, r.nome, livre);
    }

    private static void pronta(ReinoJogador r, Tipo t, int dx, int dz) {
        Estrutura e = new Estrutura();
        e.id = r.proximoId++; e.tipo = t; e.nivel = 1; e.x = r.cx() + dx; e.z = r.cz() + dz;
        r.estruturas.add(e);
    }

    private static void darFerramentas(ServerPlayer p) {
        for (Item i : new Item[]{Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SHOVEL}) p.getInventory().add(new ItemStack(i));
    }

    private static void fundacao(ServerPlayer p, String msg) {
        CompoundTag d = new CompoundTag();
        d.putBoolean("fundar", true);
        d.putString("msg", msg == null ? "" : msg);
        d.putInt("vagas", Hex.REINOS.size() - REINOS.size());
        Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new AbrirMenu("reino", d));
    }

    // ------------------------------------------------------------------ menu

    private static void aviso(ServerPlayer p, String texto, boolean ok) {
        p.displayClientMessage(Component.literal(texto).withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED), false);
    }

    private static LocalDate hoje() { return LocalDate.now(FUSO); }

    private static int conversaoRestante(ReinoJogador r) {
        return r.convDia.equals(hoje().toString()) ? Math.max(0, Balanco.OURO_POR_DIA - r.convHoje) : Balanco.OURO_POR_DIA;
    }

    /** Abre (ou atualiza) o menu do reino. foco: id de uma estrutura para abrir já nela (0 = nenhuma). */
    public static void abrir(ServerPlayer p, int aba, int foco, String msg, boolean ok) {
        if (!liberado(p)) { aviso(p, "A Guerra dos Reinos ainda está em construção. Em breve!", false); return; }
        acordar(p);
        ReinoJogador r = de(p);
        if (r == null) { fundacao(p, ""); return; }
        long agora = System.currentTimeMillis();
        if (r.atualizar(agora)) sujo = true;
        CompoundTag d = new CompoundTag();
        d.putInt("aba", aba); d.putInt("foco", foco); d.putString("msg", msg == null ? "" : msg); d.putBoolean("ok", ok);
        d.putString("nome", r.nome); d.putInt("cor", r.cor); d.putInt("castelo", r.nivelCastelo()); d.putInt("lote", r.lote());
        d.putBoolean("dentro", Terra.aqui(p.level()));
        d.putBoolean("emCasa", Terra.aqui(p.level()) && noHex(Hex.em(p.getX(), p.getZ())) == r);
        d.putString("heroi", r.nivelCastelo() < Balanco.NIVEL_MAX ? "Próximo Castelo pede rank " + br.com.frxcode.frxworld.progressao.ConfigJogo.nomeRank(rankDoCastelo(r.nivelCastelo() + 1)) + " na Guilda" : "");
        d.putBoolean("comandante", p.getPersistentData().contains(COMANDANTE_TAG)); d.putBoolean("semSoldo", r.semSoldo);
        d.putInt("prestigio", r.prestigio); d.putInt("defesas", r.defesas); d.putInt("quedas", r.quedas);
        d.putInt("vitorias", r.vitorias); d.putInt("derrotas", r.derrotas); d.putInt("resistiu", r.resistiu);
        d.putLong("escudo", Math.max(0, r.escudoAte - agora));
        d.putString("guerra", guerraAberta() ? (Ajustes.guerraTeste ? "Guerra aberta (teste: sem saque)" : "Guerra aberta") : "Guerra fechada: abre no sábado e no domingo");
        for (int i = 0; i < 4; i++) { d.putDouble("rec" + i, r.rec[i]); d.putDouble("min" + i, r.minerios[i]); }
        d.putLong("cap", r.capacidade()); d.putInt("pop", r.populacao()); d.putInt("alocados", r.alocados());
        d.putInt("construtores", r.construtores()); d.putInt("livres", r.construtoresLivres()); d.putBoolean("semComida", r.semComida);
        d.putInt("posto", r.nivelPosto()); d.putInt("conv", conversaoRestante(r)); d.putLong("bolsa", Moedas.contar(p));
        double valor = 0;
        for (int i = 0; i < 4; i++) valor += Math.floor(r.minerios[i]) * Balanco.PRECO_MINERIO[i];
        d.putLong("valorMinerios", (long) Math.floor(valor * Balanco.bonusPosto(Math.max(1, r.nivelPosto()))));
        ListTag es = new ListTag();
        for (Estrutura e : r.estruturas) {
            CompoundTag t = new CompoundTag();
            t.putInt("id", e.id); t.putString("tipo", e.tipo.name()); t.putString("nome", e.tipo.nome); t.putInt("nivel", e.nivel);
            t.putBoolean("principal", e.tipo.principal); t.putBoolean("produz", e.tipo.produz());
            t.putInt("aldeoes", e.aldeoes); t.putInt("vagas", Balanco.vagas(e.tipo, Math.max(1, e.nivel)));
            t.putDouble("acumulado", e.acumulado); t.putDouble("teto", e.tipo.produz() ? r.teto(e) : 0); t.putDouble("taxa", r.taxa(e));
            t.putInt("recurso", e.tipo.recurso());
            t.putLong("resta", e.emObra() ? Math.max(0, e.obraFim - agora) : 0);
            t.putLong("total", e.emObra() ? Math.max(1, e.obraFim - e.obraInicio) : 0);
            if (e.tipo.principal && e.nivel > 0 && e.nivel < Balanco.NIVEL_MAX && !e.danificada) {
                t.putLongArray("custo", Balanco.custo(e.tipo, e.nivel + 1, 0));
                t.putLong("tempo", Balanco.tempoMs(e.tipo, e.nivel + 1));
                String trava = r.travaMelhoria(e);
                if (trava == null && e.tipo == Tipo.CASTELO) trava = travaRank(p, e.nivel + 1);
                t.putString("trava", trava == null ? "" : trava);
            }
            String info = switch (e.tipo) {
                case CASA -> "Abriga " + Balanco.moradores(e.nivel) + " aldeões";
                case ARMAZEM -> "Guarda " + Balanco.numero(Balanco.capacidade(e.nivel)) + " de cada recurso";
                case CASTELO -> "Terreno de " + r.lote() + " blocos";
                case POSTO -> "Preço dos minérios +" + Math.round((Balanco.bonusPosto(e.nivel) - 1) * 100) + "%";
                case CABANA -> "+1 construtor";
                case TORRE -> "Alcance " + (int) Balanco.alcanceTorre(Math.max(1, e.nivel)) + " blocos · dano " + Balanco.numero(Balanco.danoTorre(Math.max(1, e.nivel))) + " a cada 2 s · " + Math.max(1, vigiasDaTorre(e)) + " vigia(s) no topo";
                case MURALHA -> r.portoesCaidos() > 0 ? "§c" + r.portoesCaidos() + (r.portoesCaidos() == 1 ? " portão caído" : " portões caídos") + ": não seguram ninguém até o conserto"
                        : "Portões com " + (int) Balanco.vidaPortao(Math.max(1, e.nivel)) + " de vida";
                case QUARTEL -> "Treina soldados · força das tropas: nível " + Math.max(1, e.nivel);
                case ACAMPAMENTO -> "Abriga " + Balanco.vagasTropa(e.nivel) + " vagas de tropa";
                default -> Balanco.numero(Balanco.producaoHora(e.tipo, Math.max(1, e.nivel))) + " por hora com todos os aldeões";
            };
            if (e.danificada) info = e.conserto ? "§6Em conserto" : "§cDanificada na guerra: não funciona até o conserto";
            t.putString("info", info);
            if (e.danificada && !e.emObra()) {
                long[] c = r.custoConserto(e);
                StringBuilder tx = new StringBuilder();
                for (int i = 0; i < 4; i++) if (c[i] > 0) tx.append(tx.length() > 0 ? ", " : "").append(Balanco.numero(c[i])).append(' ').append(Balanco.RECURSO[i].toLowerCase(java.util.Locale.ROOT));
                t.putString("conserto", "Consertar (" + Balanco.tempo(r.tempoConserto(e)) + "): " + (tx.length() > 0 ? tx : "sem custo"));
                t.putBoolean("consertoOk", r.pode(c) && r.construtoresLivres() > 0 && !Invasao.ativa(r.dono));
            }
            if (e.tipo == Tipo.MURALHA && r.portoesCaidos() > 0) {
                long[] c = r.custoConserto();
                t.putString("conserto", "Consertar portões: " + Balanco.numero(c[0]) + " madeira, " + Balanco.numero(c[1]) + " pedra");
                t.putBoolean("consertoOk", r.pode(c) && !Invasao.ativa(r.dono));
            }
            es.add(t);
        }
        d.put("estruturas", es);
        ListTag loja = new ListTag();
        for (Tipo t : Tipo.values()) {
            if (t == Tipo.CASTELO) continue;
            CompoundTag c = new CompoundTag();
            c.putInt("tipo", t.ordinal()); c.putString("nome", t.nome); c.putString("desc", t.descricao);
            c.putInt("tem", r.quantas(t)); c.putInt("limite", Balanco.limite(t, r.nivelCastelo())); c.putInt("lado", t.lado);
            c.putLongArray("custo", Balanco.custo(t, 1, r.quantas(t))); c.putLong("tempo", Balanco.tempoMs(t, 1));
            String trava = r.travaCompra(t);
            c.putString("trava", trava == null ? "" : trava);
            loja.add(c);
        }
        d.put("loja", loja);
        ListTag deco = new ListTag();
        for (Deco x : DECOS) {
            CompoundTag c = new CompoundTag();
            Item item = x.item == Items.WHITE_WOOL ? Modelos.la(r.cor).asItem() : x.item;
            c.putString("nome", x.nome); c.putString("item", String.valueOf(ForgeRegistries.ITEMS.getKey(item))); c.putInt("qtd", x.qtd);
            c.putInt("recurso", x.recurso); c.putInt("preco", x.preco);
            deco.add(c);
        }
        d.put("deco", deco);
        // exército
        d.putInt("vagasTropa", r.vagasTropas()); d.putInt("usadoTropa", r.espacoComFila()); d.putInt("quartel", r.nivelQuartel());
        d.putInt("filaTam", r.fila.size());
        d.putLong("treinoResta", r.fila.isEmpty() ? 0 : Math.max(0, r.treinoFim - agora));
        d.putString("treinoNome", r.fila.isEmpty() ? "" : Balanco.Tropa.values()[r.fila.get(0)].nome);
        if (!r.invDia.equals(hoje().toString())) { r.invDia = hoje().toString(); r.invHoje = 0; }
        d.putInt("invPremio", Math.max(0, Balanco.INVASOES_COM_PREMIO - r.invHoje)); d.putBoolean("invAtiva", Invasao.ativa(r.dono));
        d.putLong("invValor", Balanco.premioInvasao(r.nivelCastelo(), 1));
        ListTag tropas = new ListTag();
        for (Balanco.Tropa t : Balanco.Tropa.values()) {
            CompoundTag c = new CompoundTag();
            int naFila = 0;
            for (int i : r.fila) if (i == t.ordinal()) naFila++;
            c.putString("nome", t.nome); c.putString("desc", t.descricao); c.putInt("qtd", r.tropas[t.ordinal()]); c.putInt("fila", naFila);
            c.putInt("espaco", t.espaco); c.putInt("quartel", t.quartel); c.putLongArray("custo", t.custo); c.putLong("tempo", t.tempoMs / Math.max(1, r.quarteis()));
            String t1 = r.travaTreino(t, 1), t5 = r.travaTreino(t, 5);
            c.putString("trava", t1 == null ? "" : t1); c.putBoolean("pode5", t5 == null);
            tropas.add(c);
        }
        d.put("tropas", tropas);
        ListTag mapa = new ListTag();
        for (Hex.Casa c : Hex.TODAS) {
            CompoundTag h = new CompoundTag();
            h.putInt("q", c.q()); h.putInt("r", c.r()); h.putBoolean("reino", c.reino());
            if (!c.reino()) {
                Ponto pt = PONTOS.get(c.indice());
                ReinoJogador dp = pt == null ? null : REINOS.get(pt.dono);
                h.putInt("ponto", c.indice());
                h.putString("pontoNome", "Ponto de " + Balanco.RECURSO[recursoPonto(c)].toLowerCase(java.util.Locale.ROOT));
                h.putString("pontoTaxa", "Rende " + Balanco.numero(rendaPonto(c)) + " por hora a quem segura");
                h.putString("pontoDono", dp == null ? "Sem dono: guarda de força " + (int) forcaNeutra(c) : (dp == r ? "É seu" : "De " + dp.nome) + " · guarnição de força " + (int) Math.ceil(forca(dp, pt.tropas)));
                h.putInt("pontoCor", dp == null ? -1 : dp.cor);
                h.putBoolean("pontoMeu", dp == r);
                String tp = travaPonto(r, c.indice());
                h.putString("travaPonto", tp == null ? "" : tp);
                h.putString("pontoForca", "Sua força: " + (int) Math.ceil(forca(r, r.tropas)));
            }
            ReinoJogador o = noHex(c);
            if (o != null) {
                o.atualizar(agora);
                h.putString("nome", o.nome); h.putString("nick", o.nick); h.putInt("cor", o.cor); h.putInt("nivel", o.nivelCastelo()); h.putInt("casa", o.casa);
                h.putBoolean("meu", o == r);
                h.putLong("escudo", Math.max(0, o.escudoAte - agora));
                h.putInt("prestigio", o.prestigio);
                if (o != r) {
                    String tg = travaAtaque(p, r, o);
                    double fs = Balanco.fatorSaque(r.nivelCastelo(), o.nivelCastelo());
                    h.putString("travaAtaque", tg != null ? tg : fs != 1.0 ? "Saque contra este reino: " + Math.round(fs * 100) + "% do normal." : "");
                    h.putBoolean("podeAtacar", tg == null);
                }
            }
            mapa.add(h);
        }
        d.put("mapa", mapa);
        Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new AbrirMenu("reino", d));
    }

    /** Ações do menu (cliente → servidor). npc = id da estrutura ou índice; valor = argumento. */
    public static void acao(ServerPlayer p, AcaoMenu a) {
        if (!liberado(p)) return;
        ReinoJogador r = de(p);
        int aba = (int) (a.valor() >> 32), arg = (int) (a.valor() & 0xFFFFFFFFL);
        if (a.acao() == ABRIR) { abrir(p, arg, 0, "", true); return; }
        if (a.acao() == ORDEM) { if (r != null && Terra.aqui(p.level())) ordemTecla(p, r, arg); return; }   // teclas de ordem (Controles → FRX-WORLD)
        if (r == null) { fundacao(p, ""); return; }
        long agora = System.currentTimeMillis();
        r.atualizar(agora);
        r.ultimoAcesso = agora;
        sujo = true;
        boolean aqui = Terra.aqui(p.level());
        switch (a.acao()) {
            case ENTRAR -> { if (!aqui && Terra.entrar(p, r)) fechar(p); }
            case SAIR -> { if (aqui) { tirarPlantas(p); Terra.sair(p); fechar(p); } }
            case CASA -> { if (aqui) { Terra.levar(p, r); fechar(p); } }
            case CONVERTER -> converter(p, r, arg, aba);
            case COLETAR -> {
                double total = 0;
                for (Estrutura e : r.estruturas) if (a.npc() == 0 || e.id == a.npc()) total += r.coletar(e);
                if (total >= 1) p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.2f);
                abrir(p, aba, a.npc(), total >= 1 ? "Coletado: " + Balanco.numero(total) : "Nada para coletar (ou o Armazém está cheio).", total >= 1);
            }
            case MELHORAR -> {
                Estrutura e = r.porId(a.npc());
                if (e == null) return;
                String trava = r.travaMelhoria(e);
                if (trava == null && e.tipo == Tipo.CASTELO) trava = travaRank(p, e.nivel + 1);
                if (trava != null) { abrir(p, aba, e.id, trava, false); return; }
                r.coletar(e);
                r.pagar(Balanco.custo(e.tipo, e.nivel + 1, 0));
                e.obraInicio = agora; e.obraFim = agora + Balanco.tempoMs(e.tipo, e.nivel + 1);
                p.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5f, 1f);
                abrir(p, aba, e.id, e.tipo.nome + " em obra: pronto em " + Balanco.tempo(e.obraFim - agora) + ".", true);
            }
            case ALDEAO -> {
                Estrutura e = r.porId(a.npc());
                if (e == null || !e.tipo.produz() || e.nivel <= 0) return;
                if (arg == 1) {
                    if (e.aldeoes >= Balanco.vagas(e.tipo, e.nivel)) { abrir(p, aba, e.id, "Não há mais vagas nesta estrutura.", false); return; }
                    if (r.alocados() >= r.populacao()) { abrir(p, aba, e.id, "Todos os aldeões já estão trabalhando. Construa ou melhore uma Casa.", false); return; }
                    e.aldeoes++;
                } else if (e.aldeoes > 0) e.aldeoes--;
                abrir(p, aba, e.id, "", true);
            }
            case VISITAR -> {
                ReinoJogador alvo = noHex(Hex.reino(a.npc()));
                if (alvo == null) { abrir(p, aba, 0, "Não há reino nesse lugar.", false); return; }
                if (aqui) { tirarPlantas(p); Terra.levar(p, alvo); fechar(p); }
                else if (Terra.entrar(p, alvo)) fechar(p);
                if (alvo != r) aviso(p, "Você está no reino de " + alvo.nome + " (" + alvo.nick + ").", true);
            }
            case MOVER -> {
                Estrutura e = r.porId(a.npc());
                if (e == null) return;
                if (e.tipo == Tipo.CASTELO || e.tipo == Tipo.MURALHA) { abrir(p, aba, e.id, "Esta estrutura não muda de lugar.", false); return; }
                if (e.emObra()) { abrir(p, aba, e.id, "Espere a obra terminar para mudar de lugar.", false); return; }
                if (!aqui || !Terra.dentro(p)) { abrir(p, aba, e.id, "Entre no seu reino para mudar a estrutura de lugar.", false); return; }
                if (p.getPersistentData().contains(COMANDANTE_TAG)) {   // pela visão de cima não há planta: o lugar é onde ele olha
                    if (Invasao.ativa(r.dono)) { abrir(p, aba, e.id, "Agora não: há uma batalha no reino.", false); return; }
                    PENDENTE.put(p.getUUID(), new int[]{e.tipo.ordinal(), e.id});
                    fechar(p);
                    aviso(p, "Mudança de " + e.tipo.nome + ": olhe para o lugar novo (o contorno fica verde onde pode) e aperte a 1ª tecla de habilidade. A 2ª cancela.", true);
                    return;
                }
                tirarPlantas(p);
                ItemStack planta = new ItemStack(Items.PAPER);
                planta.getOrCreateTag().putString(PLANTA, e.tipo.name());
                planta.getOrCreateTag().putInt(MUDANCA, e.id);
                planta.setHoverName(Component.literal("Mudança: " + e.tipo.nome).withStyle(st -> st.withItalic(false).withColor(ChatFormatting.AQUA)));
                if (!p.getInventory().add(planta)) { abrir(p, aba, e.id, "Abra um espaço no inventário para a planta.", false); return; }
                fechar(p);
                aviso(p, "Mudança de " + e.tipo.nome + ": segure a planta e clique com o botão direito no lugar novo. Agachado + clique cancela. Mudar é de graça.", true);
            }
            case DEMOLIR -> {
                Estrutura e = r.porId(a.npc());
                if (e == null) return;
                String trava = e.tipo == Tipo.CASTELO ? "O Castelo não pode ser demolido."
                        : (e.tipo == Tipo.CASA || e.tipo == Tipo.ARMAZEM) && r.quantas(e.tipo) <= 1 ? "O reino precisa de pelo menos " + (e.tipo == Tipo.CASA ? "uma Casa." : "um Armazém.")
                        : e.tipo == Tipo.CABANA && e.nivel > 0 && r.construtoresLivres() <= 0 ? "Há uma obra usando este construtor. Espere terminar." : null;
                if (trava != null) { abrir(p, aba, e.id, trava, false); return; }
                long[] volta = e.tipo == Tipo.CABANA ? new long[4] : Balanco.custo(e.tipo, 1, 0);
                for (int i = 0; i < 4; i++) r.rec[i] += volta[i] / 2;
                r.estruturas.remove(e);
                ServerLevel n = Terra.mundo(p.server);
                if (n != null) { if (e.tipo == Tipo.MURALHA) Modelos.apagarMuralha(n, r.cx(), r.cz(), e.extra > 0 ? e.extra : r.raioMuralha()); else apagarArea(n, e); tirarLetreiro(n, r, e.id); }
                r.atualizar(agora);
                p.playNotifySound(SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 0.8f, 0.8f);
                abrir(p, aba, 0, e.tipo.nome + " demolida. Metade do custo de construção voltou.", true);
            }
            case TREINAR -> {
                if (a.npc() < 0 || a.npc() >= Balanco.Tropa.values().length) return;
                Balanco.Tropa t = Balanco.Tropa.values()[a.npc()];
                int qtd = Math.max(1, Math.min(10, arg));
                String trava = r.travaTreino(t, qtd);
                if (trava != null) { abrir(p, aba, 0, trava, false); return; }
                r.treinar(t, qtd, agora);
                p.playNotifySound(SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 0.7f, 1f);
                abrir(p, aba, 0, qtd + "× " + t.nome + " na fila de treino.", true);
            }
            case CANCELAR_FILA -> {
                int n = r.cancelarFila();
                abrir(p, aba, 0, n > 0 ? "Treino cancelado: o que foi pago voltou." : "A fila já está vazia.", n > 0);
            }
            case DISPENSAR -> {
                if (a.npc() < 0 || a.npc() >= Balanco.Tropa.values().length) return;
                Balanco.Tropa t = Balanco.Tropa.values()[a.npc()];
                if (r.tropas[t.ordinal()] <= 0) { abrir(p, aba, 0, "Você não tem " + t.nome + " para dispensar.", false); return; }
                r.tropas[t.ordinal()]--;
                abrir(p, aba, 0, "1 " + t.nome + " dispensado. Nada é devolvido.", true);
            }
            case PONTO -> {
                String res = conquistar(r, a.npc());
                abrir(p, aba, 0, res.substring(1), res.charAt(0) == '+');
            }
            case COMANDANTE -> {
                if (p.getPersistentData().contains(COMANDANTE_TAG)) sairComandante(p, true);
                else { String trava = entrarComandante(p, r); if (trava != null) { abrir(p, aba, 0, trava, false); return; } }
                fechar(p);
            }
            case ATACAR -> {
                ReinoJogador alvo = noHex(Hex.reino(a.npc()));
                if (alvo == null || alvo == r) { abrir(p, aba, 0, "Não há reino inimigo nesse lugar.", false); return; }
                String trava = marchar(p, r, alvo);
                if (trava != null) { abrir(p, aba, 0, trava, false); return; }
                fechar(p);
            }
            case CONSERTAR -> {
                Estrutura alvoC = r.porId(a.npc());
                if (alvoC != null && alvoC.danificada) {
                    if (alvoC.emObra()) { abrir(p, aba, alvoC.id, "Ela já está em conserto.", false); return; }
                    if (Invasao.ativa(r.dono)) { abrir(p, aba, alvoC.id, "Não dá para consertar no meio de uma batalha.", false); return; }
                    if (r.construtoresLivres() <= 0) { abrir(p, aba, alvoC.id, "Todos os construtores estão ocupados.", false); return; }
                    long[] c = r.custoConserto(alvoC);
                    if (!r.pode(c)) { abrir(p, aba, alvoC.id, "Faltam recursos para o conserto.", false); return; }
                    r.pagar(c);
                    alvoC.conserto = true;
                    alvoC.obraInicio = agora; alvoC.obraFim = agora + r.tempoConserto(alvoC);
                    abrir(p, aba, alvoC.id, alvoC.tipo.nome + " em conserto: pronto em " + Balanco.tempo(alvoC.obraFim - agora) + ".", true);
                    return;
                }
                if (r.portoesCaidos() == 0) { abrir(p, aba, 0, "Nenhum portão precisa de conserto.", false); return; }
                if (Invasao.ativa(r.dono)) { abrir(p, aba, 0, "Não dá para consertar no meio de uma invasão.", false); return; }
                long[] c = r.custoConserto();
                if (!r.pode(c)) { abrir(p, aba, 0, "Faltam recursos para o conserto.", false); return; }
                r.pagar(c);
                r.portoesQuebrados = 0;
                abrir(p, aba, 0, "Portões consertados.", true);
            }
            case INVASAO -> {
                ServerLevel n = Terra.mundo(p.server);
                if (n == null || !aqui || !Terra.dentro(p) || noHex(Hex.em(p.getX(), p.getZ())) != r) { abrir(p, aba, 0, "Entre no seu reino para chamar um treino de defesa.", false); return; }
                if (!r.invDia.equals(hoje().toString())) { r.invDia = hoje().toString(); r.invHoje = 0; }
                boolean premio = r.invHoje < Balanco.INVASOES_COM_PREMIO;
                String trava = Invasao.iniciar(n, r, 1, premio, false);
                if (trava != null) { abrir(p, aba, 0, trava, false); return; }
                r.invHoje++;
                fechar(p);
            }
            case DISTRIBUIR -> { distribuir(r); abrir(p, aba, 0, "Aldeões distribuídos.", true); }
            case COMPRAR -> {
                if (a.npc() < 0 || a.npc() >= Tipo.values().length) return;
                Tipo t = Tipo.values()[a.npc()];
                String trava = r.travaCompra(t);
                if (trava != null) { abrir(p, aba, 0, trava, false); return; }
                if (!aqui || !Terra.dentro(p)) { abrir(p, aba, 0, "Entre no seu reino para construir.", false); return; }
                if (t == Tipo.MURALHA) {   // não tem planta: cerca o reino inteiro
                    r.pagar(Balanco.custo(t, 1, 0));
                    Estrutura m = r.nova(t, r.cx(), r.cz(), agora);
                    abrir(p, aba, 0, "Muralha em construção em volta do reino: pronta em " + Balanco.tempo(m.obraFim - agora) + ".", true);
                    return;
                }
                if (p.getPersistentData().contains(COMANDANTE_TAG)) {
                    if (Invasao.ativa(r.dono)) { abrir(p, aba, 0, "Agora não: há uma batalha no reino.", false); return; }
                    PENDENTE.put(p.getUUID(), new int[]{t.ordinal(), 0});
                    fechar(p);
                    aviso(p, t.nome + " (" + t.lado + "×" + t.lado + "): olhe para o lugar (o contorno fica verde onde pode) e aperte a 1ª tecla de habilidade. A 2ª cancela.", true);
                    return;
                }
                tirarPlantas(p);
                ItemStack planta = new ItemStack(Items.PAPER);
                planta.getOrCreateTag().putString(PLANTA, t.name());
                planta.setHoverName(Component.literal("Planta: " + t.nome).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)));
                if (!p.getInventory().add(planta)) { abrir(p, aba, 0, "Abra um espaço no inventário para a planta.", false); return; }
                fechar(p);
                aviso(p, "Planta de " + t.nome + " (" + t.lado + "×" + t.lado + "): segure a planta e clique com o botão direito no chão do seu terreno. Agachado + clique cancela.", true);
            }
            case VENDER -> {
                int posto = r.nivelPosto();
                if (posto <= 0) { abrir(p, aba, 0, "Construa um Posto de Venda para vender minérios.", false); return; }
                double valor = 0;
                for (int i = 0; i < 4; i++) { double q = Math.floor(r.minerios[i]); valor += q * Balanco.PRECO_MINERIO[i]; r.minerios[i] -= q; }
                long ganho = (long) Math.floor(valor * Balanco.bonusPosto(posto));
                r.rec[Balanco.COIN] += ganho;
                if (ganho > 0) p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.7f, 1.4f);
                abrir(p, aba, 0, ganho > 0 ? "Minérios vendidos por " + ganho + " FRX-Coin." : "Não há minérios para vender.", ganho > 0);
            }
            case DECO -> {
                if (true) { abrir(p, 0, 0, "A loja de decoração saiu: traga os blocos do mundo principal.", false); return; }
                if (a.npc() < 0 || a.npc() >= DECOS.size()) return;
                if (!aqui || !Terra.dentro(p)) { abrir(p, aba, 0, "Entre no seu reino para comprar decoração.", false); return; }
                Deco x = DECOS.get(a.npc());
                if (r.rec[x.recurso] < x.preco) { abrir(p, aba, 0, "Falta " + Balanco.RECURSO[x.recurso].toLowerCase(Locale.ROOT) + ".", false); return; }
                r.rec[x.recurso] -= x.preco;
                if (x.item == Items.STONE_PICKAXE) darFerramentas(p);
                else {
                    ItemStack st = new ItemStack(x.item == Items.WHITE_WOOL ? Modelos.la(r.cor).asItem() : x.item, x.qtd);
                    if (!p.getInventory().add(st)) p.drop(st, false);
                }
                abrir(p, aba, 0, x.nome + " no inventário.", true);
            }
            default -> { }
        }
    }

    private static void fechar(ServerPlayer p) {
        CompoundTag d = new CompoundTag();
        d.putBoolean("fechar", true);
        Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new AbrirMenu("reino", d));
    }

    /** Coloca os aldeões livres nas estruturas com vaga, uma de cada vez, começando por comida. */
    private static void distribuir(ReinoJogador r) {
        Tipo[] ordem = {Tipo.FAZENDA, Tipo.SERRARIA, Tipo.PEDREIRA, Tipo.MINA};
        int livres = r.populacao() - r.alocados();
        boolean andou = true;
        while (livres > 0 && andou) {
            andou = false;
            for (Tipo t : ordem) for (Estrutura e : r.estruturas) {
                if (livres <= 0) break;
                if (e.tipo != t || e.nivel <= 0 || e.aldeoes >= Balanco.vagas(e.tipo, e.nivel)) continue;
                e.aldeoes++; livres--; andou = true;
                break;
            }
        }
    }

    /** Troca ouro do mundo principal por FRX-Coin (só de ida). O ouro sai da bolsa, então só funciona fora da Terra dos Reinos. */
    private static void converter(ServerPlayer p, ReinoJogador r, int ouros, int aba) {
        if (Terra.aqui(p.level()) || Terra.dentro(p)) { abrir(p, aba, 0, "A troca de ouro é feita no mundo principal (as suas moedas ficaram lá).", false); return; }
        int resta = conversaoRestante(r);
        if (ouros <= 0) return;
        if (resta <= 0) { abrir(p, aba, 0, "Você já trocou os " + Balanco.OURO_POR_DIA + " ouros de hoje.", false); return; }
        int n = Math.min(ouros, resta);
        if (!Moedas.cobrar(p, n * 100L)) { abrir(p, aba, 0, "Você não tem " + n + " ouro(s) na bolsa.", false); return; }
        if (!r.convDia.equals(hoje().toString())) { r.convDia = hoje().toString(); r.convHoje = 0; }
        r.convHoje += n;
        r.rec[Balanco.COIN] += (double) n * Balanco.COIN_POR_OURO;
        sujo = true;
        abrir(p, aba, 0, n + " ouro(s) viraram " + (n * Balanco.COIN_POR_OURO) + " FRX-Coin.", true);
    }

    // ------------------------------------------------------------------ planta (colocar estrutura)

    private static Tipo planta(ItemStack s) { return s.is(Items.PAPER) && s.hasTag() ? Tipo.de(s.getTag().getString(PLANTA)) : null; }

    private static void tirarPlantas(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (planta(p.getInventory().getItem(i)) != null) p.getInventory().setItem(i, ItemStack.EMPTY);
    }

    private static void colocar(ServerPlayer p, ItemStack item, Tipo t, BlockPos onde) {
        ReinoJogador r = de(p);
        if (r == null || !Terra.dentro(p)) return;
        if (p.isShiftKeyDown()) { item.shrink(1); aviso(p, "Planta descartada.", true); return; }
        if (colocarEm(p, r, t, item.hasTag() ? item.getTag().getInt(MUDANCA) : 0, onde) != 0) item.shrink(1);
    }

    /**
     * Põe a estrutura no lugar: uma nova (paga e entra em obra) ou a mudança de uma que já existe (de graça).
     * Serve para a planta na mão e para o modo Comandante. Devolve 1 se colocou, 0 se o lugar não serve (o aviso já foi dado)
     * e -1 se o pedido não vale mais.
     */
    private static int colocarEm(ServerPlayer p, ReinoJogador r, Tipo t, int mudanca, BlockPos onde) {
        long agora = System.currentTimeMillis();
        r.atualizar(agora);
        if (mudanca > 0) {   // mudar uma estrutura de lugar: de graça, sem obra
            Estrutura e = r.porId(mudanca);
            if (e == null || e.tipo != t || e.emObra()) return -1;
            String trava = r.travaLugar(t, onde.getX(), onde.getZ(), e.id);
            if (trava != null) { p.displayClientMessage(Component.literal(trava).withStyle(ChatFormatting.RED), true); return 0; }
            ServerLevel n = Terra.mundo(p.server);
            if (n != null) { apagarArea(n, e); tirarLetreiro(n, r, e.id); }
            e.x = onde.getX(); e.z = onde.getZ(); e.visual = -1;
            sujo = true;
            aviso(p, e.tipo.nome + " mudou de lugar.", true);
            return 1;
        }
        String trava = r.travaCompra(t);
        if (trava == null) trava = r.travaLugar(t, onde.getX(), onde.getZ());
        if (trava != null) { p.displayClientMessage(Component.literal(trava).withStyle(ChatFormatting.RED), true); return 0; }
        r.pagar(Balanco.custo(t, 1, r.quantas(t)));
        Estrutura e = r.nova(t, onde.getX(), onde.getZ(), agora);
        sujo = true;
        ServerLevel n = Terra.mundo(p.server);
        if (n != null) { Modelos.desenhar(n, e.x, e.z, e.tipo, 0, r.cor); e.visual = 0; n.playSound(null, onde, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1f, 0.8f); }
        aviso(p, t.nome + " em construção: fica pronta em " + Balanco.tempo(e.obraFim - agora) + ".", true);
        return 1;
    }

    // ------------------------------------------------------------------ proteção da dimensão

    /** Bloco de decoração do reino: acima do chão, dentro do terreno, fora das estruturas e da faixa da muralha. */
    static boolean decoracao(ReinoJogador r, BlockPos pos) {
        if (r == null || pos.getY() <= Terra.CHAO || pos.getY() > Terra.CHAO + 80 || !r.noLote(pos.getX(), pos.getZ()) || r.em(pos.getX(), pos.getZ()) != null) return false;
        if (r.muralha() != null) {
            int dx = Math.abs(pos.getX() - r.cx()), dz = Math.abs(pos.getZ() - r.cz()), m = r.raioMuralha();
            if (Math.abs(Math.max(dx, dz) - m) <= 1) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ guerra entre reinos

    /** Ordem do admin para a janela de guerra, até o servidor reiniciar: null segue o painel. */
    private static String guerraForcada;

    static boolean guerraAberta() {
        String modo = guerraForcada != null ? guerraForcada : Ajustes.guerra;
        if ("aberta".equals(modo)) return true;
        if ("fechada".equals(modo)) return false;
        return !diaDeSemana();
    }

    /** Por que este jogador não pode atacar o reino alvo agora (null se pode). */
    private static String travaAtaque(ServerPlayer p, ReinoJogador r, ReinoJogador alvo) {
        long agora = System.currentTimeMillis();
        if (!guerraAberta()) return "A guerra só abre no sábado e no domingo.";
        if (r.nivelCastelo() < Ajustes.guerraCastelo) return "Seu Castelo precisa do nível " + Ajustes.guerraCastelo + " para guerrear.";
        if (alvo.nivelCastelo() < Ajustes.guerraCastelo) return "Esse reino ainda é pequeno demais para ser atacado.";
        if (alvo.escudoAte > agora) return "Protegido por escudo por mais " + Balanco.tempo(alvo.escudoAte - agora) + ".";
        if (r.espacoTropas() <= 0) return "Você não tem tropas.";
        if (Invasao.ativa(alvo.dono)) return "Esse reino já está em batalha.";
        if (Invasao.ativa(r.dono) || Invasao.atacando(r.dono)) return "Seu reino já está em batalha.";
        if (!Terra.aqui(p.level()) || !Terra.dentro(p) || noHex(Hex.em(p.getX(), p.getZ())) != r) return "Entre no seu reino para marchar.";
        return null;
    }

    /** Declara o ataque: o dono e o exército vão para o cerco do reino alvo. Quem ataca perde o próprio escudo. */
    private static String marchar(ServerPlayer p, ReinoJogador r, ReinoJogador alvo) {
        String trava = travaAtaque(p, r, alvo);
        if (trava != null) return trava;
        ServerLevel n = Terra.mundo(p.server);
        if (n == null) return "A Terra dos Reinos não está carregada.";
        tirarPlantas(p);
        trava = Invasao.atacar(n, r, alvo, p);
        if (trava != null) return trava;
        r.escudoAte = 0;
        sujo = true;
        return null;
    }

    /** Dados da Guerra dos Reinos para o painel e para o ranking do site (sem UUID nem posição). */
    public static com.google.gson.JsonObject paraPainel() {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("aberto", aberto);
        o.addProperty("guerraAberta", guerraAberta());
        o.addProperty("guerraTeste", Ajustes.guerraTeste);
        o.addProperty("adormecidos", DORMINDO.size());
        com.google.gson.JsonArray l = new com.google.gson.JsonArray();
        long agora = System.currentTimeMillis();
        for (ReinoJogador r : REINOS.values()) {
            com.google.gson.JsonObject j = new com.google.gson.JsonObject();
            j.addProperty("nome", r.nome); j.addProperty("dono", r.nick); j.addProperty("cor", r.cor); j.addProperty("castelo", r.nivelCastelo());
            j.addProperty("prestigio", r.prestigio); j.addProperty("defesas", r.defesas); j.addProperty("quedas", r.quedas);
            j.addProperty("vitorias", r.vitorias); j.addProperty("derrotas", r.derrotas); j.addProperty("resistiu", r.resistiu);
            j.addProperty("escudo", r.escudoAte > agora);
            j.addProperty("diasSemEntrar", (int) ((agora - r.ultimoAcesso) / 86_400_000L));
            l.add(j);
        }
        o.add("reinos", l);
        return o;
    }

    /** Lê do painel (Admin → Guerra dos Reinos) os números que mudam sem mexer no código. */
    private static void lerAjustes() {
        try {
            com.google.gson.JsonObject o = br.com.frxcode.frxworld.progressao.ConfigJogo.secaoCrua("guerraReinos");
            if (o == null) return;
            Ajustes.custo = num(o, "custo", 1, 0.1, 10); Ajustes.tempoObra = num(o, "tempoObra", 1, 0.01, 10); Ajustes.producao = num(o, "producao", 1, 0.1, 20);
            Ajustes.capacidade = num(o, "capacidade", 1, 0.1, 20); Ajustes.tempoTreino = num(o, "tempoTreino", 1, 0.01, 10);
            Ajustes.vidaPortao = num(o, "vidaPortao", 1, 0.1, 20); Ajustes.vidaCoracao = num(o, "vidaCoracao", 1, 0.1, 20);
            Ajustes.inimigos = num(o, "inimigos", 1, 0.2, 5); Ajustes.premioInvasao = num(o, "premioInvasao", 1, 0, 20);
            Ajustes.perdaInvasao = num(o, "perdaInvasaoPct", 10, 0, 50) / 100.0;
            Ajustes.autoMinutos = (int) num(o, "autoMinutos", 5, 1, 240); Ajustes.autoCastelo = (int) num(o, "autoCastelo", 3, 1, 15);
            Ajustes.guerraCastelo = (int) num(o, "guerraCastelo", 3, 1, 15); Ajustes.guerraMinutos = (int) num(o, "guerraMinutos", 12, 3, 60);
            Ajustes.escudoHoras = (int) num(o, "escudoHoras", 12, 0, 168); Ajustes.saque = num(o, "saquePct", 15, 0, 50) / 100.0;
            Ajustes.escudoPerda = num(o, "escudoPerda", 5000, 0, 1e9); Ajustes.adormeceDias = (int) num(o, "adormeceDias", 60, 1, 3650);
            Ajustes.escudoNovoHoras = (int) num(o, "escudoNovoHoras", 72, 0, 720);
            Ajustes.heroiVida = num(o, "heroiVida", 1, 0.25, 10); Ajustes.heroiAtaque = num(o, "heroiAtaque", 1, 0.25, 10);
            Ajustes.soldoDia = num(o, "soldoDia", 30, 0, 1000); Ajustes.pontosMax = (int) num(o, "pontosMax", 3, 0, 17); Ajustes.pontoRenda = num(o, "pontoRenda", 1, 0, 50);
            if (o.has("guerra")) { String g = o.get("guerra").getAsString(); if (g.equals("auto") || g.equals("aberta") || g.equals("fechada")) Ajustes.guerra = g; }
            if (o.has("guerraTeste")) Ajustes.guerraTeste = o.get("guerraTeste").getAsBoolean();
            if (o.has("rankNoCastelo")) Ajustes.rankNoCastelo = o.get("rankNoCastelo").getAsBoolean();
        } catch (Exception ex) { FrxWorld.LOG.debug("Guerra dos Reinos: ajustes do painel não lidos: {}", ex.toString()); }
    }

    private static double num(com.google.gson.JsonObject o, String k, double padrao, double min, double max) {
        try { return o.has(k) ? Math.max(min, Math.min(max, o.get(k).getAsDouble())) : padrao; } catch (Exception e) { return padrao; }
    }

    // ------------------------------------------------------------------ pontos de recurso

    /** Um ponto de recurso conquistado: quem segura e a guarnição que ficou lá. */
    static final class Ponto { UUID dono; final int[] tropas = new int[Balanco.Tropa.values().length]; }
    private static final Map<Integer, Ponto> PONTOS = new HashMap<>();

    /** O que o ponto rende: o do centro dá FRX-Coin; os outros, madeira, pedra ou comida. */
    private static int recursoPonto(Hex.Casa c) { return c.anel() == 0 ? Balanco.COIN : Math.floorMod(c.indice(), 3); }
    private static double rendaPonto(Hex.Casa c) { return (c.anel() == 0 ? 30 : 40 + 30 * (3 - c.anel())) * Ajustes.pontoRenda; }
    /** Guarda de um ponto sem dono: mais forte quanto mais perto do centro. */
    private static double forcaNeutra(Hex.Casa c) { return 16 - 3 * c.anel(); }
    private static double forca(ReinoJogador r, int[] tropas) {
        double f = 0;
        for (int i = 0; i < tropas.length; i++) f += tropas[i] * Balanco.TROPA_PESO[i];
        return f * (1 + 0.15 * (Math.max(1, r.nivelQuartel()) - 1)) * r.moral();
    }
    private static int pontosDe(UUID dono) { int n = 0; for (Ponto p : PONTOS.values()) if (p.dono.equals(dono)) n++; return n; }
    private static void soltarPontos(UUID dono) { PONTOS.values().removeIf(p -> p.dono.equals(dono)); }

    private static String travaPonto(ReinoJogador r, int i) {
        if (i < 0 || i >= Hex.RECURSOS.size()) return "Ponto inválido.";
        Ponto pt = PONTOS.get(i);
        if (pt != null && pt.dono.equals(r.dono)) return "Este ponto já é seu.";
        if (!guerraAberta()) return "Os pontos só são disputados no sábado e no domingo.";
        if (r.nivelCastelo() < Ajustes.guerraCastelo) return "Seu Castelo precisa do nível " + Ajustes.guerraCastelo + ".";
        if (pontosDe(r.dono) >= Ajustes.pontosMax) return "Você já segura " + Ajustes.pontosMax + " pontos, o máximo.";
        if (r.espacoTropas() <= 0) return "Você não tem tropas.";
        if (Invasao.ativa(r.dono) || Invasao.atacando(r.dono)) return "Seu reino está em batalha.";
        return null;
    }

    /**
     * Disputa de um ponto de recurso, resolvida na hora: todas as tropas do reino marcham contra a guarda do ponto.
     * Devolve o texto do resultado, com '+' (deu certo) ou '-' na frente.
     */
    private static String conquistar(ReinoJogador r, int i) {
        String trava = travaPonto(r, i);
        if (trava != null) return "-" + trava;
        Hex.Casa c = Hex.RECURSOS.get(i);
        Ponto pt = PONTOS.get(i);
        ReinoJogador antigo = pt == null ? null : REINOS.get(pt.dono);
        java.util.Random sorte = new java.util.Random();
        double atk = forca(r, r.tropas) * (0.85 + 0.3 * sorte.nextDouble());
        double def = (antigo == null ? forcaNeutra(c) : forca(antigo, pt.tropas) * 1.25) * (0.85 + 0.3 * sorte.nextDouble());
        sujo = true;
        if (atk <= def) {   // derrota: 70% das tropas ficam pelo caminho
            int perdidos = 0;
            for (int t = 0; t < r.tropas.length; t++) { int cai = (int) Math.ceil(r.tropas[t] * 0.7); r.tropas[t] -= cai; perdidos += cai; }
            if (antigo != null) {   // a guarnição também sangra
                double parte = Math.min(0.6, 0.5 * atk / Math.max(1, def));
                for (int t = 0; t < pt.tropas.length; t++) pt.tropas[t] -= (int) Math.floor(pt.tropas[t] * parte);
                ServerPlayer dp = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer() == null ? null : net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(antigo.dono);
                if (dp != null) dp.displayClientMessage(Component.literal("⚑ Sua guarnição segurou o " + nomePonto(c) + " contra " + r.nome + ".").withStyle(ChatFormatting.GREEN), false);
            }
            return "-Derrota no " + nomePonto(c) + ": a guarda era mais forte. Você perdeu " + perdidos + " soldados.";
        }
        double parte = Math.min(0.9, 0.6 * def / Math.max(1, atk));
        int perdidos = 0;
        Ponto novo = new Ponto();
        novo.dono = r.dono;
        for (int t = 0; t < r.tropas.length; t++) {
            int cai = (int) Math.floor(r.tropas[t] * parte);
            r.tropas[t] -= cai; perdidos += cai;
            int fica = (r.tropas[t] + 1) / 2;   // metade dos que sobraram fica de guarnição
            r.tropas[t] -= fica; novo.tropas[t] = fica;
        }
        PONTOS.put(i, novo);
        r.prestigio++;
        if (antigo != null) {
            ServerPlayer dp = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer() == null ? null : net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(antigo.dono);
            if (dp != null) dp.displayClientMessage(Component.literal("⚑ O reino de " + r.nome + " tomou o seu " + nomePonto(c) + ". A guarnição foi perdida.").withStyle(ChatFormatting.RED), false);
        }
        FrxWorld.LOG.info("Guerra dos Reinos: {} tomou o ponto de recurso {}{}.", r.nome, i, antigo == null ? "" : " de " + antigo.nome);
        return "+Vitória! O " + nomePonto(c) + " é seu: rende " + Balanco.numero(rendaPonto(c)) + " por hora. Perdas: " + perdidos + " soldados. Metade da tropa ficou de guarnição. Prestígio +1.";
    }

    private static String nomePonto(Hex.Casa c) { return "ponto de " + Balanco.RECURSO[recursoPonto(c)].toLowerCase(java.util.Locale.ROOT); }

    /** A cada minuto: cada ponto entrega a renda ao reino que o segura (madeira, pedra e comida só até o limite do Armazém). */
    private static void renderPontos() {
        for (Map.Entry<Integer, Ponto> x : new ArrayList<>(PONTOS.entrySet())) {
            ReinoJogador r = REINOS.get(x.getValue().dono);
            if (r == null) { PONTOS.remove(x.getKey()); sujo = true; continue; }
            Hex.Casa c = Hex.RECURSOS.get(x.getKey());
            int rec = recursoPonto(c);
            double ganho = rendaPonto(c) / 60.0;
            r.rec[rec] = rec == Balanco.COIN ? r.rec[rec] + ganho : Math.max(r.rec[rec], Math.min(r.capacidade(), r.rec[rec] + ganho));
            sujo = true;
        }
    }

    // ------------------------------------------------------------------ modo Comandante

    /** O que o Comandante está para colocar pela visão de cima: {tipo da estrutura, id da estrutura que muda de lugar (0 = nova)}. */
    private static final Map<UUID, int[]> PENDENTE = new HashMap<>();

    /** Marca de quem está no modo Comandante (guarda o modo de jogo de antes). */
    static final String COMANDANTE_TAG = "frx_reino_comandante";

    /** Visão de cima do próprio reino: o dono voa livre sobre o terreno, sem tocar em nada. Devolve o motivo de não poder. */
    private static String entrarComandante(ServerPlayer p, ReinoJogador r) {
        if (!Terra.aqui(p.level()) || !Terra.dentro(p) || noHex(Hex.em(p.getX(), p.getZ())) != r) return "Entre no seu reino para usar o modo Comandante.";
        if (Invasao.atacando(r.dono)) return "Seu exército está em batalha fora do reino.";
        if (p.getPersistentData().contains(CAIDO)) return "Agora não.";
        tirarPlantas(p);
        p.getPersistentData().putInt(COMANDANTE_TAG, p.gameMode.getGameModeForPlayer().getId());
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        p.stopRiding();
        p.teleportTo((ServerLevel) p.level(), r.cx() + 0.5, Terra.CHAO + 36, r.cz() + 40.5, 180, 42);
        p.displayClientMessage(Component.literal("Modo Comandante: voe com as teclas de andar, Espaço sobe e Shift desce. A roda do mouse muda a velocidade. A 4ª tecla de habilidade abre o menu do reino: daqui você constrói e muda estruturas de lugar. Numa batalha, as teclas da barra de habilidades dão ordens: 1ª reunir as tropas onde você olha, 2ª defender o Castelo, 3ª atacar à vontade. Para voltar ao chão: /reino comandante.").withStyle(ChatFormatting.GOLD), false);
        return null;
    }

    private static void sairComandante(ServerPlayer p, boolean levarAoCastelo) {
        PENDENTE.remove(p.getUUID());
        if (!p.getPersistentData().contains(COMANDANTE_TAG)) return;
        net.minecraft.world.level.GameType modo = net.minecraft.world.level.GameType.byId(p.getPersistentData().getInt(COMANDANTE_TAG));
        p.getPersistentData().remove(COMANDANTE_TAG);
        p.setGameMode(modo == net.minecraft.world.level.GameType.SPECTATOR ? net.minecraft.world.level.GameType.SURVIVAL : modo);
        ReinoJogador r = de(p);
        if (levarAoCastelo && r != null && Terra.aqui(p.level())) Terra.levar(p, r);
    }

    /** Uma vez por segundo: o Comandante não sai do próprio terreno, e volta ao chão se houver batalha ou se ele deixar a Terra dos Reinos. */
    private static void vigiarComandantes(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!p.getPersistentData().contains(COMANDANTE_TAG)) continue;
            ReinoJogador r = REINOS.get(p.getUUID());
            if (!Terra.aqui(p.level()) || r == null) { sairComandante(p, false); continue; }
            double meio = r.lote() / 2.0 + 8;
            double x = Math.max(r.cx() - meio, Math.min(r.cx() + meio, p.getX())), z = Math.max(r.cz() - meio, Math.min(r.cz() + meio, p.getZ()));
            double y = Math.max(Terra.CHAO + 2, Math.min(Terra.CHAO + 110, p.getY()));
            if (x != p.getX() || y != p.getY() || z != p.getZ()) p.teleportTo((ServerLevel) p.level(), x, y, z, p.getYRot(), p.getXRot());
            int[] pend = PENDENTE.get(p.getUUID());
            if (pend != null) contorno((ServerLevel) p.level(), p, Tipo.values()[pend[0]], pend[1], 200, "1ª tecla de habilidade para ");
        }
    }

    // ------------------------------------------------------------------ reino adormecido

    /** Reinos adormecidos: dono → {dono, reino (dados inteiros), cx, cz}. Não ocupam hexágono; acordam quando o dono volta. */
    private static final Map<UUID, CompoundTag> DORMINDO = new HashMap<>();
    private static final int ALTURA_DECO = 48;

    private static Path arquivoDeco(MinecraftServer s, UUID dono) { return Terra.pasta(s).resolve("adormecidos").resolve(dono + ".dat"); }

    /** Guarda o reino inteiro (com a decoração), limpa o terreno e libera o hexágono. */
    private static void adormecer(MinecraftServer s, ReinoJogador r) {
        ServerLevel n = Terra.mundo(s);
        if (n == null) return;
        try {
            for (ServerPlayer p : new ArrayList<>(n.players())) if (noHex(Hex.em(p.getX(), p.getZ())) == r) { ReinoJogador meu = de(p); if (Terra.dentro(p) && meu != null && meu != r) Terra.levar(p, meu); else if (Terra.dentro(p)) Terra.sair(p); }
            // decoração: tudo que o dono pôs à mão vai para um arquivo e sai do mundo
            ListTag deco = new ListTag();
            int meio = r.lote() / 2 + 1;
            BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
            BlockState ar = Blocks.AIR.defaultBlockState();
            for (int x = r.cx() - meio; x <= r.cx() + meio; x++) for (int z = r.cz() - meio; z <= r.cz() + meio; z++) for (int y = Terra.CHAO + 1; y <= Terra.CHAO + ALTURA_DECO; y++) {
                b.set(x, y, z);
                BlockState st = n.getBlockState(b);
                if (st.isAir() || !decoracao(r, b)) continue;
                CompoundTag c = new CompoundTag();
                c.putInt("x", x - r.cx()); c.putInt("y", y); c.putInt("z", z - r.cz());
                c.put("s", net.minecraft.nbt.NbtUtils.writeBlockState(st));
                net.minecraft.world.level.block.entity.BlockEntity be = n.getBlockEntity(b);
                if (be != null) { c.put("be", be.saveWithFullMetadata()); n.removeBlockEntity(b); }
                deco.add(c);
                n.setBlock(b, ar, 2 | 16);
            }
            Path a = arquivoDeco(s, r.dono);
            Files.createDirectories(a.getParent());
            CompoundTag td = new CompoundTag();
            td.put("blocos", deco);
            NbtIo.writeCompressed(td, a.toFile());
            limparLetreiros(n, r);
            tirarMoradores(n, r.dono);
            for (Estrutura e : r.estruturas) { if (e.tipo == Tipo.MURALHA) Modelos.apagarMuralha(n, r.cx(), r.cz(), e.extra > 0 ? e.extra : r.raioMuralha()); else apagarArea(n, e); }
            borda(n, r, r.loteMarcado, false);
            CompoundTag d = new CompoundTag();
            d.putUUID("dono", r.dono); d.putInt("cx", r.cx()); d.putInt("cz", r.cz()); d.put("reino", r.salvar());
            d.putString("nome", r.nome); d.putString("nick", r.nick);
            LETREIROS.remove(r.dono); TEXTOS.remove(r.dono);
                    soltarPontos(r.dono);
            REINOS.remove(r.dono);
            DORMINDO.put(r.dono, d);
            gravar(s);
            FrxWorld.LOG.info("Guerra dos Reinos: o reino {} ({}) adormeceu; {} blocos de decoração guardados.", r.nome, r.nick, deco.size());
        } catch (Exception ex) { FrxWorld.LOG.error("Guerra dos Reinos: não consegui adormecer o reino {}", r.nome, ex); }
    }

    /** O dono voltou: o reino adormecido ganha um hexágono livre e é montado de novo, com a decoração. */
    private static void acordar(ServerPlayer p) {
        carregar(p.server);
        CompoundTag d = DORMINDO.get(p.getUUID());
        if (d == null || REINOS.containsKey(p.getUUID())) return;
        int livre = -1;
        for (Hex.Casa c : Hex.REINOS) if (noHex(c) == null) { livre = c.indice(); break; }
        if (livre < 0) { aviso(p, "Seu reino está adormecido e a Terra dos Reinos está cheia agora. Tente mais tarde.", false); return; }
        ServerLevel n = Terra.mundo(p.server);
        if (n == null) return;
        try {
            ReinoJogador r = ReinoJogador.ler(d.getCompound("reino"));
            r.casa = livre;
            int dx = r.cx() - d.getInt("cx"), dz = r.cz() - d.getInt("cz");
            long agora = System.currentTimeMillis();
            for (Estrutura e : r.estruturas) { e.x += dx; e.z += dz; e.visual = -1; e.extra = 0; }
            r.loteMarcado = 0;
            r.ultimoAcesso = agora;
            r.calculado = agora;   // o tempo dormindo não rende produção
            r.escudoAte = agora + Ajustes.escudoHoras * 3_600_000L;
            REINOS.put(r.dono, r);
            DORMINDO.remove(r.dono);
            Path a = arquivoDeco(p.server, r.dono);
            int voltou = 0;
            if (Files.exists(a)) {
                var blocos = n.holderLookup(net.minecraft.core.registries.Registries.BLOCK);
                for (Tag t : NbtIo.readCompressed(a.toFile()).getList("blocos", Tag.TAG_COMPOUND)) {
                    CompoundTag c = (CompoundTag) t;
                    BlockPos b = new BlockPos(r.cx() + c.getInt("x"), c.getInt("y"), r.cz() + c.getInt("z"));
                    n.setBlock(b, net.minecraft.nbt.NbtUtils.readBlockState(blocos, c.getCompound("s")), 2 | 16);
                    if (c.contains("be")) { net.minecraft.world.level.block.entity.BlockEntity be = n.getBlockEntity(b); if (be != null) { CompoundTag tb = c.getCompound("be"); tb.putInt("x", b.getX()); tb.putInt("y", b.getY()); tb.putInt("z", b.getZ()); be.load(tb); be.setChanged(); } }
                    voltou++;
                }
                Files.move(a, a.resolveSibling(r.dono + ".usado"), StandardCopyOption.REPLACE_EXISTING);
            }
            gravar(p.server);
            aviso(p, "Seu reino acordou! Ele ganhou um lugar novo no mapa, com tudo o que você tinha, e um escudo de " + Ajustes.escudoHoras + " horas.", true);
            FrxWorld.LOG.info("Guerra dos Reinos: o reino {} ({}) acordou no hexágono {}; {} blocos de decoração de volta.", r.nome, r.nick, livre, voltou);
        } catch (Exception ex) { FrxWorld.LOG.error("Guerra dos Reinos: não consegui acordar o reino de {}", p.getGameProfile().getName(), ex); }
    }

    static String diaDeHoje() { return hoje().toString(); }
    static boolean diaDeSemana() { java.time.DayOfWeek d = hoje().getDayOfWeek(); return d != java.time.DayOfWeek.SATURDAY && d != java.time.DayOfWeek.SUNDAY; }
    /** Segundos seguidos que o dono está dentro do próprio reino: é o que chama a invasão automática do dia. */
    private static final Map<UUID, Integer> EM_CASA = new HashMap<>();

    private static boolean podeMexer(Player p, BlockPos pos) {
        if (Terra.admin(p)) return true;
        if (!(p instanceof ServerPlayer sp) || !Terra.dentro(p)) return false;
        ReinoJogador r = de(sp);
        if (r == null || pos.getY() <= Terra.CHAO || pos.getY() > Terra.CHAO + 80 || !r.noLote(pos.getX(), pos.getZ()) || r.em(pos.getX(), pos.getZ()) != null) return false;
        if (r.muralha() != null) {   // a faixa da muralha não é lugar de decoração
            int dx = Math.abs(pos.getX() - r.cx()), dz = Math.abs(pos.getZ() - r.cz()), m = r.raioMuralha();
            if (Math.abs(Math.max(dx, dz) - m) <= 1) return false;
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoQuebrar(BlockEvent.BreakEvent ev) {
        if (!(ev.getLevel() instanceof ServerLevel n) || !Terra.aqui(n)) return;
        // durante uma invasão o dono quebra o que quiser no próprio reino (menos o chão). O que for de estrutura ou da
        // muralha some sem deixar item, e tudo é desenhado de novo quando a invasão acaba.
        if (ev.getPlayer() instanceof ServerPlayer sp && Terra.dentro(sp)) {
            ReinoJogador meu = de(sp);
            BlockPos q = ev.getPos();
            if (meu != null && Invasao.lutando(meu.dono) && q.getY() > Terra.CHAO && meu.noLote(q.getX(), q.getZ())) {
                if (!podeMexer(sp, q)) { ev.setCanceled(true); n.destroyBlock(q, false); }
                return;
            }
        }
        if (!podeMexer(ev.getPlayer(), ev.getPos())) {
            ev.setCanceled(true);
            ev.getPlayer().displayClientMessage(Component.literal(ev.getPos().getY() <= Terra.CHAO ? "Não dá para cavar o terreno do reino." : "Aqui você não pode mexer.").withStyle(ChatFormatting.RED), true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoColocar(BlockEvent.EntityPlaceEvent ev) {
        if (!(ev.getLevel() instanceof ServerLevel n) || !Terra.aqui(n)) return;
        if (!(ev.getEntity() instanceof Player p) || !podeMexer(p, ev.getPos())) ev.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoPisarPlantacao(BlockEvent.FarmlandTrampleEvent ev) { if (ev.getLevel() instanceof ServerLevel n && Terra.aqui(n)) ev.setCanceled(true); }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoExplodir(net.minecraftforge.event.level.ExplosionEvent.Detonate ev) {
        if (Terra.aqui(ev.getLevel())) { ev.getAffectedBlocks().clear(); ev.getAffectedEntities().clear(); }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void semDano(LivingAttackEvent ev) {
        if (!(ev.getEntity() instanceof Player p) || p.level().isClientSide || !Terra.aqui(p.level())) return;
        ReinoJogador r = noHex(Hex.em(p.getX(), p.getZ()));
        if (r == null || !Invasao.lutando(r.dono)) ev.setCanceled(true);   // só há dano durante uma invasão
    }

    /** Na Terra dos Reinos ninguém morre: quem cai numa invasão volta ao Castelo, sem perder nada. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoMorrer(net.minecraftforge.event.entity.living.LivingDeathEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !Terra.aqui(p.level())) return;
        ev.setCanceled(true);
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        p.clearFire();
        ReinoJogador r = noHex(Hex.em(p.getX(), p.getZ()));
        if (r == null) r = de(p);
        if (r != null && Invasao.lutando(r.dono)) {
            Invasao.liderCaiu(r.dono, p.getUUID());
            // caiu no meio da batalha: não volta mais. Fica só assistindo, do alto, até a invasão acabar.
            if (!p.getPersistentData().contains(CAIDO)) p.getPersistentData().putInt(CAIDO, p.gameMode.getGameModeForPlayer().getId());
            p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            // quem caiu sai da luta de verdade: as sombras voltam e as criaturas das habilidades somem
            br.com.frxcode.frxworld.habilidades.Sombras.recolherTodas(p);
            for (UUID id : new ArrayList<>(br.com.frxcode.frxworld.habilidades.Habilidades.invocadosDe(p.getUUID()))) {
                net.minecraft.world.entity.Entity c = ((ServerLevel) p.level()).getEntity(id);
                if (c != null && !c.getTags().contains(br.com.frxcode.frxworld.habilidades.Sombras.TAG)) c.discard();
            }
            p.teleportTo(r.cx() + 0.5, Terra.CHAO + 14, r.cz() + 0.5);
            p.displayClientMessage(Component.literal("Você caiu em batalha. Agora só acompanha: o exército e as torres seguem lutando até o fim. Suas sombras e invocações saíram da luta.").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (r != null) p.teleportTo(r.cx() + 0.5, Terra.CHAO + 1, r.cz() + 2.5);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 200, 1));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100, 4));
        p.displayClientMessage(Component.literal("Você caiu e foi levado ao Castelo. Recupere o fôlego!").withStyle(ChatFormatting.RED), false);
    }

    static final String CAIDO = "frx_reino_caido";
    /** Atacante voando sobre o reino inimigo para posicionar as tropas; o valor é o modo de jogo a devolver. */
    static final String CERCO = "frx_reino_cerco";

    static void entrarCerco(ServerPlayer p) {
        if (!p.getPersistentData().contains(CERCO)) p.getPersistentData().putInt(CERCO, p.gameMode.getGameModeForPlayer().getId());
        p.stopRiding();
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
    }

    static void sairCerco(ServerPlayer p) {
        if (!p.getPersistentData().contains(CERCO)) return;
        net.minecraft.world.level.GameType modo = net.minecraft.world.level.GameType.byId(p.getPersistentData().getInt(CERCO));
        p.getPersistentData().remove(CERCO);
        p.setGameMode(modo == net.minecraft.world.level.GameType.SPECTATOR ? net.minecraft.world.level.GameType.SURVIVAL : modo);
    }

    /**
     * Uma vez por segundo: quem voa sobre um cerco fica na área do reino atacado, vê a ajuda e um círculo no chão onde olha
     * (verde: dá para soltar tropas ali). Se a batalha acabou ou ele saiu dali, volta ao modo normal e ao próprio reino.
     */
    private static void vigiarCerco(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!p.getPersistentData().contains(CERCO)) continue;
            ReinoJogador def = Terra.aqui(p.level()) ? noHex(Hex.em(p.getX(), p.getZ())) : null;
            if (def == null || !Invasao.cercando(p.getUUID(), def)) {
                sairCerco(p);
                ReinoJogador meu = de(p);
                if (Terra.aqui(p.level()) && meu != null) Terra.levar(p, meu);
                continue;
            }
            ServerLevel n = (ServerLevel) p.level();
            double meio = def.lote() / 2.0 + 60;
            double x = Math.max(def.cx() - meio, Math.min(def.cx() + meio, p.getX())), z = Math.max(def.cz() - meio, Math.min(def.cz() + meio, p.getZ()));
            double y = Math.max(Terra.CHAO + 4, Math.min(Terra.CHAO + 90, p.getY()));
            double longe = Math.hypot(x - def.cx(), z - def.cz());
            if (longe > 190) { x = def.cx() + (x - def.cx()) * 190 / longe; z = def.cz() + (z - def.cz()) * 190 / longe; }   // não sai do hexágono do reino atacado
            if (x != p.getX() || y != p.getY() || z != p.getZ()) p.teleportTo(n, x, y, z, p.getYRot(), p.getXRot());
            p.displayClientMessage(Component.literal(Invasao.dicaDoCerco(def)).withStyle(ChatFormatting.YELLOW), true);
            BlockPos c = mira(p, 220);
            if (c == null) continue;
            boolean serve = Invasao.pontoDeCerco(def, c.getX() + 0.5, c.getZ() + 0.5);
            DustParticleOptions cor = new DustParticleOptions(serve ? new Vector3f(0.2f, 1f, 0.3f) : new Vector3f(1f, 0.2f, 0.2f), 3f);
            for (int a = 0; a < 16; a++) {
                double ang = a * Math.PI / 8;
                n.sendParticles(p, cor, true, c.getX() + 0.5 + Math.cos(ang) * 4, c.getY() + 1.3, c.getZ() + 0.5 + Math.sin(ang) * 4, 1, 0, 0, 0, 0);
            }
            n.sendParticles(p, cor, true, c.getX() + 0.5, c.getY() + 1.3, c.getZ() + 0.5, 3, 0.2, 0, 0.2, 0);
        }
    }

    /** Quem caiu numa invasão volta ao normal quando ela acaba (ou se ele sair, cair a conexão, o servidor reiniciar). */
    private static void levantarCaidos(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!p.getPersistentData().contains(CAIDO)) continue;
            ReinoJogador r = Terra.aqui(p.level()) ? noHex(Hex.em(p.getX(), p.getZ())) : null;
            if (r != null && Invasao.lutando(r.dono)) continue;
            net.minecraft.world.level.GameType modo = net.minecraft.world.level.GameType.byId(p.getPersistentData().getInt(CAIDO));
            p.getPersistentData().remove(CAIDO);
            p.setGameMode(modo == net.minecraft.world.level.GameType.SPECTATOR ? net.minecraft.world.level.GameType.SURVIVAL : modo);
            if (Terra.aqui(p.level())) {
                ReinoJogador meu = de(p) != null ? de(p) : r;
                if (meu != null) p.teleportTo(meu.cx() + 0.5, Terra.CHAO + 1, meu.cz() + 2.5);
                p.setHealth(p.getMaxHealth());
            }
        }
    }

    /**
     * As teclas da barra de habilidades no modo Comandante viram ordens às tropas da casa. Devolve false quando o jogador
     * não está no modo Comandante (aí a tecla é a habilidade de sempre do personagem).
     */
    public static boolean ordemDoComandante(ServerPlayer p, int tecla) {
        if (p.getPersistentData().contains(CERCO)) {   // atacante voando sobre o reino inimigo: as teclas posicionam as tropas
            ReinoJogador def = Terra.aqui(p.level()) ? noHex(Hex.em(p.getX(), p.getZ())) : null;
            String msg = def == null ? null : Invasao.teclaDoCerco((ServerLevel) p.level(), p, def, tecla, mira(p, 220));
            if (msg != null) p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        if (!p.getPersistentData().contains(COMANDANTE_TAG)) return false;
        ReinoJogador r = de(p);
        int[] pend = PENDENTE.get(p.getUUID());
        if (pend != null && r != null) {   // construir ou mudar de lugar pela visão de cima: 1ª tecla confirma, 2ª cancela
            if (tecla == 0) {
                BlockPos onde = mira(p, 200);
                if (onde == null) { p.displayClientMessage(Component.literal("Olhe para o chão do reino.").withStyle(ChatFormatting.GRAY), true); return true; }
                if (colocarEm(p, r, Tipo.values()[pend[0]], pend[1], onde) != 0) PENDENTE.remove(p.getUUID());
            } else if (tecla == 1) { PENDENTE.remove(p.getUUID()); p.displayClientMessage(Component.literal("Cancelado.").withStyle(ChatFormatting.GRAY), true); }
            else p.displayClientMessage(Component.literal("1ª tecla de habilidade confirma o lugar · 2ª cancela.").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        if (tecla == 3 && r != null) { abrir(p, 0, 0, "", true); return true; }   // 4ª tecla: o menu do reino (o observador não abre o inventário)
        if (r == null || !Invasao.lutando(r.dono)) { p.displayClientMessage(Component.literal("Comandante: a 4ª tecla de habilidade abre o menu do reino. As ordens às tropas valem durante uma batalha.").withStyle(ChatFormatting.GRAY), true); return true; }
        if (tecla == 0) {
            net.minecraft.world.phys.HitResult alvo = p.pick(160, 1f, false);
            if (alvo.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) { p.displayClientMessage(Component.literal("Olhe para um ponto do chão do reino.").withStyle(ChatFormatting.GRAY), true); return true; }
            double x = alvo.getLocation().x, z = alvo.getLocation().z;
            if (!r.noLote((int) Math.floor(x), (int) Math.floor(z))) { p.displayClientMessage(Component.literal("Fora do seu terreno.").withStyle(ChatFormatting.GRAY), true); return true; }
            Invasao.ordenar(r.dono, 1, x, z);
            ((ServerLevel) p.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, x, Terra.CHAO + 1.5, z, 30, 1.2, 0.6, 1.2, 0);
            p.displayClientMessage(Component.literal("⚑ Tropas: reunir no ponto marcado.").withStyle(ChatFormatting.GOLD), true);
        } else if (tecla == 1) { Invasao.ordenar(r.dono, 2, 0, 0); p.displayClientMessage(Component.literal("⚑ Tropas: defender o Castelo.").withStyle(ChatFormatting.GOLD), true); }
        else if (tecla == 2) { Invasao.ordenar(r.dono, 0, 0, 0); p.displayClientMessage(Component.literal("⚑ Tropas: atacar à vontade.").withStyle(ChatFormatting.GOLD), true); }
        else p.displayClientMessage(Component.literal("Ordens: 1ª tecla reunir onde você olha · 2ª defender o Castelo · 3ª atacar à vontade · 4ª menu do reino.").withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    // ------------------------------------------------------------------ rank da Guilda e arsenal

    /**
     * O rank de cada nível do Castelo (1 = E ... 6 = S; o F não tem Castelo próprio): 1–3 E, 4–6 D, 7–9 C, 10–12 B, 13–14 A, 15 S.
     * É o rank da Guilda que a conta precisa para o Castelo chegar ao nível, e o rank do equipamento das tropas.
     */
    /**
     * Nível dos monstros dentro de um reino (invasores): o nível mínimo do rank da Guilda que o Castelo pede. Antes vinha da
     * distância do centro do mapa, como no mundo normal, e um reino Castelo 12 recebia saqueadores de nível 1 a 8; um reino
     * mais longe do centro receberia invasores mais fortes com o mesmo Castelo. 0 fora de um reino.
     */
    public static int nivelDosMonstros(double x, double z) {
        ReinoJogador r = noHex(Hex.em(x, z));
        return r == null ? 0 : br.com.frxcode.frxworld.progressao.ConfigJogo.nivelMinDoRank(rankDoCastelo(r.nivelCastelo()));
    }

    static int rankDoCastelo(int nivel) { return nivel <= 3 ? 1 : nivel <= 6 ? 2 : nivel <= 9 ? 3 : nivel <= 12 ? 4 : nivel <= 14 ? 5 : 6; }

    /**
     * A classe de um equipamento (0 = F ... 6 = S, -1 se não é arma nem armadura): a mesma do resto do jogo
     * ({@code ClassesEquip}), que aparece na descrição do item e já vale para os itens de todos os mods.
     */
    static int rankDoItem(ItemStack st) { return br.com.frxcode.frxworld.progressao.ClassesEquip.classe(st); }

    private static final Item[][] ARMADURAS = {
            {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
            {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
            {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
            {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
            {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS}};
    private static final Item[] ESPADAS = {Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD};
    private static final Item[] PICARETAS = {Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE};

    /** A melhor armadura do jogo (0 couro ... 4 netherite) que a classe do Castelo permite: o conjunto inteiro precisa caber no rank. */
    static int faixaArmadura(int castelo) {
        int rank = rankDoCastelo(castelo), melhor = 0;
        for (int i = 0; i < ARMADURAS.length; i++) {
            boolean cabe = true;
            for (Item peca : ARMADURAS[i]) if (rankDoItem(new ItemStack(peca)) > rank) cabe = false;
            if (cabe) melhor = i;
        }
        return melhor;
    }

    /** A melhor arma da lista (madeira ... netherite) que a classe do Castelo permite. */
    static int faixaArma(int castelo, Item[] armas) {
        int rank = rankDoCastelo(castelo), melhor = 0;
        for (int i = 0; i < armas.length; i++) if (rankDoItem(new ItemStack(armas[i])) <= rank) melhor = i;
        return melhor;
    }

    /** Quantos ranks o Castelo está acima do netherite: vira nível de encantamento no equipamento de fábrica (até 4). */
    static int encantoDeFabrica(int castelo) {
        if (faixaArmadura(castelo) < 4) return 0;
        return Math.max(0, Math.min(4, rankDoCastelo(castelo) - rankDoItem(new ItemStack(Items.NETHERITE_CHESTPLATE))));
    }

    private static boolean ehArma(ItemStack st) {
        if (st.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem || st.getItem() instanceof net.minecraft.world.item.ShieldItem || st.getItem() instanceof net.minecraft.world.item.ArmorItem) return false;
        double dano = 1;
        for (net.minecraft.world.entity.ai.attributes.AttributeModifier mod : st.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))
            if (mod.getOperation() == net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION) dano += mod.getAmount();
        return dano >= 3;
    }

    /** Por que o dono não pode subir o Castelo para {@code nivelAlvo} (null se pode): vale o maior rank entre os personagens da conta. */
    private static String travaRank(ServerPlayer p, int nivelAlvo) {
        if (!Ajustes.rankNoCastelo) return null;
        int pede = rankDoCastelo(nivelAlvo), tem = br.com.frxcode.frxworld.acesso.Personagens.maiorRank(p);
        if (tem >= pede) return null;
        return "O Castelo nível " + nivelAlvo + " pede rank " + br.com.frxcode.frxworld.progressao.ConfigJogo.nomeRank(pede) + " na Guilda (o seu é " + br.com.frxcode.frxworld.progressao.ConfigJogo.nomeRank(tem) + ").";
    }

    private static final net.minecraft.world.entity.EquipmentSlot[] PECAS = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
    private static final String TAG_TROPA = "frx_tropa_";

    // ------------------------------------------------------------------ vigias da Torre de Arqueiros

    static final String TAG_VIGIA = "frx_gr_vigia";
    private static final int[][] CANTO_VIGIA = {{-1, -1}, {1, 1}, {1, -1}};

    /** Vigias no topo de uma Torre de Arqueiros de pé: 1 até o nível 5, 2 até o 10, 3 acima disso. */
    static int vigiasDaTorre(Estrutura e) { return e.tipo != Tipo.TORRE || e.nivel <= 0 || e.emObra() || e.danificada ? 0 : e.nivel <= 5 ? 1 : e.nivel <= 10 ? 2 : 3; }
    static int vigias(ReinoJogador r) { int t = 0; for (Estrutura e : r.estruturas) t += vigiasDaTorre(e); return t; }
    /** Número (no reino) do primeiro vigia da torre: é a posição dele na fila de quem recebe as peças do dono. */
    static int primeiroVigia(ReinoJogador r, Estrutura torre) { int t = 0; for (Estrutura e : r.estruturas) { if (e == torre) return t; t += vigiasDaTorre(e); } return t; }
    /** Peças que o dono deu aos vigias: 0 capacete, 1 peitoral, 2 calça, 3 bota, 4 arco, 5 flechas (estoque de todas as torres). */
    private static ListTag pecasVigia(ReinoJogador r, int peca) { return r.arsenal.getList("v_" + peca, Tag.TAG_COMPOUND); }
    /** Onde o vigia número {@code k} da torre fica: {x, y dos pés, z}. */
    static double[] postoDoVigia(Estrutura torre, int k) {
        int[] c = CANTO_VIGIA[Math.floorMod(k, CANTO_VIGIA.length)];
        return new double[]{torre.x + c[0] + 0.5, Terra.CHAO + 2 + Modelos.pisoTorre(torre.nivel), torre.z + c[1] + 0.5};
    }

    private static ItemStack pecaDoVigia(ReinoJogador r, int vigia, int peca) {
        ListTag l = pecasVigia(r, peca);
        if (vigia < 0 || vigia >= l.size()) return ItemStack.EMPTY;
        ItemStack st = ItemStack.of(l.getCompound(vigia));
        return st.isEmpty() || rankDoItem(st) > rankDoCastelo(r.nivelCastelo()) ? ItemStack.EMPTY : st;
    }

    /** Quanto o arco que o dono deu ao vigia aumenta o tiro: 15% por nível de Força. Sem arco do dono, 1. */
    static double bonusArco(ReinoJogador r, int vigia) {
        ItemStack arco = pecaDoVigia(r, vigia, 4);
        return arco.isEmpty() ? 1 : 1 + 0.15 * net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS, arco);
    }
    static boolean arcoComChama(ReinoJogador r, int vigia) {
        ItemStack arco = pecaDoVigia(r, vigia, 4);
        return !arco.isEmpty() && net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.FLAMING_ARROWS, arco) > 0;
    }
    /** A armadura que o dono deu aos vigias reforça o coração da torre na guerra: 2% por ponto de armadura, até o dobro. */
    static double reforcoTorre(ReinoJogador r, Estrutura torre) {
        int pontos = 0, g0 = primeiroVigia(r, torre);
        for (int k = 0; k < vigiasDaTorre(torre); k++) for (int i = 0; i < 4; i++)
            if (pecaDoVigia(r, g0 + k, i).getItem() instanceof net.minecraft.world.item.ArmorItem a) pontos += a.getDefense();
        return 1 + Math.min(1.0, 0.02 * pontos);
    }
    /** Tira uma flecha do estoque das torres (ou devolve vazio se não há): o tiro leva o efeito dela. */
    static ItemStack gastarFlecha(ReinoJogador r) {
        ListTag l = pecasVigia(r, 5);
        if (l.isEmpty()) return ItemStack.EMPTY;
        ItemStack pilha = ItemStack.of(l.getCompound(0));
        if (pilha.isEmpty()) { l.remove(0); r.arsenal.put("v_5", l); sujo = true; return ItemStack.EMPTY; }
        ItemStack uma = pilha.split(1);
        if (pilha.isEmpty()) l.remove(0); else l.set(0, pilha.save(new CompoundTag()));
        r.arsenal.put("v_5", l);
        sujo = true;
        return uma;
    }
    private static int flechas(ReinoJogador r) { int t = 0; for (Tag x : pecasVigia(r, 5)) t += ItemStack.of((CompoundTag) x).getCount(); return t; }

    /** Põe os vigias no topo das torres do reino (figurantes parados, com o equipamento que o dono deu). Devolve quem foi criado. */
    static List<UUID> porVigias(ServerLevel n, ReinoJogador r) {
        List<UUID> l = new ArrayList<>();
        int g = 0;
        for (Estrutura e : r.estruturas) for (int k = 0, q = vigiasDaTorre(e); k < q; k++, g++) {
            double[] onde = postoDoVigia(e, k);
            net.minecraft.world.entity.Mob v = soldado(n, Balanco.Tropa.ARQUEIRO, r.nivelCastelo(), (int) Math.floor(onde[0]), (int) Math.floor(onde[2]));
            if (v == null) continue;
            for (int i = 0; i < 5; i++) { ItemStack st = pecaDoVigia(r, g, i); if (!st.isEmpty()) v.setItemSlot(i < 4 ? PECAS[i] : net.minecraft.world.entity.EquipmentSlot.MAINHAND, st); }
            v.setNoAi(true);
            v.setInvulnerable(true);
            v.setPersistenceRequired();
            v.setCustomName(Component.literal("Vigia"));
            v.addTag(Terra.TAG); v.addTag(TAG_VIGIA);
            v.getPersistentData().putInt("frx_torre", e.id);
            v.getPersistentData().putInt("frx_vigia", k);
            v.moveTo(onde[0], onde[1], onde[2], k * 120f, 0);
            MOBS_VIVOS.add(v.getUUID());
            n.addFreshEntity(v);
            l.add(v.getUUID());
        }
        return l;
    }

    /**
     * Clique num vigia da torre: armadura e arco vestem um vigia cada (até a classe do Castelo); flechas com efeito e
     * espectrais vão para o estoque que todas as torres gastam, uma por tiro. Agachado e de mão vazia, o dono recolhe tudo.
     */
    private static void arsenalVigia(ServerPlayer p, ReinoJogador r) {
        if (Invasao.ativa(r.dono) || Invasao.atacando(r.dono)) { aviso(p, "Não dá para trocar o equipamento dos vigias no meio de uma batalha.", false); return; }
        ItemStack mao = p.getMainHandItem();
        ServerLevel n = (ServerLevel) p.level();
        String[] nomes = {"capacete", "peitoral", "calça", "bota", "arco"};
        String[] letra = {"F", "E", "D", "C", "B", "A", "S"};
        int total = vigias(r), rankItem = rankDoItem(mao), rankReino = rankDoCastelo(r.nivelCastelo());
        boolean armadura = mao.getItem() instanceof net.minecraft.world.item.ArmorItem pa && pa.getEquipmentSlot().getType() == net.minecraft.world.entity.EquipmentSlot.Type.ARMOR;
        boolean arco = mao.getItem() instanceof net.minecraft.world.item.BowItem;
        boolean flecha = mao.is(Items.TIPPED_ARROW) || mao.is(Items.SPECTRAL_ARROW);
        if ((armadura || arco) && rankItem > rankReino) {
            aviso(p, mao.getHoverName().getString() + " é rank " + letra[rankItem] + ". Com o Castelo nível " + r.nivelCastelo() + " os vigias usam até o rank " + letra[rankReino] + ".", false);
            return;
        }
        if (armadura || arco) {
            int i = armadura ? 3 - ((net.minecraft.world.item.ArmorItem) mao.getItem()).getEquipmentSlot().getIndex() : 4;
            ListTag l = pecasVigia(r, i);
            if (l.size() >= total) { aviso(p, "Você tem " + total + " vigia(s) e já deu " + l.size() + " " + nomes[i] + "(s). Cada peça veste um vigia só.", false); return; }
            ItemStack nova = mao.split(1);
            l.add(nova.save(new CompoundTag()));
            r.arsenal.put("v_" + i, l);
            sujo = true;
            tirarMoradores(n, r.dono);
            p.playNotifySound(SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 1f, 1f);
            aviso(p, nova.getHoverName().getString() + " entregue: " + l.size() + " de " + total + " vigia(s) com " + nomes[i] + " seu. " + (arco ? "Cada nível de Força dá +15% de dano ao tiro; Chama põe fogo no alvo." : "A armadura dos vigias reforça o coração da torre na guerra (2% por ponto de armadura)."), true);
        } else if (flecha) {
            int tem = flechas(r), cabe = total * 256 - tem;
            if (cabe <= 0) { aviso(p, "O estoque de flechas das torres está cheio (" + tem + ").", false); return; }
            ItemStack vai = mao.split(Math.min(mao.getCount(), cabe));
            ListTag l = pecasVigia(r, 5);
            l.add(vai.save(new CompoundTag()));
            r.arsenal.put("v_5", l);
            sujo = true;
            p.playNotifySound(SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 1f, 1f);
            aviso(p, vai.getCount() + "× " + vai.getHoverName().getString() + " no estoque das torres (" + (tem + vai.getCount()) + " ao todo). Cada tiro gasta uma e leva o efeito dela.", true);
        } else if (mao.is(Items.ARROW)) {
            aviso(p, "Flecha comum não muda nada: as torres já atiram sem gastar. Entregue flechas com efeito (de poção) ou espectrais.", false);
        } else if (mao.isEmpty() && p.isShiftKeyDown()) {
            int voltou = 0;
            for (int i = 0; i < 6; i++) {
                for (Tag x : pecasVigia(r, i)) { ItemStack st = ItemStack.of((CompoundTag) x); if (!st.isEmpty()) { voltou += st.getCount(); if (!p.getInventory().add(st)) p.drop(st, false); } }
                r.arsenal.remove("v_" + i);
            }
            if (voltou > 0) { sujo = true; tirarMoradores(n, r.dono); }
            aviso(p, voltou > 0 ? "Você recolheu " + voltou + " item(ns) dos vigias." : "Os vigias não têm nada seu.", voltou > 0);
        } else aviso(p, "Vigia: entregue armadura ou arco de rank até " + letra[rankReino] + " (uma peça por vigia; você tem " + total + "), ou flechas com efeito e espectrais (estoque: " + flechas(r) + "). Agachado e de mão vazia, você recolhe tudo.", true);
    }

    private static ListTag pecas(ReinoJogador r, Balanco.Tropa t, int peca) { return r.arsenal.getList("t" + t.ordinal() + "_" + peca, Tag.TAG_COMPOUND); }

    /**
     * Veste o soldado número {@code ordem} (0, 1, 2...) do tipo com as peças do arsenal: cada peça que o dono deu veste
     * um soldado só. Quem fica sem peça usa a do Quartel.
     */
    static void vestir(net.minecraft.world.entity.Mob m, ReinoJogador r, Balanco.Tropa t, int ordem) {
        if (r == null) return;
        int teto = rankDoCastelo(r.nivelCastelo());
        for (int i = 0; i < 5; i++) {
            ListTag l = pecas(r, t, i);
            if (ordem < 0 || ordem >= l.size()) continue;
            ItemStack st = ItemStack.of(l.getCompound(ordem));
            if (st.isEmpty() || rankDoItem(st) > teto) continue;   // peça acima da classe do Castelo fica guardada, sem vestir
            m.setItemSlot(i < 4 ? PECAS[i] : net.minecraft.world.entity.EquipmentSlot.MAINHAND, st);
        }
    }

    /**
     * Clique num soldado do próprio reino: com uma peça de armadura na mão, ela vai para o arsenal daquele tipo de tropa e
     * veste um soldado (uma peça, um soldado; no máximo uma por soldado que o reino tem). Agachado e de mão vazia, o dono
     * recolhe todas as peças daquele tipo.
     */
    private static void arsenal(ServerPlayer p, net.minecraft.world.entity.Entity alvo) {
        ReinoJogador r = de(p);
        if (r == null || noHex(Hex.em(alvo.getX(), alvo.getZ())) != r) return;
        if (alvo.getTags().contains(TAG_VIGIA)) { arsenalVigia(p, r); return; }
        Balanco.Tropa t = null;
        for (String tag : alvo.getTags()) if (tag.startsWith(TAG_TROPA)) { try { t = Balanco.Tropa.values()[Integer.parseInt(tag.substring(TAG_TROPA.length()))]; } catch (Exception ignorado) { } }
        if (t == null) return;
        if (Invasao.ativa(r.dono) || Invasao.atacando(r.dono)) { aviso(p, "Não dá para trocar o equipamento das tropas no meio de uma batalha.", false); return; }
        ItemStack mao = p.getMainHandItem();
        ServerLevel n = (ServerLevel) p.level();
        String[] nomes = {"capacete", "peitoral", "calça", "bota", "arma"};
        String[] letra = {"F", "E", "D", "C", "B", "A", "S"};
        int rankItem = rankDoItem(mao), rankReino = rankDoCastelo(r.nivelCastelo());
        boolean armadura = mao.getItem() instanceof net.minecraft.world.item.ArmorItem pa && pa.getEquipmentSlot().getType() == net.minecraft.world.entity.EquipmentSlot.Type.ARMOR;
        boolean armaDeMao = !armadura && rankItem >= 0 && ehArma(mao);
        if ((armadura || armaDeMao) && rankItem > rankReino) {
            aviso(p, mao.getHoverName().getString() + " é rank " + letra[rankItem] + ". Com o Castelo nível " + r.nivelCastelo() + " as tropas usam até o rank " + letra[rankReino] + ".", false);
            return;
        }
        if (armaDeMao && (t == Balanco.Tropa.ARQUEIRO || t == Balanco.Tropa.DRUIDA || t == Balanco.Tropa.MAGO)) { aviso(p, t.nome + " não troca de arma, só de armadura.", false); return; }
        if (armadura || armaDeMao) {
            int i = armadura ? 3 - ((net.minecraft.world.item.ArmorItem) mao.getItem()).getEquipmentSlot().getIndex() : 4;   // 0 capacete ... 3 bota, 4 arma
            String k = "t" + t.ordinal() + "_" + i;
            ListTag l = pecas(r, t, i);
            int soldados = r.tropas[t.ordinal()];
            if (l.size() >= soldados) { aviso(p, "Você tem " + soldados + " " + t.nome + " e já deu " + l.size() + " " + nomes[i] + "(s). Cada peça veste um soldado só.", false); return; }
            ItemStack nova = mao.split(1);
            l.add(nova.save(new CompoundTag()));
            r.arsenal.put(k, l);
            sujo = true;
            tirarMoradores(n, r.dono);
            p.playNotifySound(SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 1f, 1f);
            aviso(p, nova.getHoverName().getString() + " (rank " + letra[rankItem] + ") entregue: " + l.size() + " de " + soldados + " " + t.nome + " com " + nomes[i] + " seu. Para recolher: agachado, de mão vazia, clique num deles.", true);
        } else if (mao.isEmpty() && p.isShiftKeyDown()) {
            int voltou = 0;
            for (int i = 0; i < 5; i++) {
                for (Tag x : pecas(r, t, i)) { ItemStack st = ItemStack.of((CompoundTag) x); if (!st.isEmpty()) { if (!p.getInventory().add(st)) p.drop(st, false); voltou++; } }
                r.arsenal.remove("t" + t.ordinal() + "_" + i);
            }
            if (voltou > 0) { sujo = true; tirarMoradores(n, r.dono); }
            aviso(p, voltou > 0 ? "Você recolheu " + voltou + " peça(s). Os " + t.nome + " voltaram ao equipamento do Quartel." : "Os " + t.nome + " já usam o equipamento do Quartel.", voltou > 0);
        } else aviso(p, t.nome + ": segure uma armadura ou arma de rank até " + letra[rankReino] + " e clique para equipar um soldado desse tipo (uma peça por soldado). Agachado e de mão vazia, você recolhe as peças.", true);
    }

    /** O golpe do herói tem teto: talentos e efeitos do mundo principal que aumentam o dano na hora não passam daqui. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void tetoDoHeroi(net.minecraftforge.event.entity.living.LivingHurtEvent ev) {
        if (ev.getEntity().level().isClientSide || !Terra.aqui(ev.getEntity().level())) return;
        // desde a 3.0.51 o personagem luta com a força inteira: não há mais teto de dano
    }

    /** Na Terra dos Reinos ninguém morre de verdade, então o Totem da Imortalidade não é gasto. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void semGastarTotem(net.minecraftforge.event.entity.living.LivingUseTotemEvent ev) {
        if (ev.getEntity() instanceof ServerPlayer p && Terra.aqui(p.level())) ev.setCanceled(true);
    }

    /** Nada do que morre na Terra dos Reinos deixa item ou XP. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void semItens(net.minecraftforge.event.entity.living.LivingDropsEvent ev) {
        if (!ev.getEntity().level().isClientSide && Terra.aqui(ev.getEntity().level()) && !(ev.getEntity() instanceof Player)) ev.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void semXp(net.minecraftforge.event.entity.living.LivingExperienceDropEvent ev) {
        if (!ev.getEntity().level().isClientSide && Terra.aqui(ev.getEntity().level())) ev.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void semEstrago(net.minecraftforge.event.entity.EntityMobGriefingEvent ev) {
        if (ev.getEntity() != null && !ev.getEntity().level().isClientSide && Terra.aqui(ev.getEntity().level())) ev.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void semNaturais(MobSpawnEvent.FinalizeSpawn ev) {
        if (ev.getLevel() instanceof ServerLevel n && Terra.aqui(n) && ev.getSpawnType() != MobSpawnType.COMMAND) ev.setSpawnCancelled(true);
    }

    /**
     * Invocação de jogador na Terra dos Reinos só ataca o lado contrário ao do dono: quem defende ataca os invasores,
     * quem ataca vai nos soldados do reino. Aldeões, tropas do próprio lado e figurantes ficam fora.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void alvoDaInvocacao(net.minecraftforge.event.entity.living.LivingChangeTargetEvent ev) {
        net.minecraft.world.entity.LivingEntity alvo = ev.getNewTarget();
        if (alvo == null || ev.getEntity().level().isClientSide || !Terra.aqui(ev.getEntity().level())) return;
        if (alvo.getTags().contains(TAG_VIGIA)) { ev.setCanceled(true); return; }   // ninguém persegue o vigia no topo da torre
        if (!ev.getEntity().getTags().contains(br.com.frxcode.frxworld.habilidades.Habilidades.TAG_INVOCADO) || !alvo.getTags().contains(Terra.TAG)) return;
        boolean atacando = ev.getEntity().getPersistentData().hasUUID("frx_dono") && Invasao.atacando(ev.getEntity().getPersistentData().getUUID("frx_dono"));
        if (!alvo.getTags().contains(atacando ? Invasao.TAG_SOLDADO : Invasao.TAG_INIMIGO)) ev.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void semIntrusos(EntityJoinLevelEvent ev) {
        if (!ev.getLevel().isClientSide() && Terra.aqui(ev.getLevel()) && Terra.intruso(ev.getEntity())) ev.setCanceled(true);
        // figurante que sobrou de antes do servidor ligar: some ao carregar (os de agora são criados de novo)
        if (!ev.getLevel().isClientSide() && Terra.aqui(ev.getLevel()) && ev.getEntity() instanceof net.minecraft.world.entity.Mob m && m.getTags().contains(Terra.TAG) && !MOBS_VIVOS.contains(m.getUUID())) ev.setCanceled(true);
        if (!ev.getLevel().isClientSide() && ev.getEntity() instanceof Display.TextDisplay d && d.getTags().contains(TAG_TXT) && !LETREIROS_VIVOS.contains(d.getUUID())) ev.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoClicarBloco(PlayerInteractEvent.RightClickBlock ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !Terra.aqui(p.level())) return;
        BlockPos pos = ev.getPos();
        ReinoJogador aqui = noHex(Hex.em(pos.getX(), pos.getZ()));
        if (aqui != null && Invasao.lutando(aqui.dono)) {   // portão fechado em batalha: o dono atravessa
            boolean portao = ev.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? Invasao.atravessarPortao((ServerLevel) p.level(), p, aqui, pos) : false;
            if (portao) { ev.setCanceled(true); ev.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS); return; }
        }
        ItemStack item = ev.getItemStack();
        Tipo t = planta(item);
        if (t != null) {
            ev.setCanceled(true);
            if (ev.getHand() == InteractionHand.MAIN_HAND) colocar(p, item, t, pos);
            return;
        }
        if (Terra.admin(p)) return;
        ReinoJogador dono = reinoEm(pos.getX(), pos.getZ());
        Estrutura e = dono == null ? null : dono.em(pos.getX(), pos.getZ());
        if (e != null) {   // clicar numa estrutura abre o menu dela (para o dono); ninguém usa os blocos do modelo
            ev.setCanceled(true);
            if (ev.getHand() == InteractionHand.MAIN_HAND && dono.dono.equals(p.getUUID()) && liberado(p)) abrir(p, 1, e.id, "", true);
            return;
        }
        // fora do próprio terreno ninguém usa nem coloca nada; baú do Fim não abre aqui (traria itens do mundo principal)
        if (p.level().getBlockState(pos).is(Blocks.ENDER_CHEST) || dono == null || !dono.dono.equals(p.getUUID()) || !Terra.dentro(p)) ev.setCanceled(true);
    }

    /** Ninguém negocia com os aldeões do reino nem mexe neles. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoClicarEntidade(PlayerInteractEvent.EntityInteract ev) {
        if (!ev.getEntity().level().isClientSide && Terra.aqui(ev.getEntity().level()) && ev.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && ev.getEntity() instanceof ServerPlayer sp) {
            try { arsenal(sp, ev.getTarget()); } catch (Exception ex) { FrxWorld.LOG.warn("Guerra dos Reinos: arsenal", ex); }
        }
        if (!ev.getEntity().level().isClientSide && Terra.aqui(ev.getEntity().level()) && !Terra.admin(ev.getEntity()) && ev.getTarget().getTags().contains(Terra.TAG)) ev.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoClicarEntidade2(PlayerInteractEvent.EntityInteractSpecific ev) {
        if (!ev.getEntity().level().isClientSide && Terra.aqui(ev.getEntity().level()) && !Terra.admin(ev.getEntity()) && ev.getTarget().getTags().contains(Terra.TAG)) ev.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoUsarBalde(net.minecraftforge.event.entity.player.FillBucketEvent ev) {
        if (!ev.getEntity().level().isClientSide && Terra.aqui(ev.getEntity().level()) && !Terra.admin(ev.getEntity())) ev.setCanceled(true);
    }

    private static final Set<String> COMANDOS = Set.of("reino", "msg", "tell", "w", "me", "g", "grupo", "ping", "help", "list");

    /** Na Terra dos Reinos só valem os comandos do reino e os de conversa (nada que traga itens do mundo principal). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void comandosPermitidos(net.minecraftforge.event.CommandEvent ev) {
        if (!(ev.getParseResults().getContext().getSource().getEntity() instanceof ServerPlayer p) || !Terra.dentro(p) || p.hasPermissions(2)) return;
        String cmd = ev.getParseResults().getReader().getString().trim();
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        if (COMANDOS.contains(cmd.split(" ")[0].toLowerCase(Locale.ROOT))) return;
        ev.setCanceled(true);
        p.sendSystemMessage(Component.literal("Esse comando não funciona na Terra dos Reinos. Para voltar ao mundo: /reino sair").withStyle(ChatFormatting.RED));
    }

    @SubscribeEvent
    public void aoTrocarDimensao(PlayerEvent.PlayerChangedDimensionEvent ev) {
        if (ev.getEntity() instanceof ServerPlayer p && ev.getFrom() == Terra.MUNDO && ev.getTo() != Terra.MUNDO) { tirarPlantas(p); Terra.saiuPorFora(p); }
    }

    // ------------------------------------------------------------------ relógio

    @SubscribeEvent
    public void aoTick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END) return;
        MinecraftServer s = ev.getServer();
        int t = s.getTickCount();
        if (t % 20 != 0) return;
        carregar(s);
        ServerLevel n = Terra.mundo(s);
        long agora = System.currentTimeMillis();
        Set<UUID> ativos = new HashSet<>();
        if (n != null) for (ServerPlayer p : n.players()) {
            if (t % 40 == 0) enviarHud(p);
            if (Terra.dentro(p)) { ReinoJogador meuR = REINOS.get(p.getUUID()); Heroi.ajustar(p, meuR == null ? 1 : meuR.nivelCastelo()); }
            if (Terra.dentro(p)) { p.getFoodData().setFoodLevel(20); if (p.getY() < 1) { ReinoJogador r = de(p); if (r != null) Terra.levar(p, r); } }
            ReinoJogador r = noHex(Hex.em(p.getX(), p.getZ()));
            if (r != null) ativos.add(r.dono);
            // invasão automática: de segunda a sexta, uma por dia, depois de alguns minutos do dono em casa
            if (r != null && r.dono.equals(p.getUUID()) && Terra.dentro(p) && (!p.isSpectator() || p.getPersistentData().contains(COMANDANTE_TAG))) {
                int seg = EM_CASA.merge(r.dono, 1, Integer::sum);
                r.ultimoAcesso = agora;
                if (seg >= Ajustes.autoMinutos * 60 && diaDeSemana() && !r.autoDia.equals(diaDeHoje()) && r.nivelCastelo() >= Ajustes.autoCastelo && !Invasao.ativa(r.dono)) {
                    EM_CASA.put(r.dono, 0);
                    Invasao.iniciar(n, r, Balanco.forcaAuto(r.nivelCastelo(), r.espacoTropas()), false, true);
                }
            } else EM_CASA.remove(p.getUUID());
            Tipo pl = planta(p.getMainHandItem());
            if (pl != null) contorno(n, p, pl);
        }
        levantarCaidos(s);
        vigiarComandantes(s);
        vigiarCerco(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (!Terra.aqui(p.level()) || !Terra.dentro(p)) Heroi.limpar(p);
        if (t % 200 == 0) lerAjustes();
        if (t % 1200 == 0) renderPontos();
        if (t % 12000 == 0 && n != null) {   // a cada 10 minutos: um reino abandonado por vez vai dormir
            for (ReinoJogador r : new ArrayList<>(REINOS.values())) {
                if (agora - r.ultimoAcesso < Ajustes.adormeceDias * 86_400_000L || s.getPlayerList().getPlayer(r.dono) != null || Invasao.ativa(r.dono) || Invasao.atacando(r.dono)) continue;
                adormecer(s, r);
                break;
            }
        }
        // donos online: avisa quando uma obra termina, mesmo com ele fora do reino
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            ReinoJogador r = REINOS.get(p.getUUID());
            if (r == null) continue;
            int antes = r.obras();
            if (r.atualizar(agora)) {
                sujo = true;
                int feitas = antes - r.obras();
                p.displayClientMessage(Component.literal("⚒ " + (feitas == 1 ? "Uma obra terminou" : feitas + " obras terminaram") + " no reino de " + r.nome + ".").withStyle(ChatFormatting.GOLD), false);
                p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.3f);
            }
        }
        if (n != null) {
            for (UUID id : ativos) {
                ReinoJogador r = REINOS.get(id);
                if (r == null) continue;
                if (r.atualizar(agora)) sujo = true;
                if (!LETREIROS.containsKey(id)) { limparLetreiros(n, r); LETREIROS.put(id, new HashMap<>()); TEXTOS.put(id, new HashMap<>()); }
                desenharPendentes(n, r);
                letreiros(n, r, agora);
                if (!Invasao.lutando(id) && (t % 100 == 0 || !MORADORES.containsKey(id))) moradores(n, r);
            }
            for (UUID id : new ArrayList<>(MORADORES.keySet())) if (!ativos.contains(id)) tirarMoradores(n, id);
            Invasao.tick(n, agora, ativos);
            LETREIROS.keySet().removeIf(id -> {
                if (ativos.contains(id)) return false;
                Map<Integer, UUID> velhos = LETREIROS.get(id);
                if (velhos != null) LETREIROS_VIVOS.removeAll(velhos.values());   // se o pedaço do mapa já descarregou, o letreiro some quando carregar de novo
                ReinoJogador r = REINOS.get(id);
                if (r != null) limparLetreiros(n, r);
                TEXTOS.remove(id);
                return true;
            });
        }
        for (int i = 0; i < 3 && n != null && !VITRINE.isEmpty(); i++) {
            int[] v = VITRINE.poll();
            Tipo tp = Tipo.values()[v[0]];
            int x = -182 + (v[1] - 1) * 26, z = -100 + v[0] * 26;
            try {
                int topo = Modelos.desenhar(n, x, z, tp, v[1], 14);
                letreiroSolto(n, x, z, topo, tp.nome + (tp.principal ? " · Nv " + v[1] : ""));
            } catch (Exception e) { FrxWorld.LOG.error("Guerra dos Reinos: a vitrine falhou em {} nível {}", tp, v[1], e); }
            if (VITRINE.isEmpty()) FrxWorld.LOG.info("Guerra dos Reinos: vitrine pronta.");
        }
        if (sujo && t % 600 == 0) gravar(s);
    }

    /** Tamanho dos letreiros (admin ajusta na hora com /frx reinos letreiro <tamanho>). */
    private static float escalaLetreiro = 5f;

    /** Letreiro grande e centralizado, para dar para ler de longe. */
    private static void formatoLetreiro(CompoundTag t) {
        t.putString("alignment", "center");
        t.putFloat("view_range", 1.5f);
        CompoundTag tr = new CompoundTag();
        tr.put("translation", floats(0, 0, 0)); tr.put("scale", floats(escalaLetreiro, escalaLetreiro, escalaLetreiro));
        tr.put("left_rotation", floats(0, 0, 0, 1)); tr.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", tr);
    }

    private static ListTag floats(float... v) { ListTag l = new ListTag(); for (float f : v) l.add(net.minecraft.nbt.FloatTag.valueOf(f)); return l; }

    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> BIOMA =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, new ResourceLocation(FrxWorld.MOD_ID, "terra_reinos"));
    private static final Set<Long> BIOMA_VISTO = new HashSet<>();

    /**
     * Pedaços do mapa criados antes do bioma próprio (sem chuva) ficaram como planície, e lá chove. Troca o bioma deles,
     * uma vez, em volta do ponto (x, z), e manda a mudança para quem está perto.
     */
    private static void acertarBioma(ServerLevel n, int x, int z, int raio) {
        try {
            var bioma = n.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(BIOMA);
            List<net.minecraft.world.level.chunk.ChunkAccess> mudados = new ArrayList<>();
            for (int cx = (x - raio) >> 4; cx <= (x + raio) >> 4; cx++) for (int cz = (z - raio) >> 4; cz <= (z + raio) >> 4; cz++) {
                if (!BIOMA_VISTO.add(net.minecraft.world.level.ChunkPos.asLong(cx, cz))) continue;
                net.minecraft.world.level.chunk.LevelChunk c = n.getChunk(cx, cz);
                if (c.getNoiseBiome(0, Terra.CHAO >> 2, 0).is(BIOMA)) continue;
                c.fillBiomesFromNoise((bx, by, bz, amostra) -> bioma, n.getChunkSource().randomState().sampler());
                c.setUnsaved(true);
                mudados.add(c);
            }
            if (!mudados.isEmpty()) {
                n.getChunkSource().chunkMap.resendBiomesForChunks(mudados);
                FrxWorld.LOG.info("Guerra dos Reinos: bioma acertado em {} pedaço(s) do mapa perto de {}, {}.", mudados.size(), x, z);
            }
        } catch (Exception e) { FrxWorld.LOG.error("Guerra dos Reinos: não acertei o bioma perto de {}, {}", x, z, e); }
    }

    /** Faixa de recursos no topo da tela de quem está na Terra dos Reinos (sempre o reino dele, mesmo visitando outro). */
    private static void enviarHud(ServerPlayer p) {
        ReinoJogador r = REINOS.get(p.getUUID());
        CompoundTag d = new CompoundTag();
        d.putBoolean("ativo", r != null);
        if (r != null) {
            r.atualizar(System.currentTimeMillis());
            d.putString("nome", r.nome); d.putInt("cor", r.cor); d.putInt("castelo", r.nivelCastelo());
            for (int i = 0; i < 4; i++) d.putDouble("rec" + i, r.rec[i]);
            d.putLong("cap", r.capacidade()); d.putInt("pop", r.populacao()); d.putInt("alocados", r.alocados());
            d.putInt("construtores", r.construtores()); d.putInt("livres", r.construtoresLivres()); d.putBoolean("semComida", r.semComida);
            d.putInt("vagasTropa", r.vagasTropas()); d.putInt("usadoTropa", r.espacoComFila());
        }
        Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new AbrirMenu("reinohud", d));
    }

    private static void letreiroSolto(ServerLevel n, int x, int z, int topo, String txt) {
        CompoundTag t = new CompoundTag();
        t.putString("id", "minecraft:text_display");
        t.putString("text", Component.Serializer.toJson(Component.literal(txt).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
        t.putString("billboard", "center");
        formatoLetreiro(t);
        ListTag tags = new ListTag();
        tags.add(StringTag.valueOf(TAG_TXT));
        t.put("Tags", tags);
        double y = Terra.CHAO + 1 + topo + 2.2;
        for (Display.TextDisplay d : n.getEntitiesOfClass(Display.TextDisplay.class, new AABB(x - 1, Terra.CHAO, z - 1, x + 2, Terra.CHAO + 70, z + 2), e -> e.getTags().contains(TAG_TXT))) d.discard();
        Entity novo = EntityType.loadEntityRecursive(t, n, e -> { e.moveTo(x + 0.5, y, z + 0.5, 0, 0); return e; });
        if (novo != null) { LETREIROS_VIVOS.add(novo.getUUID()); n.addFreshEntity(novo); }
    }

    /** Desenha no mundo o que mudou (uma estrutura por segundo, para não pesar) e a borda do terreno. */
    private static void desenharPendentes(ServerLevel n, ReinoJogador r) {
        if (r.loteMarcado != r.lote()) { borda(n, r, r.loteMarcado, false); borda(n, r, r.lote(), true); r.loteMarcado = r.lote(); sujo = true; }
        for (Estrutura e : r.estruturas) {
            if (e.tipo == Tipo.MURALHA) {   // a muralha acompanha o nível e o tamanho do terreno
                if (Invasao.ativa(r.dono) || (e.visual == e.nivel && e.extra == r.raioMuralha())) continue;
                if (e.extra > 0 && e.extra != r.raioMuralha()) Modelos.apagarMuralha(n, r.cx(), r.cz(), e.extra);
                Modelos.desenharMuralha(n, r.cx(), r.cz(), r.raioMuralha(), e.nivel, r.cor, new boolean[4]);
                e.visual = e.nivel; e.extra = r.raioMuralha();
                sujo = true;
                return;
            }
            if (e.visual == e.nivel) continue;
            Modelos.desenhar(n, e.x, e.z, e.tipo, e.nivel, r.cor);
            if (e.danificada && e.nivel > 0) Modelos.danificar(n, e.x, e.z, e.tipo, e.nivel);
            e.visual = e.nivel;
            sujo = true;
            Map<Integer, String> tx = TEXTOS.get(r.dono);
            if (tx != null) tx.remove(e.id);
            if (e.nivel > 0) n.playSound(null, new BlockPos(e.x, Terra.CHAO + 2, e.z), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 1.2f);
            return;
        }
    }

    /** Borda do terreno: uma linha de tijolos no chão e um marco com a cor do reino a cada 12 blocos. */
    private static void borda(ServerLevel n, ReinoJogador r, int lado, boolean por) {
        if (lado <= 0) return;
        int m = lado / 2, cx = r.cx(), cz = r.cz();
        BlockState chao = por ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState(), ar = Blocks.AIR.defaultBlockState();
        BlockState marco = Blocks.STONE_BRICK_WALL.defaultBlockState(), la = Modelos.la(r.cor).defaultBlockState();
        for (int a = -m; a <= m; a++) for (int lado4 = 0; lado4 < 4; lado4++) {
            int x = lado4 == 0 ? cx + a : lado4 == 1 ? cx + a : lado4 == 2 ? cx - m : cx + m;
            int z = lado4 == 0 ? cz - m : lado4 == 1 ? cz + m : cz + a;
            BlockPos b = new BlockPos(x, Terra.CHAO, z);
            n.setBlock(b, chao, 2 | 16);
            if (Math.floorMod(a, 12) == 0 || Math.abs(a) == m) {
                BlockState s1 = n.getBlockState(b.above()), s2 = n.getBlockState(b.above(2));
                if (por) { if (s1.isAir()) n.setBlock(b.above(), marco, 2 | 16); if (s2.isAir()) n.setBlock(b.above(2), la, 2 | 16); }
                else { if (s1.is(Blocks.STONE_BRICK_WALL)) n.setBlock(b.above(), ar, 2 | 16); if (s2.getBlock() == la.getBlock()) n.setBlock(b.above(2), ar, 2 | 16); }
            }
        }
    }

    // ------------------------------------------------------------------ letreiros das estruturas

    private static AABB caixa(ReinoJogador r) {
        int m = 130;
        return new AABB(r.cx() - m, Terra.CHAO - 2, r.cz() - m, r.cx() + m, Terra.CHAO + 80, r.cz() + m);
    }

    private static void limparLetreiros(ServerLevel n, ReinoJogador r) {
        for (Display.TextDisplay d : n.getEntitiesOfClass(Display.TextDisplay.class, caixa(r), e -> e.getTags().contains(TAG_TXT))) d.discard();
    }

    private static void tirarLetreiro(ServerLevel n, ReinoJogador r, int id) {
        Map<Integer, UUID> ids = LETREIROS.get(r.dono);
        Map<Integer, String> textos = TEXTOS.get(r.dono);
        if (textos != null) textos.remove(id);
        if (ids == null || !ids.containsKey(id)) return;
        Entity e = n.getEntity(ids.remove(id));
        if (e != null) e.discard();
    }

    // ------------------------------------------------------------------ aldeões e construtores à vista

    static void tirarMoradores(ServerLevel n, UUID reino) {
        List<UUID> l = MORADORES.remove(reino);
        MORADORES_SIG.remove(reino);
        if (l == null) return;
        for (UUID id : l) { Entity e = n.getEntity(id); if (e != null) e.discard(); MORADOR_CASA.remove(id); MOBS_VIVOS.remove(id); }
    }

    /**
     * Põe no reino os aldeões que a conta diz que existem: cada um perto de onde trabalha, os sem trabalho perto da Casa
     * e os construtores perto da obra (ou do Castelo). São só figurantes: a produção continua sendo feita por conta.
     */
    private static void moradores(ServerLevel n, ReinoJogador r) {
        List<Object[]> quer = new ArrayList<>();   // {nome, profissão, estrutura}
        for (Estrutura e : r.estruturas) {
            if (!e.tipo.produz() || e.nivel <= 0) continue;
            String nome = e.tipo == Tipo.SERRARIA ? "Lenhador" : e.tipo == Tipo.PEDREIRA ? "Pedreiro" : e.tipo == Tipo.FAZENDA ? "Fazendeiro" : "Mineiro";
            net.minecraft.world.entity.npc.VillagerProfession prof = e.tipo == Tipo.SERRARIA ? net.minecraft.world.entity.npc.VillagerProfession.FLETCHER
                    : e.tipo == Tipo.PEDREIRA ? net.minecraft.world.entity.npc.VillagerProfession.MASON
                    : e.tipo == Tipo.FAZENDA ? net.minecraft.world.entity.npc.VillagerProfession.FARMER : net.minecraft.world.entity.npc.VillagerProfession.TOOLSMITH;
            for (int i = 0; i < e.aldeoes; i++) quer.add(new Object[]{nome, prof, e});
        }
        Estrutura casa = null, castelo = r.castelo();
        for (Estrutura e : r.estruturas) if (e.tipo == Tipo.CASA && e.nivel > 0) { casa = e; break; }
        for (int i = r.populacao() - r.alocados(); i > 0 && casa != null; i--) quer.add(new Object[]{"Aldeão", net.minecraft.world.entity.npc.VillagerProfession.NITWIT, casa});
        int construtores = r.construtores();
        for (Estrutura e : r.estruturas) if (e.emObra() && construtores > 0) { quer.add(new Object[]{"Construtor", net.minecraft.world.entity.npc.VillagerProfession.ARMORER, e}); construtores--; }
        for (; construtores > 0 && castelo != null; construtores--) quer.add(new Object[]{"Construtor", net.minecraft.world.entity.npc.VillagerProfession.ARMORER, castelo});
        while (quer.size() > MAX_MORADORES) quer.remove(quer.size() - 1);
        // soldados: ficam no Acampamento (até MAX_SOLDADOS à vista, um pouco de cada tipo)
        Estrutura campo = null;
        for (Estrutura e : r.estruturas) if (e.tipo == Tipo.ACAMPAMENTO && e.nivel > 0) { campo = e; break; }
        if (campo != null && ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(GUARDA_MOD)) != null) {
            int[] resta = r.tropas.clone();
            int postos = 0;
            for (boolean andou = true; andou && postos < MAX_SOLDADOS; ) {
                andou = false;
                for (Balanco.Tropa t : Balanco.Tropa.values()) if (resta[t.ordinal()] > 0 && postos < MAX_SOLDADOS) { resta[t.ordinal()]--; postos++; andou = true; quer.add(new Object[]{t.nome, t, campo}); }
            }
        }
        StringBuilder sig = new StringBuilder().append('q').append(r.nivelQuartel()).append(';');
        for (Object[] q : quer) { Estrutura e = (Estrutura) q[2]; sig.append(q[0]).append('@').append(e.id).append(':').append(e.x).append(',').append(e.z).append(';'); }
        List<UUID> atuais = MORADORES.get(r.dono);
        for (Estrutura e : r.estruturas) if (vigiasDaTorre(e) > 0) sig.append("vigia@").append(e.id).append(':').append(e.x).append(',').append(e.z).append('n').append(e.nivel).append(';');
        boolean inteiros = atuais != null && atuais.size() == quer.size() + vigias(r);
        if (inteiros) for (UUID id : atuais) if (n.getEntity(id) == null) { inteiros = false; break; }
        if (inteiros && sig.toString().equals(MORADORES_SIG.get(r.dono))) {
            for (UUID id : atuais) {   // quem se afastou demais volta para perto do trabalho
                Entity e = n.getEntity(id);
                int[] c = MORADOR_CASA.get(id);
                if (e != null && c != null && (Math.abs(e.getX() - c[0]) > 14 || Math.abs(e.getZ() - c[1]) > 14 || !r.noLote(e.getBlockX(), e.getBlockZ()))) e.teleportTo(c[0] + 0.5, Terra.CHAO + 1, c[1] + 0.5);
            }
            return;
        }
        tirarMoradores(n, r.dono);
        List<UUID> novos = new ArrayList<>();
        Map<Integer, Integer> porEstrutura = new HashMap<>();
        Map<Balanco.Tropa, Integer> porTropa = new HashMap<>();
        for (Object[] q : quer) {
            Estrutura e = (Estrutura) q[2];
            int i = porEstrutura.merge(e.id, 1, Integer::sum) - 1;
            int x = e.x - e.raio() + (i * 2) % (e.tipo.lado), z = e.z + e.raio() + 2 + (i * 2) / e.tipo.lado;
            if (q[1] instanceof Balanco.Tropa) { x = e.x - 3 + (i % 4) * 2; z = e.z + e.raio() + 2 + i / 4; }   // soldados em fila na frente do Acampamento
            if (!r.noLote(x, z)) { x = e.x; z = e.z - e.raio() - 2; }
            net.minecraft.world.entity.Mob v;
            if (q[1] instanceof Balanco.Tropa tropa) { v = soldado(n, tropa, r.nivelCastelo(), x, z); if (v != null) { vestir(v, r, tropa, porTropa.merge(tropa, 1, Integer::sum) - 1); v.addTag(TAG_TROPA + tropa.ordinal()); } }
            else {
                net.minecraft.world.entity.npc.Villager al = EntityType.VILLAGER.create(n);
                if (al != null) { al.setVillagerData(al.getVillagerData().setProfession((net.minecraft.world.entity.npc.VillagerProfession) q[1]).setLevel(2)); al.setVillagerXp(10); }
                v = al;
            }
            if (v == null) continue;
            v.setCustomName(Component.literal((String) q[0]));
            v.setInvulnerable(true);
            v.setPersistenceRequired();
            v.addTag(Terra.TAG);
            v.moveTo(x + 0.5, Terra.CHAO + 1, z + 0.5, n.random.nextFloat() * 360f, 0);
            MOBS_VIVOS.add(v.getUUID());
            MORADOR_CASA.put(v.getUUID(), new int[]{x, z});
            n.addFreshEntity(v);
            novos.add(v.getUUID());
        }
        novos.addAll(porVigias(n, r));
        MORADORES.put(r.dono, novos);
        MORADORES_SIG.put(r.dono, sig.toString());
    }

    /** Um soldado à vista (guarda do Guard Villagers), equipado conforme a tropa e o nível do Quartel. */
    /** Um soldado do tipo, com o equipamento do rank do Castelo (E couro, D malha, C ferro, B diamante, A netherite, S netherite encantado). */
    static net.minecraft.world.entity.Mob soldado(ServerLevel n, Balanco.Tropa t, int castelo, int x, int z) {
        EntityType<?> tipo = ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(GUARDA_MOD));
        if (tipo == null || !(tipo.create(n) instanceof net.minecraft.world.entity.Mob m)) return null;
        m.moveTo(x + 0.5, Terra.CHAO + 1, z + 0.5);
        try { m.finalizeSpawn(n, n.getCurrentDifficultyAt(new BlockPos(x, Terra.CHAO + 1, z)), MobSpawnType.COMMAND, null, null); } catch (Exception ignorado) { }
        int f = faixaArmadura(castelo), fa = faixaArma(castelo, ESPADAS), fp = faixaArma(castelo, PICARETAS), encanto = encantoDeFabrica(castelo);
        Item[][] armadura = ARMADURAS;
        Item[] espada = ESPADAS;
        net.minecraft.world.entity.EquipmentSlot[] partes = PECAS;
        boolean leve = t == Balanco.Tropa.ARQUEIRO;
        // Druida, Mago e Assassino vestem couro tingido (verde, roxo, preto), cada um com a sua arma
        int tinta = t == Balanco.Tropa.DRUIDA ? 0x3F7A2A : t == Balanco.Tropa.MAGO ? 0x6A2FA0 : t == Balanco.Tropa.ASSASSINO ? 0x1B1B1F : -1;
        for (int i = 0; i < 4; i++) {
            ItemStack peca;
            if (tinta >= 0) { peca = new ItemStack(armadura[0][i]); ((net.minecraft.world.item.DyeableLeatherItem) peca.getItem()).setColor(peca, tinta); if (i == 0 && t != Balanco.Tropa.ASSASSINO) peca = ItemStack.EMPTY; }
            else peca = leve && (i == 0 || i == 2) ? ItemStack.EMPTY : new ItemStack(armadura[f][i]);
            m.setItemSlot(partes[i], peca);
        }
        Item arma = leve ? Items.BOW : t == Balanco.Tropa.DRUIDA ? Items.STICK : t == Balanco.Tropa.MAGO ? Items.BLAZE_ROD : t == Balanco.Tropa.ENGENHEIRO ? PICARETAS[fp] : espada[fa];
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(arma));
        m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, t == Balanco.Tropa.CAVALEIRO ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY);
        if (encanto > 0) {   // Castelo acima da classe do netherite: o equipamento de fábrica vem encantado
            for (net.minecraft.world.entity.EquipmentSlot s : PECAS) { ItemStack st = m.getItemBySlot(s); if (!st.isEmpty() && st.getItem() instanceof net.minecraft.world.item.ArmorItem) st.enchant(net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION, encanto); }
            ItemStack armaS = m.getMainHandItem();
            if (armaS.getItem() instanceof net.minecraft.world.item.SwordItem) armaS.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, encanto);
        }
        for (net.minecraft.world.entity.EquipmentSlot s : net.minecraft.world.entity.EquipmentSlot.values()) m.setDropChance(s, 0f);
        return m;
    }

    private static String texto(ReinoJogador r, Estrutura e, long agora) {
        String topo = e.tipo.nome + (e.tipo.principal && e.nivel > 0 ? " · Nv " + e.nivel : "");
        String naGuerra = Invasao.coracaoDe(r.dono, e);
        if (naGuerra != null) return topo + "\n" + naGuerra;
        String baixo;
        if (e.emObra()) baixo = "§6⚒ " + (e.nivel == 0 ? "Construindo" : "Melhorando") + " · " + Balanco.tempo(e.obraFim - agora);
        else if (e.tipo.produz()) {
            if (e.aldeoes <= 0) baixo = "§cSem aldeões";
            else if (e.acumulado >= r.teto(e) - 0.5) baixo = "§cCheio!";
            else if (e.acumulado >= Math.max(10, r.teto(e) * 0.1)) baixo = "§aColetar " + Balanco.numero(e.acumulado);
            else baixo = "§7" + Balanco.numero(r.taxa(e)) + "/h";
        } else if (e.tipo == Tipo.QUARTEL && !r.fila.isEmpty()) baixo = "§6Treinando " + Balanco.Tropa.values()[r.fila.get(0)].nome + " · " + Balanco.tempo(r.treinoFim - agora);
        else if (e.danificada) baixo = "§cDanificada";
        else if (e.tipo == Tipo.ACAMPAMENTO && r.semSoldo) baixo = "§cSem soldo: tropas fracas";
        else if (e.tipo == Tipo.MURALHA && r.portoesCaidos() > 0) baixo = "§c" + r.portoesCaidos() + (r.portoesCaidos() == 1 ? " portão caído" : " portões caídos");
        else if (e.tipo == Tipo.ACAMPAMENTO) baixo = "§7Tropas " + r.espacoTropas() + "/" + r.vagasTropas();
        else baixo = "";
        return topo + (baixo.isEmpty() ? "" : "\n" + baixo);
    }

    private static void letreiros(ServerLevel n, ReinoJogador r, long agora) {
        Map<Integer, UUID> ids = LETREIROS.get(r.dono);
        Map<Integer, String> textos = TEXTOS.get(r.dono);
        if (ids == null || textos == null) return;
        for (Estrutura e : r.estruturas) {
            if (e.visual != e.nivel) continue;
            String txt = texto(r, e, agora);
            Entity atual = ids.containsKey(e.id) ? n.getEntity(ids.get(e.id)) : null;
            if (atual != null && txt.equals(textos.get(e.id))) continue;
            if (atual != null) atual.discard();
            String[] linhas = txt.split("\n", 2);
            MutableComponent c = Component.literal(linhas[0]).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
            if (linhas.length > 1) c.append(Component.literal("\n" + linhas[1]).withStyle(s -> s.withBold(false)));
            CompoundTag t = new CompoundTag();
            t.putString("id", "minecraft:text_display");
            t.putString("text", Component.Serializer.toJson(c));
            t.putString("billboard", "center");
            t.putInt("background", 0x90000000);
            formatoLetreiro(t);
            ListTag tags = new ListTag();
            tags.add(StringTag.valueOf(TAG_TXT));
            t.put("Tags", tags);
            boolean muralha = e.tipo == Tipo.MURALHA;   // o letreiro da muralha fica em cima do portão sul
            double y = Terra.CHAO + 1 + (muralha ? Modelos.alturaMuralha(e.nivel) + 3 : Modelos.altura(e.tipo, e.nivel)) + 2.2;
            double lx = e.x + 0.5, lz = muralha ? r.cz() + r.raioMuralha() + 0.5 : e.z + 0.5;
            Entity novo = EntityType.loadEntityRecursive(t, n, x -> { x.moveTo(lx, y, lz, 0, 0); return x; });
            if (novo != null) { LETREIROS_VIVOS.add(novo.getUUID()); n.addFreshEntity(novo); ids.put(e.id, novo.getUUID()); textos.put(e.id, txt); }
        }
    }

    /** Contorno da área que a planta vai ocupar, no bloco para onde o jogador olha: verde se serve, vermelho se não. */
    private static void contorno(ServerLevel n, ServerPlayer p, Tipo t) {
        ItemStack mao = p.getMainHandItem();
        int ignorar = mao.hasTag() ? mao.getTag().getInt(MUDANCA) : 0;
        contorno(n, p, t, ignorar, 40, "Clique direito para ");
    }

    /** Onde o jogador está olhando (até {@code alcance} blocos), ou null se não é um bloco. */
    private static BlockPos mira(ServerPlayer p, double alcance) {
        net.minecraft.world.phys.HitResult hit = p.pick(alcance, 1f, false);
        return hit instanceof net.minecraft.world.phys.BlockHitResult bh && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? bh.getBlockPos() : null;
    }

    /** Desenha no chão o contorno da estrutura no ponto para onde o jogador olha: verde se o lugar serve, vermelho se não. */
    private static void contorno(ServerLevel n, ServerPlayer p, Tipo t, int ignorar, double alcance, String comoConfirmar) {
        BlockPos c = mira(p, alcance);
        ReinoJogador r = de(p);
        if (c == null || r == null) return;
        String trava = r.travaLugar(t, c.getX(), c.getZ(), ignorar);
        DustParticleOptions cor = new DustParticleOptions(trava == null ? new Vector3f(0.2f, 1f, 0.3f) : new Vector3f(1f, 0.2f, 0.2f), alcance > 40 ? 3f : 1.5f);
        int raio = t.lado / 2;
        double y = Terra.CHAO + 1.2;
        for (int a = -raio; a <= raio + 1; a++) {
            n.sendParticles(p, cor, true, c.getX() + a, y, c.getZ() - raio, 1, 0, 0, 0, 0);
            n.sendParticles(p, cor, true, c.getX() + a, y, c.getZ() + raio + 1, 1, 0, 0, 0, 0);
            n.sendParticles(p, cor, true, c.getX() - raio, y, c.getZ() + a, 1, 0, 0, 0, 0);
            n.sendParticles(p, cor, true, c.getX() + raio + 1, y, c.getZ() + a, 1, 0, 0, 0, 0);
        }
        p.displayClientMessage(Component.literal(trava == null ? comoConfirmar + (ignorar > 0 ? "mudar " : "construir ") + t.nome + (ignorar > 0 ? " para cá" : " aqui") : trava).withStyle(trava == null ? ChatFormatting.GREEN : ChatFormatting.RED), true);
    }

    // ------------------------------------------------------------------ comandos

    private static ReinoJogador achar(String quem) {
        for (ReinoJogador r : REINOS.values()) if (r.nick.equalsIgnoreCase(quem) || r.nome.equalsIgnoreCase(quem)) return r;
        return null;
    }

    private static int visitar(CommandSourceStack src, String quem) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!liberado(p)) { aviso(p, "A Guerra dos Reinos ainda está em construção. Em breve!", false); return 0; }
        ReinoJogador alvo = achar(quem);
        if (alvo == null) { aviso(p, "Não achei esse reino. Use o nome do reino ou o nick do dono.", false); return 0; }
        if (Terra.aqui(p.level())) Terra.levar(p, alvo);
        else if (!Terra.entrar(p, alvo)) return 0;
        aviso(p, "Você está no reino de " + alvo.nome + " (" + alvo.nick + ").", true);
        return 1;
    }

    @SubscribeEvent
    public void comandos(RegisterCommandsEvent ev) {
        ev.getDispatcher().register(Commands.literal("reino")
                .executes(c -> { abrir(c.getSource().getPlayerOrException(), 0, 0, "", true); return 1; })
                .then(Commands.literal("sair").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); tirarPlantas(p); Terra.sair(p); return 1; }))
                .then(Commands.literal("entrar").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!liberado(p)) { aviso(p, "A Guerra dos Reinos ainda está em construção. Em breve!", false); return 0; }
                    ReinoJogador r = de(p);
                    if (r == null) { fundacao(p, ""); return 0; }
                    if (Terra.aqui(p.level())) Terra.levar(p, r); else Terra.entrar(p, r);
                    return 1;
                }))
                .then(Commands.literal("visitar").then(Commands.argument("reino", StringArgumentType.greedyString()).executes(c -> visitar(c.getSource(), StringArgumentType.getString(c, "reino")))))
                .then(Commands.literal("comandante").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!liberado(p)) return 0;
                    if (p.getPersistentData().contains(COMANDANTE_TAG)) { sairComandante(p, true); return 1; }
                    ReinoJogador r = de(p);
                    String trava = r == null ? "Você ainda não tem um reino." : entrarComandante(p, r);
                    if (trava != null) { aviso(p, trava, false); return 0; }
                    return 1;
                }))
                .then(Commands.literal("grito").executes(c -> comando(c.getSource(), 0)))
                .then(Commands.literal("cura").executes(c -> comando(c.getSource(), 1)))
                .then(Commands.literal("guarda").executes(c -> comando(c.getSource(), 2)))
                .then(Commands.literal("reunir").executes(c -> comando(c.getSource(), 3)))
                .then(Commands.literal("defender").executes(c -> comando(c.getSource(), 4)))
                .then(Commands.literal("avancar").executes(c -> comando(c.getSource(), 5)))
                .then(Commands.literal("seguir").executes(c -> comando(c.getSource(), 6)))
                .then(Commands.literal("atacar").then(Commands.argument("reino", StringArgumentType.greedyString()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!liberado(p)) { aviso(p, "A Guerra dos Reinos ainda está em construção. Em breve!", false); return 0; }
                    ReinoJogador r = de(p), alvo = achar(StringArgumentType.getString(c, "reino"));
                    if (r == null) { aviso(p, "Você ainda não tem um reino.", false); return 0; }
                    if (alvo == null || alvo == r) { aviso(p, "Não achei esse reino. Use o nome do reino ou o nick do dono.", false); return 0; }
                    String trava = marchar(p, r, alvo);
                    if (trava != null) { aviso(p, trava, false); return 0; }
                    return 1;
                }))));

        ev.getDispatcher().register(Commands.literal("frx").requires(c -> c.hasPermission(2)).then(Commands.literal("reinos")
                .then(Commands.literal("abrir").executes(c -> { abrirParaTodos(c.getSource().getServer(), true); c.getSource().sendSuccess(() -> Component.literal("Guerra dos Reinos aberta para todos os jogadores."), true); return 1; }))
                .then(Commands.literal("fechar").executes(c -> { abrirParaTodos(c.getSource().getServer(), false); c.getSource().sendSuccess(() -> Component.literal("Guerra dos Reinos só para admin."), true); return 1; }))
                .then(Commands.literal("lista").executes(c -> {
                    carregar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Reinos: " + REINOS.size() + " de " + Hex.REINOS.size() + (aberto ? " · aberto a todos" : " · só admin")), false);
                    for (ReinoJogador r : REINOS.values()) {
                        r.atualizar(System.currentTimeMillis());
                        c.getSource().sendSuccess(() -> Component.literal(" " + r.nome + " (" + r.nick + ") · hex " + r.casa + " em " + r.cx() + ", " + r.cz() + " · Castelo " + r.nivelCastelo()
                                + " · " + r.estruturas.size() + " estruturas · " + r.obras() + " obra(s)"), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("tempo").then(Commands.argument("horas", IntegerArgumentType.integer(1, 24 * 400)).executes(c -> {
                    ReinoJogador r = meu(c.getSource());
                    if (r == null) return 0;
                    long ms = IntegerArgumentType.getInteger(c, "horas") * 3_600_000L;
                    r.calculado -= ms;
                    for (Estrutura e : r.estruturas) if (e.emObra()) { e.obraFim -= ms; e.obraInicio -= ms; }
                    if (r.treinoFim > 0) r.treinoFim -= ms;   // a fila de treino anda junto
                    sujo = true;
                    c.getSource().sendSuccess(() -> Component.literal("O reino de " + r.nome + " avançou " + IntegerArgumentType.getInteger(c, "horas") + " hora(s)."), false);
                    return 1;
                })))
                .then(Commands.literal("recursos").then(Commands.argument("quanto", IntegerArgumentType.integer(0, 100_000_000)).executes(c -> {
                    ReinoJogador r = meu(c.getSource());
                    if (r == null) return 0;
                    for (int i = 0; i < 4; i++) r.rec[i] = IntegerArgumentType.getInteger(c, "quanto");
                    sujo = true;
                    c.getSource().sendSuccess(() -> Component.literal("Recursos do reino de " + r.nome + " definidos."), false);
                    return 1;
                })))
                .then(Commands.literal("nivel").then(Commands.argument("nivel", IntegerArgumentType.integer(1, Balanco.NIVEL_MAX)).executes(c -> {
                    ReinoJogador r = meu(c.getSource());
                    if (r == null) return 0;
                    int nv = IntegerArgumentType.getInteger(c, "nivel");
                    for (Estrutura e : r.estruturas) { e.nivel = e.tipo.principal ? nv : 1; e.obraFim = 0; e.obraInicio = 0; }
                    sujo = true;
                    c.getSource().sendSuccess(() -> Component.literal("Tudo no reino de " + r.nome + " foi para o nível " + nv + "."), false);
                    return 1;
                })))
                .then(Commands.literal("invasao").executes(c -> invadir(c.getSource(), 1))
                        .then(Commands.argument("forca", IntegerArgumentType.integer(1, 5)).executes(c -> invadir(c.getSource(), IntegerArgumentType.getInteger(c, "forca")))))
                .then(Commands.literal("guerra")
                        .then(Commands.literal("abrir").executes(c -> { guerraForcada = "aberta"; c.getSource().sendSuccess(() -> Component.literal("Guerra aberta até o servidor reiniciar (ou /frx reinos guerra painel)."), true); return 1; }))
                        .then(Commands.literal("fechar").executes(c -> { guerraForcada = "fechada"; c.getSource().sendSuccess(() -> Component.literal("Guerra fechada até o servidor reiniciar (ou /frx reinos guerra painel)."), true); return 1; }))
                        .then(Commands.literal("painel").executes(c -> { guerraForcada = null; c.getSource().sendSuccess(() -> Component.literal("Guerra segue o painel: " + Ajustes.guerra + (Ajustes.guerraTeste ? " (teste, sem saque)" : "") + "."), true); return 1; })))
                .then(Commands.literal("boneco").executes(c -> boneco(c.getSource())))
                .then(Commands.literal("adormecer").then(Commands.argument("dono", StringArgumentType.word()).executes(c -> {
                    carregar(c.getSource().getServer());
                    ReinoJogador r = achar(StringArgumentType.getString(c, "dono"));
                    if (r == null) { c.getSource().sendFailure(Component.literal("Não achei esse reino.")); return 0; }
                    adormecer(c.getSource().getServer(), r);
                    c.getSource().sendSuccess(() -> Component.literal("Reino " + r.nome + " adormecido. Ele acorda quando o dono abrir o menu do reino."), true);
                    return 1;
                })))
                .then(Commands.literal("auto").executes(c -> {
                    ReinoJogador r = meu(c.getSource());
                    ServerLevel n = Terra.mundo(c.getSource().getServer());
                    if (r == null || n == null) return 0;
                    r.autoDia = "";
                    String trava = Invasao.iniciar(n, r, Balanco.forcaAuto(r.nivelCastelo(), r.espacoTropas()), false, true);
                    if (trava != null) { c.getSource().sendFailure(Component.literal(trava)); return 0; }
                    c.getSource().sendSuccess(() -> Component.literal("Invasão automática do dia chamada agora no reino de " + r.nome + " (força " + Balanco.forcaAuto(r.nivelCastelo(), r.espacoTropas()) + ", vale prestígio)."), false);
                    return 1;
                }))
                .then(Commands.literal("vitrine").executes(c -> {
                    VITRINE.clear();
                    for (Tipo tp : Tipo.values()) for (int nv = 1; nv <= (tp.principal ? Balanco.NIVEL_MAX : 1); nv++) VITRINE.add(new int[]{tp.ordinal(), nv});
                    c.getSource().sendSuccess(() -> Component.literal("Vitrine: " + VITRINE.size() + " modelos sendo desenhados no hexágono do centro (leva cerca de 1 minuto). Para ir: /frx reinos ir"), false);
                    return 1;
                }))
                .then(Commands.literal("ir").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    ServerLevel n = Terra.mundo(p.server);
                    if (n == null) return 0;

                    p.teleportTo(n, -182.5, Terra.CHAO + 1, -116.5, 0, 0);
                    return 1;
                }))
                .then(Commands.literal("letreiro").then(Commands.argument("tamanho", IntegerArgumentType.integer(1, 12)).executes(c -> {
                    escalaLetreiro = IntegerArgumentType.getInteger(c, "tamanho");
                    ServerLevel n = Terra.mundo(c.getSource().getServer());
                    if (n != null) for (UUID id : LETREIROS.keySet()) { ReinoJogador r = REINOS.get(id); if (r != null) limparLetreiros(n, r); }
                    for (Map<Integer, UUID> m : LETREIROS.values()) m.clear();
                    for (Map<Integer, String> m : TEXTOS.values()) m.clear();
                    c.getSource().sendSuccess(() -> Component.literal("Letreiros no tamanho " + (int) escalaLetreiro + " (vale até o próximo reinício; me avise o número bom para ficar fixo)."), false);
                    return 1;
                })))
                .then(Commands.literal("redesenhar").executes(c -> {
                    ReinoJogador r = meu(c.getSource());
                    if (r == null) return 0;
                    for (Estrutura e : r.estruturas) e.visual = -1;
                    r.loteMarcado = 0;
                    c.getSource().sendSuccess(() -> Component.literal("O reino de " + r.nome + " será redesenhado (uma estrutura por segundo, com alguém lá)."), false);
                    return 1;
                }))
                .then(Commands.literal("apagar").then(Commands.argument("dono", StringArgumentType.word()).executes(c -> {
                    carregar(c.getSource().getServer());
                    ReinoJogador r = achar(StringArgumentType.getString(c, "dono"));
                    if (r == null) { c.getSource().sendFailure(Component.literal("Não achei esse reino.")); return 0; }
                    ServerLevel n = Terra.mundo(c.getSource().getServer());
                    if (n != null) {
                        for (ServerPlayer p : new ArrayList<>(n.players())) if (noHex(Hex.em(p.getX(), p.getZ())) == r && Terra.dentro(p)) Terra.sair(p);
                        limparLetreiros(n, r);
                        tirarMoradores(n, r.dono);
                        for (Estrutura e : r.estruturas) if (e.tipo != Tipo.MURALHA) apagarArea(n, e);
                        // muralha: apaga em todos os raios possíveis (do Castelo 1 ao 15), porque um raio antigo
                        // podia ficar de pé e aparecer no próximo reino do mesmo hexágono (06/12)
                        for (int raio = Balanco.lote(1) / 2 - 5; raio <= Balanco.lote(15) / 2 - 3; raio++) Modelos.apagarMuralha(n, r.cx(), r.cz(), raio);
                        borda(n, r, r.loteMarcado, false);
                    }
                    LETREIROS.remove(r.dono); TEXTOS.remove(r.dono);
                    soltarPontos(r.dono);
                    REINOS.remove(r.dono);
                    gravar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Reino " + r.nome + " apagado. As decorações do terreno ficaram no lugar."), true);
                    return 1;
                })))));
    }

    /** /reino grito, cura e guarda: as habilidades de comando do dono, durante uma batalha. */
    private static int comando(CommandSourceStack src, int qual) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ReinoJogador r = de(p);
        if (r == null) { aviso(p, "Você ainda não tem um reino.", false); return 0; }
        ordemTecla(p, r, qual);
        return 1;
    }

    /**
     * Ordem dada por tecla própria ou por comando digitado, do chão ou de cima. 0 Grito de Guerra, 1 Cura do Campo,
     * 2 Guarda Real (habilidades de comando); 3 reunir as tropas onde o dono olha, 4 defender o Castelo, 5 atacar à vontade
     * e 6 seguir o dono (ordens às tropas da casa, só quando o próprio reino está em batalha).
     */
    private static void ordemTecla(ServerPlayer p, ReinoJogador r, int qual) {
        if (qual >= 0 && qual <= 2) {
            String res = Invasao.habilidade(p, qual, r.nivelCastelo());
            if (res != null) p.displayClientMessage(Component.literal(res).withStyle(res.startsWith("✦") ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
            return;
        }
        if (qual < 3 || qual > 6) return;
        if (!Invasao.lutando(r.dono) || !noReino(p, r)) { p.displayClientMessage(Component.literal("As ordens às tropas valem quando o seu reino está em batalha e você está nele.").withStyle(ChatFormatting.GRAY), true); return; }
        if (qual == 3) {
            net.minecraft.world.phys.HitResult alvo = p.pick(160, 1f, false);
            double x = alvo.getLocation().x, z = alvo.getLocation().z;
            if (alvo.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK || !r.noLote((int) Math.floor(x), (int) Math.floor(z))) { p.displayClientMessage(Component.literal("Olhe para um ponto do chão do seu reino.").withStyle(ChatFormatting.GRAY), true); return; }
            Invasao.ordenar(r.dono, 1, x, z);
            ((ServerLevel) p.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, x, Terra.CHAO + 1.5, z, 30, 1.2, 0.6, 1.2, 0);
            p.displayClientMessage(Component.literal("⚑ Tropas: reunir no ponto marcado.").withStyle(ChatFormatting.GOLD), true);
        } else if (qual == 4) { Invasao.ordenar(r.dono, 2, 0, 0); p.displayClientMessage(Component.literal("⚑ Tropas: defender o Castelo.").withStyle(ChatFormatting.GOLD), true); }
        else if (qual == 6) { Invasao.ordenar(r.dono, 3, 0, 0); p.displayClientMessage(Component.literal("⚑ Tropas: seguir você. Elas atravessam o portão junto quando estão perto.").withStyle(ChatFormatting.GOLD), true); }
        else { Invasao.ordenar(r.dono, 0, 0, 0); p.displayClientMessage(Component.literal("⚑ Tropas: atacar à vontade.").withStyle(ChatFormatting.GOLD), true); }
    }

    /** Reino de treino, sem dono de verdade, para testar a guerra sem precisar de outro jogador. */
    private static int boneco(CommandSourceStack src) {
        carregar(src.getServer());
        UUID id = UUID.nameUUIDFromBytes("frx-reino-de-treino".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        ReinoJogador r = REINOS.get(id);
        if (r == null) {
            int livre = -1;
            for (Hex.Casa c : Hex.REINOS) if (noHex(c) == null) { livre = c.indice(); break; }
            if (livre < 0) { src.sendFailure(Component.literal("Não há hexágono livre.")); return 0; }
            long agora = System.currentTimeMillis();
            r = new ReinoJogador();
            r.dono = id; r.nick = "Treino"; r.nome = "Reino de Treino"; r.cor = 14; r.casa = livre;
            r.criado = agora; r.ultimoAcesso = agora; r.calculado = agora;
            pronta(r, Tipo.CASTELO, 0, 0); pronta(r, Tipo.ARMAZEM, -22, 6); pronta(r, Tipo.CASA, 22, 6);
            pronta(r, Tipo.QUARTEL, -22, -18); pronta(r, Tipo.ACAMPAMENTO, 22, -18); pronta(r, Tipo.TORRE, -12, 20); pronta(r, Tipo.TORRE, 12, 20); pronta(r, Tipo.MURALHA, 0, 0);
            for (Estrutura e : r.estruturas) { e.nivel = 3; e.visual = -1; }
            REINOS.put(id, r);
        }
        r.ultimoAcesso = System.currentTimeMillis();
        r.escudoAte = 0;
        r.portoesQuebrados = 0;
        for (int i = 0; i < 4; i++) r.rec[i] = 5000;
        r.tropas[0] = 5; r.tropas[1] = 3; r.tropas[2] = 0;
        gravar(src.getServer());
        final ReinoJogador f = r;
        src.sendSuccess(() -> Component.literal("Reino de Treino pronto no hexágono " + f.casa + " (Castelo 3, muralha, 2 torres, 5 guerreiros e 3 arqueiros, 5 mil de cada recurso). Abra a guerra com /frx reinos guerra abrir e ataque pelo Mapa ou /reino atacar Treino. Para tirar: /frx reinos apagar Treino."), false);
        return 1;
    }

    private static int invadir(CommandSourceStack src, int forca) {
        ReinoJogador r = meu(src);
        ServerLevel n = Terra.mundo(src.getServer());
        if (r == null || n == null) return 0;
        String trava = Invasao.iniciar(n, r, forca, false, false);
        if (trava != null) { src.sendFailure(Component.literal(trava)); return 0; }
        src.sendSuccess(() -> Component.literal("Invasão de força " + forca + " chamada no reino de " + r.nome + " (sem prêmio). Precisa de alguém dentro do reino."), false);
        return 1;
    }

    private static void apagarArea(ServerLevel n, Estrutura e) {
        int raio = e.raio();
        BlockState ar = Blocks.AIR.defaultBlockState(), grama = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int x = e.x - raio; x <= e.x + raio; x++) for (int z = e.z - raio; z <= e.z + raio; z++) {
            for (int y = Terra.CHAO + 1 + Modelos.ALTURA_MAX; y > Terra.CHAO; y--) { BlockPos b = new BlockPos(x, y, z); if (!n.getBlockState(b).isAir()) n.setBlock(b, ar, 2 | 16); }
            n.setBlock(new BlockPos(x, Terra.CHAO, z), grama, 2 | 16);
        }
    }

    /** O reino do admin que rodou o comando, ou o reino onde ele está pisando. */
    private static ReinoJogador meu(CommandSourceStack src) {
        carregar(src.getServer());
        ServerPlayer p = src.getPlayer();
        ReinoJogador r = null;
        if (p != null) {
            if (Terra.aqui(p.level())) r = noHex(Hex.em(p.getX(), p.getZ()));
            if (r == null) r = REINOS.get(p.getUUID());
        }
        if (r == null) src.sendFailure(Component.literal("Você não tem reino e não está dentro de um."));
        return r;
    }

    /** A Guerra dos Reinos já está aberta a todos os jogadores? */
    public static boolean abertaATodos(MinecraftServer s) { carregar(s); return aberto; }

    public static void abrirParaTodos(MinecraftServer s, boolean sim) {
        carregar(s);
        aberto = sim;
        Path a = Terra.pasta(s).resolve("aberto.txt");
        try {
            Files.createDirectories(a.getParent());
            if (sim) Files.writeString(a, "A Guerra dos Reinos está aberta a todos os jogadores. Apague este arquivo (ou /frx reinos fechar) para deixar só para admin.\n");
            else Files.deleteIfExists(a);
        } catch (Exception e) { FrxWorld.LOG.error("Guerra dos Reinos: não mexi em aberto.txt", e); }
    }
}
