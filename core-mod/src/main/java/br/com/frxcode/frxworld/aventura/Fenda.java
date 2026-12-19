package br.com.frxcode.frxworld.aventura;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.blocos.Blocos;
import br.com.frxcode.frxworld.blocos.ItemChaveFenda;
import br.com.frxcode.frxworld.progressao.ConfigJogo;
import br.com.frxcode.frxworld.progressao.Sistema;
import br.com.frxcode.frxworld.progressao.Zonas;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Fenda: a masmorra de um portal com rank (reinos/Portais). Fica na dimensão própria frxworld:fenda, uma caverna de
 * outro mundo com bioma, névoa, luz e música do tema (FendaGerador), gerada na hora em que o portal abre.
 *
 * Exploração: a masmorra tem 10 etapas (12 no vermelho): 9 câmaras (11) ligadas por túneis fechados por Selos e a arena.
 * Cada etapa é mais difícil que a anterior: monstros de nível mais alto, em maior número e mais vezes da lista forte. A chave de cada selo sai da
 * câmara de antes (guardião, altar com sino e ondas, ou baú atrás de uma parede rachada). A última câmara é a arena do
 * chefão; vencer fecha o portal e paga o grupo.
 *
 * Portal azul: dá para sair pelo portal da entrada (ou /portal sair) e voltar enquanto a fenda durar; o progresso fica.
 * Portal vermelho: mais difícil e paga em dobro, mas não tem saída; só se sai vencendo o chefão ou caindo, e quem sai
 * não volta. Quem cai é levado para fora antes de morrer: a lápide fica junto ao portal, no mundo normal.
 */
public class Fenda {
    public static final ResourceKey<Level> MUNDO = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(FrxWorld.MOD_ID, "fenda"));
    static final String TAG = "frx_fenda";
    private static final int VAGAS = 4, PASSO = 2048, Y = 100, POR_TICK = 6000;
    private static final long TEMPO_AZUL_MS = 75 * 60_000L, TEMPO_VERMELHO_MS = 60 * 60_000L, FECHA_DEPOIS_MS = 60_000L;
    /** Área antiga das dungeons de portal no mundo normal (salas no céu): ninguém deve ficar lá. */
    private static final int X0 = 24000, Z0 = 24128, PASSO_ANTIGO = 64, VAGAS_ANTIGAS = 6;
    private static final String[] ROMANOS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"};

    static final class Inst {
        final long id = ThreadLocalRandom.current().nextLong() & Long.MAX_VALUE;
        final int vaga, rank, nivelMinimo;
        /** Nível da fenda: a média de quem já entrou, menos 2, nunca abaixo do mínimo do rank do portal. */
        int nivel;
        final Map<UUID, Integer> niveis = new HashMap<>();
        final boolean vermelho;
        final BlockPos saida;
        FendaGerador.Plano plano;
        boolean pronto, falhou;
        LongArrayList limpar = new LongArrayList(), colocar;
        int cursorLimpar, cursorColocar;
        final long criada = System.currentTimeMillis();
        long limite;
        final Set<UUID> membros = new HashSet<>(), entraram = new HashSet<>(), caidos = new HashSet<>();
        final Map<UUID, Long> chegou = new HashMap<>();
        boolean[] desperta, chaveSaiu, seloAberto;
        /** Desafios novos, por câmara. Relógio: a hora certa e a de agora (3 ponteiros). Braseiros: quando cada um foi aceso (0 = apagado). */
        int[][] relSol, relAgora;
        long[][] fogo;
        /** Ritual: segundos já cumpridos no círculo e quantas levas de monstros já vieram. */
        double[] ritual;
        int[] ritualLevas;
        /** Espectro: quem é e quantos golpes já levou. */
        UUID[] espectro;
        int[] espectroGolpes;
        int[] onda;
        final Map<Integer, Set<UUID>> ondaVivos = new HashMap<>();
        UUID chefe;
        boolean chefeSaiu, chefeMorto;
        long fechaEm;
        /** Quando o chefão nasceu e com quanta vida: vai para o log na vitória, para medir se ele dura o bastante. */
        long chefeNasceu;
        double chefeVida;
        ServerBossEvent barra;
        Inst(int vaga, int rank, int nivel, boolean vermelho, BlockPos saida) {
            this.vaga = vaga; this.rank = rank; this.nivel = nivel; this.nivelMinimo = nivel; this.vermelho = vermelho; this.saida = saida;
            this.limite = criada + (vermelho ? TEMPO_VERMELHO_MS : TEMPO_AZUL_MS);
        }
        BlockPos origem() { return new BlockPos(vaga * PASSO, Y, 0); }
        String tag() { return TAG + "_" + Long.toHexString(id); }
        String nome() { return "Fenda " + (vermelho ? "Vermelha" : "Azul") + " · Rank " + ConfigJogo.nomeRank(rank); }
    }

    private static final Map<Integer, Inst> insts = new HashMap<>();

    /** Quantos aventureiros cabem na fenda de um portal, por rank (F a S). */
    private static final int[] LOTACAO = {2, 3, 3, 4, 4, 5, 6};
    public static int lotacao(int rank) { return LOTACAO[Math.max(0, Math.min(LOTACAO.length - 1, rank))]; }

    static boolean naZona(int x, int z) {
        return x >= X0 - 48 && x <= X0 + VAGAS_ANTIGAS * PASSO_ANTIGO + 48 && z >= Z0 - 48 && z <= Z0 + 48;
    }

    private static Inst de(Player p) {
        for (Inst i : insts.values()) if (i.membros.contains(p.getUUID())) return i;
        return null;
    }

    private static Inst daVaga(double x) {
        int v = (int) Math.round(x / PASSO);
        return insts.get(v);
    }

    private static Inst doPortal(BlockPos portal) {
        for (Inst i : insts.values()) if (i.saida.equals(portal)) return i;
        return null;
    }

    public static boolean naFenda(Level l) { return l != null && l.dimension() == MUNDO; }

    /** Está numa fenda (ou na área antiga delas)? (o X1 não chama, o voo não funciona) */
    public static boolean dentro(Player p) {
        return de(p) != null || naFenda(p.level()) || (p.level().dimension() == Level.OVERWORLD && naZona(p.getBlockX(), p.getBlockZ()));
    }

    /** Há gente lá dentro da fenda deste portal? (segura o portal aberto) */
    public static boolean emAndamento(BlockPos portal) {
        Inst i = doPortal(portal);
        return i != null && !i.membros.isEmpty();
    }

    private static ServerLevel mundo(MinecraftServer s) { return s.getLevel(MUNDO); }

    private static List<ServerPlayer> membros(MinecraftServer s, Inst i) {
        List<ServerPlayer> l = new ArrayList<>();
        for (UUID u : i.membros) { ServerPlayer p = s.getPlayerList().getPlayer(u); if (p != null) l.add(p); }
        return l;
    }

    /** De quem é a criatura (bicho domado ou lacaio de mod com dono, como o Ghouling do cajado de osso), ou null. */
    public static UUID donoDe(Entity e) {
        UUID montaria = br.com.frxcode.frxworld.criaturas.CavalosMortos.donoMontaria(e);   // montaria de monstro com dono (Felsteed)
        if (montaria != null) return montaria;
        if (!(e instanceof net.minecraft.world.entity.LivingEntity v) || e instanceof Player || e.getTags().contains(br.com.frxcode.frxworld.habilidades.Habilidades.TAG_INVOCADO)) return null;
        if (e instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame()) return t.getOwnerUUID();
        return br.com.frxcode.frxworld.habilidades.Habilidades.donoPorMetodo(v);
    }

    /** As criaturas do jogador (domadas ou de cajado) a até 48 blocos dele, no mundo em que ele está agora. Chame antes de teleportá-lo. */
    public static List<Entity> criaturasDe(ServerPlayer p) {
        return p.level().getEntities(p, p.getBoundingBox().inflate(48, 24, 48), x -> p.getUUID().equals(donoDe(x)));
    }

    /** Leva as criaturas para junto do dono, em outro mundo ou no mesmo. Elas continuam as mesmas (cajado e coleira seguem valendo). */
    public static void levar(List<Entity> criaturas, ServerLevel destino, double x, double y, double z) {
        for (Entity e : criaturas) {
            try { e.stopRiding(); e.teleportTo(destino, x + 1.2, y + 0.2, z + 1.2, java.util.Set.of(), e.getYRot(), 0); }
            catch (Exception ex) { FrxWorld.LOG.warn("Não consegui levar a criatura {} com o dono: {}", e.getName().getString(), ex.toString()); }
        }
    }

    /** Leva uma criatura com dono para fora da fenda, ao lado do portal. Ela continua a mesma (o cajado ou a coleira seguem valendo). */
    private static boolean resgatar(Entity e, BlockPos saida) {
        try {
            MinecraftServer s = e.getServer();
            if (s == null || donoDe(e) == null) return false;
            e.stopRiding();
            return e.teleportTo(s.overworld(), saida.getX() + 2.5, saida.getY() + 0.2, saida.getZ() + 3.5, java.util.Set.of(), e.getYRot(), 0);
        } catch (Exception ex) { FrxWorld.LOG.warn("Fenda: não consegui tirar a criatura {} da fenda: {}", e.getName().getString(), ex.toString()); return false; }
    }

    private static void fora(ServerPlayer p, BlockPos saida) {
        // as criaturas do jogador (domadas ou de cajado) saem com ele: se ficassem, sumiriam quando a fenda fecha
        if (naFenda(p.level())) for (Entity e : p.level().getEntities(p, p.getBoundingBox().inflate(64, 32, 64), x -> p.getUUID().equals(donoDe(x)))) resgatar(e, saida);
        p.teleportTo(p.server.overworld(), saida.getX() + 1.5, saida.getY() + 0.2, saida.getZ() + 3.5, p.getYRot(), 0);
        p.fallDistance = 0;
    }

    private static void avisarTodos(MinecraftServer s, Inst i, Component c) {
        for (ServerPlayer p : membros(s, i)) p.sendSystemMessage(c);
    }

    // ------------------------------------------------------------------ montar

    private static Path arquivoVaga(MinecraftServer s, int vaga) { return s.getWorldPath(LevelResource.ROOT).resolve("frx_fenda").resolve("vaga" + vaga + ".bin"); }

    private static LongArrayList lerVaga(MinecraftServer s, int vaga) {
        LongArrayList l = new LongArrayList();
        Path a = arquivoVaga(s, vaga);
        if (!Files.exists(a)) return l;
        try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new java.util.zip.GZIPInputStream(Files.newInputStream(a))))) {
            int n = in.readInt();
            for (int k = 0; k < n; k++) l.add(in.readLong());
        } catch (Exception e) { FrxWorld.LOG.warn("Fenda: não li {}: {}", a, e.toString()); }
        return l;
    }

    private static void gravarVaga(MinecraftServer s, int vaga, LongArrayList l) {
        try {
            Path a = arquivoVaga(s, vaga);
            Files.createDirectories(a.getParent());
            try (DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(new java.util.zip.GZIPOutputStream(Files.newOutputStream(a))))) {
                out.writeInt(l.size());
                for (int k = 0; k < l.size(); k++) out.writeLong(l.getLong(k));
            }
        } catch (Exception e) { FrxWorld.LOG.warn("Fenda: não gravei a vaga {}: {}", vaga, e.toString()); }
    }

    /** O portal abriu: escolhe uma vaga e começa a gerar a fenda (o cálculo roda fora da thread do servidor). */
    public static void preparar(MinecraftServer s, BlockPos portal, int rank, int nivel, boolean vermelho) {
        if (mundo(s) == null) { FrxWorld.LOG.error("Fenda: a dimensão frxworld:fenda não existe"); return; }
        Inst velha = doPortal(portal);
        if (velha != null && !velha.falhou) return;
        if (velha != null) encerrar(s, velha, true);
        int vaga = -1;
        for (int v = 1; v <= VAGAS; v++) if (!insts.containsKey(v)) { vaga = v; break; }
        if (vaga < 0) { FrxWorld.LOG.warn("Fenda: sem vaga livre"); return; }
        Inst i = new Inst(vaga, rank, nivel, vermelho, portal.immutable());
        insts.put(vaga, i);
        i.limpar = lerVaga(s, vaga);
        limparEntidades(s, i);
        BlockPos origem = i.origem();
        long t0 = System.currentTimeMillis();
        CompletableFuture.supplyAsync(() -> {
            long semente = i.id;
            FendaGerador.Plano melhor = null;
            for (int tentativa = 0; tentativa < 6; tentativa++) {
                FendaGerador.Plano pl = FendaGerador.gerar(semente + tentativa * 7919L, rank, vermelho, origem);
                String erro = FendaGerador.conferir(pl);
                if (erro.isEmpty()) return pl;
                FrxWorld.LOG.warn("Fenda: plano descartado ({}), gerando outro", erro);
                if (melhor == null) melhor = pl;
            }
            return melhor;
        }, Util.backgroundExecutor()).whenComplete((pl, erro) -> s.execute(() -> {
            if (insts.get(i.vaga) != i) return;
            if (pl == null) { FrxWorld.LOG.error("Fenda: não consegui gerar", erro); i.falhou = true; return; }
            i.plano = pl;
            i.colocar = new LongArrayList(pl.blocos.keySet());
            // a vaga guarda tudo o que foi posto, para limpar quando for usada de novo
            LongArrayList todos = new LongArrayList(i.colocar);
            for (BlockPos b : pl.baus) todos.add(b.asLong());
            for (FendaGerador.Camara c : pl.camaras) if (c.bauChave != null) todos.add(c.bauChave.asLong());
            gravarVaga(s, i.vaga, todos);
            int n = pl.camaras.size();
            i.desperta = new boolean[n]; i.chaveSaiu = new boolean[n]; i.seloAberto = new boolean[n]; i.onda = new int[n];
            i.relSol = new int[n][]; i.relAgora = new int[n][]; i.fogo = new long[n][]; i.ritual = new double[n]; i.ritualLevas = new int[n]; i.espectro = new UUID[n]; i.espectroGolpes = new int[n];
            FrxWorld.LOG.info("Fenda {} (vaga {}): {} · {} câmaras · {} blocos · calculada em {} ms", i.nome(), i.vaga, pl.tema.nome(), n,
                    pl.blocos.size(), System.currentTimeMillis() - t0);
        }));
    }

    private static void limparEntidades(MinecraftServer s, Inst i) {
        ServerLevel n = mundo(s);
        if (n == null) return;
        AABB caixa = new AABB(i.origem()).inflate(400, 120, 400);
        for (Entity e : n.getEntities((Entity) null, caixa, e -> !(e instanceof Player))) e.discard();
    }

    /** Coloca os blocos aos poucos (alguns milhares por tick); no fim, baús, chave escondida, bioma e placas. */
    private static void construir(MinecraftServer s, Inst i) {
        ServerLevel n = mundo(s);
        int feitos = 0;
        BlockState ar = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        while (i.cursorLimpar < i.limpar.size() && feitos < POR_TICK) {
            m.set(i.limpar.getLong(i.cursorLimpar++));
            if (!n.getBlockState(m).isAir()) n.setBlock(m, ar, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            feitos++;
        }
        while (i.cursorColocar < i.colocar.size() && feitos < POR_TICK) {
            long k = i.colocar.getLong(i.cursorColocar++);
            m.set(k);
            n.setBlock(m, i.plano.blocos.get(k), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            feitos++;
        }
        if (i.cursorColocar < i.colocar.size()) return;
        FendaGerador.Plano pl = i.plano;
        net.minecraft.util.RandomSource rnd = n.random;
        for (BlockPos b : pl.baus) br.com.frxcode.frxworld.reinos.Masmorras.porBau(n, b, br.com.frxcode.frxworld.reinos.Masmorras.TABELA, rnd);
        for (FendaGerador.Camara c : pl.camaras) {
            if (c.bauChave == null) continue;
            n.setBlock(c.bauChave, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(rnd)), 3);
            if (n.getBlockEntity(c.bauChave) instanceof ChestBlockEntity bau) {
                bau.setItem(13, ItemChaveFenda.criar(i.id, c.indice, pl.tema.nome()));
                bau.setItem(rnd.nextInt(9), new ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE));
                bau.setChanged();
            }
        }
        bioma(n, i);
        for (FendaGerador.Selo sl : pl.selos) placa(s, n, i, sl);
        i.pronto = true;
        i.colocar = null; i.limpar = null;
        FrxWorld.LOG.info("Fenda {} pronta em {} s", i.nome(), (System.currentTimeMillis() - i.criada) / 1000);
    }

    /** Troca o bioma de todos os chunks da fenda pelo do tema (névoa, partículas e música). */
    private static void bioma(ServerLevel n, Inst i) {
        try {
            Holder<Biome> h = n.registryAccess().registryOrThrow(Registries.BIOME)
                    .getHolderOrThrow(ResourceKey.create(Registries.BIOME, new ResourceLocation(i.plano.tema.bioma())));
            LongOpenHashSet chunks = new LongOpenHashSet();
            for (long k : i.plano.blocos.keySet()) chunks.add(net.minecraft.world.level.ChunkPos.asLong(BlockPos.getX(k) >> 4, BlockPos.getZ(k) >> 4));
            var amostra = n.getChunkSource().randomState().sampler();
            for (long c : chunks) {
                LevelChunk ch = n.getChunk(net.minecraft.world.level.ChunkPos.getX(c), net.minecraft.world.level.ChunkPos.getZ(c));
                ch.fillBiomesFromNoise((x, y, z, sampler) -> h, amostra);
                ch.setUnsaved(true);
            }
        } catch (Exception e) { FrxWorld.LOG.warn("Fenda: não troquei o bioma: {}", e.toString()); }
    }

    private static void comando(MinecraftServer s, ServerLevel n, String cmd) {
        try {
            CommandSourceStack src = s.createCommandSourceStack().withLevel(n).withSuppressedOutput().withPermission(4);
            s.getCommands().performPrefixedCommand(src, cmd);
        } catch (Exception e) { FrxWorld.LOG.warn("Fenda: comando falhou: {}", e.toString()); }
    }

    private static void placa(MinecraftServer s, ServerLevel n, Inst i, FendaGerador.Selo sl) {
        String r = ROMANOS[Math.min(ROMANOS.length - 1, sl.indice)];
        String texto = "[{\"text\":\"🔒 Selo " + r + "\\\\n\",\"color\":\"aqua\",\"bold\":true},{\"text\":\"Use a Chave do Selo " + r + "\\\\nna pedra do meio\",\"color\":\"gray\",\"bold\":false}]";
        comando(s, n, "summon minecraft:text_display " + (sl.placa.getX() + 0.5) + " " + sl.placa.getY() + " " + (sl.placa.getZ() + 0.5)
                + " {billboard:\"center\",see_through:0b,background:1610612736,text:'" + texto + "',Tags:[\"" + TAG + "\",\"" + i.tag() + "\",\"" + i.tag() + "_selo" + sl.indice + "\"]}");
    }

    // ------------------------------------------------------------------ entrar e sair

    /** Atravessar o portal no mundo normal. Devolve true se entrou. */
    public static boolean entrar(ServerPlayer p, int rank, int nivel, BlockPos portal, boolean vermelho) {
        if (de(p) != null) return false;
        MinecraftServer s = p.server;
        ServerLevel n = mundo(s);
        if (n == null) { p.displayClientMessage(Component.literal("A fenda não existe neste servidor.").withStyle(ChatFormatting.RED), true); return false; }
        Inst inst = doPortal(portal);
        if (inst == null || inst.falhou) {
            preparar(s, portal, rank, nivel, vermelho);
            p.displayClientMessage(Component.literal("◈ A fenda está se formando... espere alguns segundos.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return false;
        }
        if (!inst.pronto) {
            int pct = inst.colocar == null ? 0 : (int) (100L * inst.cursorColocar / Math.max(1, inst.colocar.size()));
            p.displayClientMessage(Component.literal("◈ A fenda está se formando... " + pct + "%").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return false;
        }
        if (inst.vermelho && inst.caidos.contains(p.getUUID())) {
            p.displayClientMessage(Component.literal("A fenda vermelha não deixa voltar quem já saiu dela.").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (inst.fechaEm > 0) { p.displayClientMessage(Component.literal("O chefão já caiu: esta fenda está se fechando.").withStyle(ChatFormatting.GRAY), true); return false; }
        if (!inst.entraram.contains(p.getUUID()) && inst.entraram.size() >= lotacao(inst.rank)) {
            p.displayClientMessage(Component.literal("A fenda está lotada: Rank " + ConfigJogo.nomeRank(inst.rank) + " aceita no máximo "
                    + lotacao(inst.rank) + " aventureiros.").withStyle(ChatFormatting.RED), true);
            return false;
        }
        boolean primeira = inst.entraram.add(p.getUUID());
        if (primeira && br.com.frxcode.frxworld.progressao.Progressao.temDados(p)) {
            inst.niveis.put(p.getUUID(), br.com.frxcode.frxworld.progressao.Progressao.dados(p).nivel());
            double soma = 0;
            for (int nv : inst.niveis.values()) soma += nv;
            inst.nivel = Math.max(inst.nivelMinimo, (int) Math.round(soma / inst.niveis.size()) - 2);
        }
        inst.membros.add(p.getUUID());
        inst.chegou.put(p.getUUID(), System.currentTimeMillis());
        BlockPos c = inst.plano.chegada;
        p.teleportTo(n, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
        p.fallDistance = 0;
        n.playSound(null, c, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.35f, 1.3f);
        long min = Math.max(0, (inst.limite - System.currentTimeMillis()) / 60_000);
        if (primeira) {
            Sistema.avisar(p, inst.nome() + " · " + inst.plano.tema.nome() + " · Nv " + inst.nivel,
                    "Explore as câmaras e ache a chave de cada Selo: cada câmara guarda a sua de um jeito: um guardião, um sino que chama ondas, uma parede rachada, um relógio para acertar, braseiros para acender, um ritual no altar ou um espectro que foge com ela. O chefão espera na última câmara. "
                            + (inst.vermelho ? "PORTAL VERMELHO: não há saída. Só se sai vencendo o chefão ou caindo, e quem sai não volta."
                            : "O portal da entrada leva de volta (ou /portal sair) e vocês podem voltar enquanto a fenda durar.")
                            + " Restam " + min + " minutos.", inst.vermelho ? Sistema.VERMELHO : Sistema.ROXO);
        } else p.displayClientMessage(Component.literal("◈ De volta à fenda · restam " + min + " minutos").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    private static void sair(ServerPlayer p, Inst i, boolean desistiu) {
        i.membros.remove(p.getUUID());
        if (i.barra != null) i.barra.removePlayer(p);
        if (i.vermelho && desistiu) i.caidos.add(p.getUUID());
        fora(p, i.saida);
    }

    // ------------------------------------------------------------------ jogo

    private static double raridade(Inst i) { return i.vermelho ? 1.4 : 1.0; }

    /** Níveis a mais dos monstros na câmara de índice {@code etapa}: de +0 na primeira até +6 na última antes da arena. */
    static int bonusEtapa(Inst i, int etapa) {
        int ultima = Math.max(1, i.plano.camaras.size() - 2);
        return (int) Math.round(6.0 * Math.min(etapa, ultima) / ultima);
    }

    private static void forte(Mob m, double vida, double dano) {
        var v = m.getAttribute(Attributes.MAX_HEALTH);
        if (v != null && vida > 1) v.addPermanentModifier(new AttributeModifier(UUID.randomUUID(), "FRX fenda vida", vida - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        var d = m.getAttribute(Attributes.ATTACK_DAMAGE);
        if (d != null && dano > 1) d.addPermanentModifier(new AttributeModifier(UUID.randomUUID(), "FRX fenda dano", dano - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        m.setHealth(m.getMaxHealth());
    }

    private static Mob criarMonstro(ServerLevel n, Inst i, BlockPos onde, boolean forteDoTema, int etapa) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        FendaGerador.Tema t = i.plano.tema;
        Criaturas.Def cria = forteDoTema ? null : Criaturas.sortearMonstro("portal", i.rank);
        String[] lista = forteDoTema || (i.rank >= 4 && rnd.nextInt(3) == 0) || (i.vermelho && rnd.nextInt(4) == 0) || rnd.nextInt(100) < etapa * 6 ? t.fortes() : t.monstros();
        EntityType<?> tipo = ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(cria != null ? cria.entidade() : lista[rnd.nextInt(lista.length)]));
        Entity e = tipo == null ? null : tipo.create(n);
        if (!(e instanceof Mob m)) return null;
        m.moveTo(onde.getX() + 0.5, onde.getY(), onde.getZ() + 0.5, rnd.nextFloat() * 360f, 0);
        m.finalizeSpawn(n, n.getCurrentDifficultyAt(onde), MobSpawnType.EVENT, null, null);
        Zonas.aplicarNivel(m, i.nivel + bonusEtapa(i, etapa));
        if (cria != null) Criaturas.aplicar(m, cria);
        if (i.vermelho) forte(m, 1.5, 1.3);
        m.setPersistenceRequired();
        m.addTag(TAG);
        m.addTag(i.tag());
        return m;
    }

    private static void colocar(ServerLevel n, Mob m, List<ServerPlayer> gente) {
        n.addFreshEntity(m);
        if (!gente.isEmpty()) m.setTarget(gente.get(ThreadLocalRandom.current().nextInt(gente.size())));
        n.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1, m.getZ(), 12, 0.3, 0.6, 0.3, 0.2);
    }

    private static void despertar(MinecraftServer s, ServerLevel n, Inst i, FendaGerador.Camara cm) {
        i.desperta[cm.indice] = true;
        List<ServerPlayer> gente = membros(s, i);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        String r = ROMANOS[Math.min(ROMANOS.length - 1, cm.indice)];
        String titulo = "Etapa " + (cm.indice + 1) + " de " + i.plano.camaras.size() + (cm.desafio == FendaGerador.Desafio.CHEFE ? " · Arena do chefão" : "");
        String dica = switch (cm.desafio) {
            case GUARDIAO -> "Um guardião carrega a Chave do Selo " + r + ". Derrote-o.";
            case ALTAR -> "Há um altar com um sino. Toque o sino e vença as três ondas para ganhar a Chave do Selo " + r + ".";
            case ESCONDIDA -> "A Chave do Selo " + r + " está escondida. Procure uma parede rachada: algo brilha atrás dela.";
            case RELOGIO -> "Um relógio de três ponteiros guarda a Chave do Selo " + r + ". A hora certa está numa inscrição, em algum canto desta câmara.";
            case BRASEIROS -> "Acenda todos os braseiros ao mesmo tempo: cada um apaga em " + vidaFogoMs() / 1000 + " segundos. A Chave do Selo " + r + " aparece no altar.";
            case RITUAL -> "Fique dentro do círculo do altar por " + ritualS() + " segundos. Os monstros vão tentar tirar você de lá.";
            case ESPECTRO -> "Um espectro fugiu com a Chave do Selo " + r + ". Acerte " + golpesNoEspectro() + " golpes nele.";
            case CHEFE -> "Prepare-se...";
        };
        for (ServerPlayer p : gente) Sistema.avisar(p, titulo, dica, cm.desafio == FendaGerador.Desafio.CHEFE ? Sistema.VERMELHO : Sistema.ROXO);
        if (cm.desafio == FendaGerador.Desafio.CHEFE || cm.chao.isEmpty()) return;
        int qtd = (int) Math.min(22, (3 + i.rank + 2 * gente.size() + cm.indice / 2) * raridade(i));
        for (int k = 0; k < qtd; k++) {
            Mob m = criarMonstro(n, i, cm.chao.get(rnd.nextInt(cm.chao.size())), false, cm.indice);
            if (m != null) colocar(n, m, List.of());
        }
        prepararDesafio(s, n, i, cm);
        if (cm.desafio == FendaGerador.Desafio.GUARDIAO) {
            BlockPos lugar = cm.chao.get(rnd.nextInt(cm.chao.size()));
            Mob g = criarMonstro(n, i, lugar, true, cm.indice);
            if (g != null) {
                Zonas.aplicarNivel(g, i.nivel + 3 + bonusEtapa(i, cm.indice));
                forte(g, 3.0, 1.4);
                g.getPersistentData().putString("frx_rank", br.com.frxcode.frxworld.progressao.Ranks.ELITE);
                g.getPersistentData().putInt("frx_fenda_chave", cm.indice);
                g.getPersistentData().putLong("frx_fenda_inst", i.id);
                g.setCustomName(Component.literal("Guardião do Selo " + r).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                g.setCustomNameVisible(true);
                g.addEffect(new MobEffectInstance(MobEffects.GLOWING, Integer.MAX_VALUE, 0, false, false));
                colocar(n, g, List.of());
            }
        }
    }

    /**
     * Chefões da arena: chefes de outros mods que quase ninguém enfrentou no servidor (estatística de abates de 28/11),
     * pelo rank do portal. Os gigantes e os que dependem de água ou de céu aberto ficaram de fora.
     * Os 3 últimos que saíram não repetem. Se nenhum existir no servidor, vale o chefão de fábrica (Chefes).
     */
    private static final String[][] CHEFES_DE_MOD = {
            {"born_in_chaos_v1:lifestealer", "born_in_chaos_v1:missioner", "born_in_chaos_v1:sir_pumpkinhead_without_horse", "born_in_chaos_v1:dire_hound_leader",
                    "friendsandfoes:wildfire", "meetyourfight:bellringer"},
            {"twilightforest:minoshroom", "stalwart_dungeons:shelterer", "stalwart_dungeons:nether_keeper", "undergarden:forgotten_guardian",
                    "unusualend:endstone_golem", "mutantmonsters:mutant_enderman", "aquamirae:captain_cornelia",
                    "block_factorys_bosses:yeti", "block_factorys_bosses:underworld_knight", "meetyourfight:dame_fortuna",
                    "soulsweapons:night_shade", "soulsweapons:accursed_lord_boss", "lost_aether_content:aerwhale_king"},
            {"mowziesmobs:frostmaw", "twilightforest:snow_queen", "graveyard:lich", "cataclysm:ender_guardian", "cataclysm:the_harbinger", "cataclysm:netherite_monstrosity",
                    "bosses_of_mass_destruction:obsidilith", "meetyourfight:rosalyne", "crazysnakes:ender_reaper", "soulsweapons:returning_knight", "soulsweapons:moonknight", "soulsweapons:chaos_monarch"},
    };
    private static final java.util.ArrayDeque<String> CHEFES_RECENTES = new java.util.ArrayDeque<>();

    private static Mob chefeDeMod(ServerLevel n, Inst i, FendaGerador.Camara arena, int jogadores) {
        int grupo = i.rank <= 1 ? 0 : i.rank <= 3 ? 1 : 2;
        List<String> opcoes = new ArrayList<>();
        for (String id : CHEFES_DE_MOD[grupo]) if (ForgeRegistries.ENTITY_TYPES.containsKey(ResourceLocation.tryParse(id))) opcoes.add(id);
        if (opcoes.isEmpty()) return null;
        List<String> novos = new ArrayList<>(opcoes);
        novos.removeAll(CHEFES_RECENTES);
        if (!novos.isEmpty()) opcoes = novos;
        String id = opcoes.get(ThreadLocalRandom.current().nextInt(opcoes.size()));
        EntityType<?> tipo = ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(id));
        Entity e = tipo == null ? null : tipo.create(n);
        if (!(e instanceof Mob m)) return null;
        CHEFES_RECENTES.remove(id);
        CHEFES_RECENTES.addLast(id);
        while (CHEFES_RECENTES.size() > 3) CHEFES_RECENTES.removeFirst();
        BlockPos c = arena.centro;
        m.moveTo(c.getX() + 0.5, c.getY() + 0.1, c.getZ() + 0.5, ThreadLocalRandom.current().nextFloat() * 360f, 0);
        m.finalizeSpawn(n, n.getCurrentDifficultyAt(c), MobSpawnType.EVENT, null, null);
        m.getPersistentData().putString("frx_rank", br.com.frxcode.frxworld.progressao.Ranks.CHEFE);
        Zonas.aplicarNivel(m, i.nivel + (i.vermelho ? 9 : 7));
        forte(m, 1.0 + 0.5 * Math.max(0, jogadores - 1) + (i.vermelho ? 0.5 : 0), i.vermelho ? 1.25 : 1.0);
        // piso de vida: chefe de mod com pouca vida de fábrica caía em segundos. Ele nunca fica abaixo do que um chefão
        // próprio do FRX teria no mesmo rank, nível e grupo (base 120 de vida, com os mesmos multiplicadores de Chefes.montar).
        int nivelChefe = i.nivel + (i.vermelho ? 9 : 7);
        double piso = 120.0 * ConfigJogo.combate("fendaChefeVida", 1, 0.2, 10) * (1 + (nivelChefe - 1) * br.com.frxcode.frxworld.progressao.ConfigJogo.zonaVidaPct() / 100.0 * 0.5)
                * (4.0 + Math.max(0, Math.min(6, i.rank)) * 0.7 + 0.7 * Math.max(0, jogadores - 1) + (i.vermelho ? 0.6 : 0));
        var vidaChefe = m.getAttribute(Attributes.MAX_HEALTH);
        double antes = m.getMaxHealth();
        if (vidaChefe != null && antes < piso) {
            vidaChefe.addPermanentModifier(new AttributeModifier(UUID.randomUUID(), "FRX fenda piso", piso - antes, AttributeModifier.Operation.ADDITION));
            m.setHealth(m.getMaxHealth());
        }
        i.chefeNasceu = System.currentTimeMillis();
        i.chefeVida = m.getMaxHealth();
        FrxWorld.LOG.info("Fenda {}: chefão {} nível {} com {} de vida ({} antes do piso), {} jogador(es)", i.nome(), id, nivelChefe, (int) m.getMaxHealth(), (int) antes, jogadores);
        var kb = m.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) kb.setBaseValue(Math.max(kb.getBaseValue(), 0.7));
        var alcance = m.getAttribute(Attributes.FOLLOW_RANGE);
        if (alcance != null) alcance.setBaseValue(Math.max(alcance.getBaseValue(), 48));
        m.setPersistenceRequired();
        n.addFreshEntity(m);
        FrxWorld.LOG.info("Fenda {}: chefão {}", i.nome(), id);
        return m;
    }

    // ------------------------------------------------------------------ desafios: relógio, braseiros, ritual e espectro

    /** Números que o painel pode mudar (Admin → Ajustes de combate): quanto dura um braseiro aceso, o tempo do ritual e os golpes no espectro. */
    private static long vidaFogoMs() { return (long) (ConfigJogo.combate("fendaFogoSeg", 9, 3, 60) * 1000); }
    private static int ritualS() { return (int) ConfigJogo.combate("fendaRitualSeg", 40, 10, 300); }
    private static int golpesNoEspectro() { return (int) ConfigJogo.combate("fendaEspectroGolpes", 3, 1, 10); }
    private static final String[] HORAS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"};
    private static final String TAG_ESPECTRO = TAG + "_espectro";

    private static void letreiro(MinecraftServer s, ServerLevel n, Inst i, String marca, double x, double y, double z, String json, String extra) {
        comando(s, n, "kill @e[type=minecraft:text_display,tag=" + marca + "]");
        comando(s, n, "summon minecraft:text_display " + x + " " + y + " " + z + " {billboard:\"center\",see_through:0b,background:1610612736," + extra + "text:'" + json
                + "',Tags:[\"" + TAG + "\",\"" + i.tag() + "\",\"" + marca + "\"]}");
    }

    private static void letreiroPonteiro(MinecraftServer s, ServerLevel n, Inst i, FendaGerador.Camara c, int k) {
        BlockPos b = c.pontos.get(k);
        letreiro(s, n, i, i.tag() + "_rel" + c.indice + "_" + k, b.getX() + 0.5, b.getY() + 1.4, b.getZ() + 0.5,
                "[{\"text\":\"" + (k + 1) + "º ponteiro\\\\n\",\"color\":\"gray\"},{\"text\":\"" + HORAS[i.relAgora[c.indice][k] - 1] + "\",\"color\":\"gold\",\"bold\":true}]", "");
    }

    /** A câmara despertou: prepara o desafio dela (a hora do relógio é sorteada aqui, uma para cada fenda). */
    private static void prepararDesafio(MinecraftServer s, ServerLevel n, Inst i, FendaGerador.Camara c) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        switch (c.desafio) {
            case RELOGIO -> {
                int[] sol = {1 + rnd.nextInt(12), 1 + rnd.nextInt(12), 1 + rnd.nextInt(12)};
                if (sol[0] == 12 && sol[1] == 12 && sol[2] == 12) sol[1] = 6;   // os ponteiros começam todos no XII
                i.relSol[c.indice] = sol;
                i.relAgora[c.indice] = new int[]{12, 12, 12};
                for (int k = 0; k < 3; k++) letreiroPonteiro(s, n, i, c, k);
                // a inscrição só se lê de perto (uns 8 blocos)
                letreiro(s, n, i, i.tag() + "_pista" + c.indice, c.pista.getX() + 0.5, c.pista.getY() + 1.3, c.pista.getZ() + 0.5,
                        "[{\"text\":\"O tempo parou às\\\\n\",\"color\":\"gray\",\"italic\":true},{\"text\":\"" + HORAS[sol[0] - 1] + " · " + HORAS[sol[1] - 1] + " · " + HORAS[sol[2] - 1] + "\",\"color\":\"aqua\",\"bold\":true}]", "view_range:0.13f,");
            }
            case BRASEIROS -> i.fogo[c.indice] = new long[c.pontos.size()];
            case ESPECTRO -> soltarEspectro(n, i, c, c.chao.get(rnd.nextInt(c.chao.size())));
            default -> { }
        }
    }

    private static void soltarEspectro(ServerLevel n, Inst i, FendaGerador.Camara c, BlockPos onde) {
        Mob m = EntityType.PILLAGER.create(n);
        if (m == null) return;
        m.moveTo(onde.getX() + 0.5, onde.getY(), onde.getZ() + 0.5, 0, 0);
        m.goalSelector.removeAllGoals(g -> true);
        m.targetSelector.removeAllGoals(g -> true);
        for (net.minecraft.world.entity.EquipmentSlot sl : net.minecraft.world.entity.EquipmentSlot.values()) { m.setItemSlot(sl, ItemStack.EMPTY); m.setDropChance(sl, 0f); }
        var vel = m.getAttribute(Attributes.MOVEMENT_SPEED);
        if (vel != null) vel.setBaseValue(0.34);
        m.setSilent(true);
        m.setPersistenceRequired();
        m.setCustomName(Component.literal("Espectro Ladrão").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        m.setCustomNameVisible(true);
        m.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false));
        m.addEffect(new MobEffectInstance(MobEffects.GLOWING, Integer.MAX_VALUE, 0, false, false));
        m.getPersistentData().putInt("frx_fenda_camara", c.indice);
        m.addTag(TAG); m.addTag(i.tag()); m.addTag(TAG_ESPECTRO);
        n.addFreshEntity(m);
        i.espectro[c.indice] = m.getUUID();
    }

    /** O lugar de chão livre mais longe de {@code de}, entre alguns sorteados. */
    private static BlockPos longeDe(FendaGerador.Camara c, Vec3 de) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        BlockPos melhor = c.chao.get(rnd.nextInt(c.chao.size()));
        for (int t = 0; t < 8; t++) { BlockPos b = c.chao.get(rnd.nextInt(c.chao.size())); if (b.distToCenterSqr(de) > melhor.distToCenterSqr(de)) melhor = b; }
        return melhor;
    }

    /** Clique num ponteiro do relógio (avança uma hora; agachado, volta) ou num braseiro (acende). */
    private static void clicarPeca(MinecraftServer s, ServerLevel n, Inst i, FendaGerador.Camara c, int k, ServerPlayer p) {
        BlockPos b = c.pontos.get(k);
        if (c.desafio == FendaGerador.Desafio.RELOGIO && i.relAgora[c.indice] != null) {
            int[] agora = i.relAgora[c.indice], sol = i.relSol[c.indice];
            agora[k] = p.isShiftKeyDown() ? (agora[k] == 1 ? 12 : agora[k] - 1) : (agora[k] == 12 ? 1 : agora[k] + 1);
            letreiroPonteiro(s, n, i, c, k);
            n.playSound(null, b, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1f, 0.8f + agora[k] * 0.05f);
            if (agora[0] == sol[0] && agora[1] == sol[1] && agora[2] == sol[2]) {
                n.playSound(null, c.altar, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2f, 1f);
                avisarTodos(s, i, Component.literal("🕰 " + p.getGameProfile().getName() + " acertou a hora do relógio!").withStyle(ChatFormatting.AQUA));
                soltarChave(n, i, c.indice, Vec3.atCenterOf(c.altar.above()));
            }
        } else if (c.desafio == FendaGerador.Desafio.BRASEIROS && i.fogo[c.indice] != null) {
            long[] fogo = i.fogo[c.indice];
            if (fogo[k] == 0) n.setBlock(b, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true), 3);
            fogo[k] = System.currentTimeMillis();
            n.playSound(null, b, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1f, 1f);
            int acesos = 0;
            for (long f : fogo) if (f > 0) acesos++;
            if (acesos == fogo.length) {
                avisarTodos(s, i, Component.literal("🔥 Todos os braseiros estão acesos!").withStyle(ChatFormatting.GOLD));
                soltarChave(n, i, c.indice, Vec3.atCenterOf(c.altar.above()));
            } else p.displayClientMessage(Component.literal("🔥 Braseiros acesos: " + acesos + " de " + fogo.length).withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** A cada meio segundo, para a câmara desperta que ainda não deu a chave. */
    private static void tickDesafio(MinecraftServer s, ServerLevel n, Inst i, FendaGerador.Camara c, List<ServerPlayer> gente, long agora) {
        List<ServerPlayer> aqui = new ArrayList<>();
        for (ServerPlayer p : gente) if (p.isAlive() && !p.isSpectator() && c.perto(p.getX(), p.getY(), p.getZ(), 2)) aqui.add(p);
        switch (c.desafio) {
            case BRASEIROS -> {
                long[] fogo = i.fogo[c.indice];
                if (fogo == null) return;
                for (int k = 0; k < fogo.length; k++) if (fogo[k] > 0 && agora - fogo[k] > vidaFogoMs()) {
                    fogo[k] = 0;
                    n.setBlock(c.pontos.get(k), Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false), 3);
                    n.playSound(null, c.pontos.get(k), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 1f);
                }
            }
            case RITUAL -> {
                if (c.altar == null) return;
                int dentro = 0;
                for (ServerPlayer p : aqui) { double dx = p.getX() - c.altar.getX() - 0.5, dz = p.getZ() - c.altar.getZ() - 0.5; if (dx * dx + dz * dz <= 3.3 * 3.3 && Math.abs(p.getY() - c.altar.getY()) < 4) dentro++; }
                for (int a = 0; a < 20; a++) {   // o círculo no chão
                    double ang = a * Math.PI / 10;
                    n.sendParticles(dentro > 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD, c.altar.getX() + 0.5 + Math.cos(ang) * 3, c.altar.getY() + 0.15, c.altar.getZ() + 0.5 + Math.sin(ang) * 3, 1, 0, 0, 0, 0);
                }
                if (dentro > 0) {
                    i.ritual[c.indice] += 0.5;
                    if (i.ritual[c.indice] >= ritualS()) {
                        avisarTodos(s, i, Component.literal("✦ O ritual se completou!").withStyle(ChatFormatting.AQUA));
                        soltarChave(n, i, c.indice, Vec3.atCenterOf(c.altar.above(2)));
                        return;
                    }
                    if (i.ritual[c.indice] >= i.ritualLevas[c.indice] * 8.0) {   // uma leva de monstros no começo e a cada 8 segundos cumpridos
                        i.ritualLevas[c.indice]++;
                        int qtd = Math.min(5, 1 + gente.size());
                        for (int k = 0; k < qtd && !c.chao.isEmpty(); k++) { Mob m = criarMonstro(n, i, c.chao.get(ThreadLocalRandom.current().nextInt(c.chao.size())), false, c.indice); if (m != null) colocar(n, m, aqui); }
                    }
                }
                String txt = dentro > 0 ? "✦ Ritual: " + (int) i.ritual[c.indice] + " de " + ritualS() + " s" : i.ritual[c.indice] > 0 ? "O ritual parou: volte ao círculo! (" + (int) i.ritual[c.indice] + " de " + ritualS() + " s)" : "Entre no círculo do altar para começar o ritual";
                for (ServerPlayer p : aqui) p.displayClientMessage(Component.literal(txt).withStyle(dentro > 0 ? ChatFormatting.AQUA : ChatFormatting.YELLOW), true);
            }
            case ESPECTRO -> {
                if (aqui.isEmpty() || c.chao.isEmpty()) return;
                Entity e = i.espectro[c.indice] == null ? null : n.getEntity(i.espectro[c.indice]);
                if (!(e instanceof Mob m) || !m.isAlive()) { soltarEspectro(n, i, c, longeDe(c, aqui.get(0).position())); return; }   // sumiu (caiu, descarregou): volta
                if (!c.perto(m.getX(), m.getY(), m.getZ(), 4)) { BlockPos b = longeDe(c, aqui.get(0).position()); m.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5); return; }   // saiu da câmara: volta
                ServerPlayer perto = null;
                double d2 = 81;
                for (ServerPlayer p : aqui) if (p.distanceToSqr(m) < d2) { d2 = p.distanceToSqr(m); perto = p; }
                if (perto != null && (m.getNavigation().isDone() || d2 < 16)) {
                    BlockPos b = longeDe(c, perto.position());
                    m.getNavigation().moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 1.5);
                }
            }
            default -> { }
        }
    }

    /** O Espectro Ladrão não leva dano: cada golpe de um jogador (ou de uma invocação) conta, e no terceiro ele solta a chave. */
    @SubscribeEvent
    public void golpeNoEspectro(net.minecraftforge.event.entity.living.LivingAttackEvent ev) {
        if (!ev.getEntity().getTags().contains(TAG_ESPECTRO) || ev.getEntity().level().isClientSide()) return;
        ev.setCanceled(true);
        Entity quem = ev.getSource().getEntity();
        if (!(ev.getEntity() instanceof Mob m) || !(m.level() instanceof ServerLevel n) || quem == null) return;
        if (!(quem instanceof Player) && !quem.getTags().contains(br.com.frxcode.frxworld.habilidades.Habilidades.TAG_INVOCADO)) return;
        Inst i = daVaga(m.getX());
        int ci = m.getPersistentData().getInt("frx_fenda_camara");
        if (i == null || i.plano == null || ci < 0 || ci >= i.plano.camaras.size() || i.chaveSaiu[ci]) return;
        long tempo = n.getGameTime();
        if (tempo < m.getPersistentData().getLong("frx_golpe")) return;   // um golpe por segundo, para um ataque em área não contar três vezes
        m.getPersistentData().putLong("frx_golpe", tempo + 20);
        FendaGerador.Camara c = i.plano.camaras.get(ci);
        int golpes = ++i.espectroGolpes[ci];
        n.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 1, m.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
        n.playSound(null, m.blockPosition(), SoundEvents.VEX_HURT, SoundSource.HOSTILE, 1.5f, 0.8f);
        if (golpes >= golpesNoEspectro()) {
            Vec3 onde = m.position();
            m.discard();
            avisarTodos(n.getServer(), i, Component.literal("👻 O Espectro Ladrão largou a chave!").withStyle(ChatFormatting.AQUA));
            soltarChave(n, i, ci, onde);
            return;
        }
        for (ServerPlayer p : membros(n.getServer(), i)) if (c.perto(p.getX(), p.getY(), p.getZ(), 2)) p.displayClientMessage(Component.literal("👻 Espectro: " + golpes + " de " + golpesNoEspectro() + " golpes").withStyle(ChatFormatting.AQUA), true);
        if (!c.chao.isEmpty()) {   // some e reaparece longe de quem bateu
            BlockPos b = longeDe(c, quem.position());
            m.getNavigation().stop();
            m.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
            n.sendParticles(ParticleTypes.SOUL, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5, 20, 0.3, 0.6, 0.3, 0.05);
        }
    }

    private static void soltarChave(ServerLevel n, Inst i, int indice, Vec3 onde) {
        if (i.chaveSaiu[indice]) return;
        i.chaveSaiu[indice] = true;
        ItemEntity it = new ItemEntity(n, onde.x, onde.y + 0.5, onde.z, ItemChaveFenda.criar(i.id, indice, i.plano.tema.nome()));
        it.setGlowingTag(true);
        it.setUnlimitedLifetime();
        it.setNoPickUpDelay();
        it.addTag(i.tag());
        n.addFreshEntity(it);
        n.playSound(null, BlockPos.containing(onde), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2f, 1.2f);
        n.sendParticles(ParticleTypes.END_ROD, onde.x, onde.y + 1, onde.z, 30, 0.4, 0.6, 0.4, 0.05);
        avisarTodos(n.getServer(), i, Component.literal("🗝 A Chave do Selo " + ROMANOS[Math.min(ROMANOS.length - 1, indice)] + " apareceu!").withStyle(ChatFormatting.AQUA));
    }

    private static void onda(MinecraftServer s, ServerLevel n, Inst i, FendaGerador.Camara cm) {
        int o = ++i.onda[cm.indice];
        List<ServerPlayer> gente = membros(s, i);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        Set<UUID> vivos = new HashSet<>();
        int qtd = (int) Math.min(16, (2 + i.rank / 2 + o + gente.size() + cm.indice / 3) * raridade(i));
        List<BlockPos> perto = new ArrayList<>();
        for (BlockPos b : cm.chao) if (b.distSqr(cm.altar) > 16 && b.distSqr(cm.altar) < 225) perto.add(b);
        if (perto.isEmpty()) perto = cm.chao;
        for (int k = 0; k < qtd; k++) {
            Mob m = criarMonstro(n, i, perto.get(rnd.nextInt(perto.size())), o == 3 && k == 0, cm.indice);
            if (m == null) continue;
            if (o == 3 && k == 0) { forte(m, 2.0, 1.2); m.setCustomName(Component.literal("Campeão do Altar").withStyle(ChatFormatting.GOLD)); }
            colocar(n, m, gente);
            vivos.add(m.getUUID());
        }
        i.ondaVivos.put(cm.indice, vivos);
        n.playSound(null, cm.altar, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3f, 1f);
        for (ServerPlayer p : gente) p.displayClientMessage(Component.literal("⚔ Onda " + o + " de 3").withStyle(ChatFormatting.GOLD), true);
    }

    private static void abrirSelo(MinecraftServer s, ServerLevel n, Inst i, FendaGerador.Selo sl, ServerPlayer quem) {
        i.seloAberto[sl.indice] = true;
        BlockState ar = Blocks.AIR.defaultBlockState();
        for (int k = 0; k < sl.blocos.size(); k++) n.setBlock(BlockPos.of(sl.blocos.getLong(k)), ar, 3);
        n.setBlock(sl.fechadura, ar, 3);
        comando(s, n, "kill @e[type=minecraft:text_display,tag=" + i.tag() + "_selo" + sl.indice + "]");
        Vec3 c = Vec3.atCenterOf(sl.fechadura);
        n.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 120, 1.5, 2, 1.5, 0.1);
        n.playSound(null, sl.fechadura, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 2f, 0.7f);
        n.playSound(null, sl.fechadura, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2f, 0.5f);
        boolean ultimo = sl.indice == i.plano.camaras.size() - 2;
        avisarTodos(s, i, Component.literal("🔓 " + quem.getGameProfile().getName() + " abriu o Selo " + ROMANOS[Math.min(ROMANOS.length - 1, sl.indice)]
                + (ultimo ? ". O caminho para o chefão está aberto!" : ".")).withStyle(ChatFormatting.AQUA));
    }

    private static void vencer(MinecraftServer s, Inst i) {
        List<ServerPlayer> gente = membros(s, i);
        i.fechaEm = System.currentTimeMillis() + FECHA_DEPOIS_MS;   // antes de pagar: o portal fecha junto e não pode desfazer a fenda na hora
        br.com.frxcode.frxworld.reinos.Portais.aoVencerDungeon(s, gente, i.rank, i.nivel, i.saida, i.vermelho);
        avisarTodos(s, i, Component.literal("◈ O chefão caiu! A fenda se fecha em " + FECHA_DEPOIS_MS / 1000 + " segundos: peguem o que puderem. ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("[Sair agora]").withStyle(st -> st.withColor(ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/portal sair"))
                        .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Clique para sair da fenda agora"))))));
        if (i.chefeNasceu > 0) FrxWorld.LOG.info("Fenda {}: chefão caiu em {} s ({} de vida, {} jogador(es)); fenda inteira em {} min", i.nome(), (System.currentTimeMillis() - i.chefeNasceu) / 1000, (int) i.chefeVida, gente.size(), (System.currentTimeMillis() - i.criada) / 60_000);
    }

    private static void barra(MinecraftServer s, Inst i, long agora) {
        long resta = Math.max(0, ((i.fechaEm > 0 ? i.fechaEm : i.limite) - agora) / 1000);
        int abertos = 0;
        for (boolean b : i.seloAberto) if (b) abertos++;
        int selos = i.plano.camaras.size() - 1;
        String texto = i.nome() + " · Nv " + i.nivel + " · " + i.plano.tema.nome() + " — "
                + (i.fechaEm > 0 ? "fechando" : i.chefeSaiu ? "CHEFÃO" : "Selos " + abertos + "/" + selos) + " · " + resta / 60 + ":" + String.format("%02d", resta % 60);
        if (i.barra == null) i.barra = new ServerBossEvent(Component.literal(texto), i.vermelho ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_6);
        i.barra.setName(Component.literal(texto).withStyle(i.vermelho ? ChatFormatting.RED : ChatFormatting.AQUA));
        i.barra.setProgress(Math.max(0f, Math.min(1f, abertos / (float) Math.max(1, selos))));
        List<ServerPlayer> gente = membros(s, i);
        for (ServerPlayer p : new ArrayList<>(i.barra.getPlayers())) if (!gente.contains(p)) i.barra.removePlayer(p);
        for (ServerPlayer p : gente) i.barra.addPlayer(p);
    }

    static void encerrar(MinecraftServer s, Inst i, boolean tirar) {
        if (i.barra != null) { i.barra.removeAllPlayers(); i.barra = null; }
        for (ServerPlayer p : membros(s, i)) if (tirar || p.level().dimension() == MUNDO) fora(p, i.saida);
        insts.remove(i.vaga);
        ServerLevel n = mundo(s);
        // criatura com dono (domada ou de cajado) sai pelo portal em vez de sumir com a fenda
        if (n != null) for (Entity e : n.getEntities((Entity) null, new AABB(i.origem()).inflate(400, 120, 400), e -> !(e instanceof Player))) { if (!resgatar(e, i.saida)) e.discard(); }
    }

    /** O portal do mundo normal fechou (vencido, rompido ou pelo admin): a fenda vai junto. */
    public static void portalFechou(MinecraftServer s, BlockPos portal) {
        Inst i = doPortal(portal);
        if (i != null && i.fechaEm == 0) {
            avisarTodos(s, i, Component.literal("◈ O portal se fechou e a fenda se desfaz.").withStyle(ChatFormatting.RED));
            encerrar(s, i, true);
        }
    }

    private static FendaGerador.Camara camaraDe(Inst i, ServerPlayer p) {
        for (FendaGerador.Camara c : i.plano.camaras) if (c.perto(p.getX(), p.getY(), p.getZ(), 1)) return c;
        return null;
    }

    private static void tickInst(MinecraftServer s, ServerLevel n, Inst i, long agora, int relogio) {
        // quem saiu da dimensão por qualquer caminho deixa de ser membro (no vermelho, conta como desistência)
        for (UUID u : new ArrayList<>(i.membros)) {
            ServerPlayer p = s.getPlayerList().getPlayer(u);
            if (p == null || !p.isAlive() || p.level() != n || Math.abs(p.getX() - i.origem().getX()) > 600) {
                i.membros.remove(u);
                if (i.vermelho) i.caidos.add(u);
                if (p != null && i.barra != null) i.barra.removePlayer(p);
            }
        }
        if (i.fechaEm > 0 && agora > i.fechaEm) {
            avisarTodos(s, i, Component.literal("◈ A fenda se fechou.").withStyle(ChatFormatting.LIGHT_PURPLE));
            encerrar(s, i, true);
            return;
        }
        if (agora > i.limite) {
            avisarTodos(s, i, Component.literal("◈ O tempo acabou. A fenda se desfaz e joga vocês para fora.").withStyle(ChatFormatting.RED));
            encerrar(s, i, true);
            return;
        }
        if (i.vermelho && !i.entraram.isEmpty() && i.membros.isEmpty() && i.fechaEm == 0) {
            FrxWorld.LOG.info("Fenda {}: todos caíram ou saíram", i.nome());
            i.falhou = true;   // o portal continua aberto: quem atravessar depois abre uma fenda nova
            encerrar(s, i, false);
            return;
        }
        List<ServerPlayer> gente = membros(s, i);
        if (gente.isEmpty()) return;
        barra(s, i, agora);
        FendaGerador.Plano pl = i.plano;
        for (ServerPlayer p : gente) {
            if (p.getY() < Y - 40) { p.teleportTo(n, pl.chegada.getX() + 0.5, pl.chegada.getY(), pl.chegada.getZ() + 0.5, p.getYRot(), 0); p.fallDistance = 0; continue; }
            // portal da entrada (azul): leva para fora
            if (!i.vermelho && agora - i.chegou.getOrDefault(p.getUUID(), 0L) > 3000) {
                BlockState pe = n.getBlockState(p.blockPosition()), cabeca = n.getBlockState(p.blockPosition().above());
                if (pe.is(Blocos.FENDA_PORTAL_AZUL.get()) || cabeca.is(Blocos.FENDA_PORTAL_AZUL.get())) {
                    sair(p, i, false);
                    p.displayClientMessage(Component.literal("◈ Você saiu da fenda. Volte pelo portal enquanto ela durar.").withStyle(ChatFormatting.AQUA), true);
                    continue;
                }
            }
            FendaGerador.Camara c = camaraDe(i, p);
            if (c != null && !i.desperta[c.indice]) despertar(s, n, i, c);
        }
        // ondas do altar
        for (FendaGerador.Camara c : pl.camaras) {
            int o = i.onda[c.indice];
            if (o == 0 || i.chaveSaiu[c.indice]) continue;
            Set<UUID> vivos = i.ondaVivos.getOrDefault(c.indice, Set.of());
            boolean algum = false;
            for (UUID u : vivos) {
                Entity e = n.getEntity(u);
                if (e == null || !e.isAlive()) continue;
                algum = true;
                // monstro da onda que fugiu para longe do altar (o Evocador foge de quem chega perto): volta para a câmara,
                // senão a onda nunca acaba e a chave não aparece (10/12, fenda vermelha D: dois Evocadores a 60 blocos)
                if (e.blockPosition().distSqr(c.altar) > 32 * 32 && !c.chao.isEmpty()) {
                    BlockPos b = c.chao.get(ThreadLocalRandom.current().nextInt(c.chao.size()));
                    if (e instanceof Mob mob) mob.getNavigation().stop();
                    e.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
                    n.sendParticles(ParticleTypes.SOUL, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5, 12, 0.3, 0.5, 0.3, 0.03);
                }
            }
            if (algum) continue;
            boolean alguemPerto = false;
            for (ServerPlayer p : gente) if (p.blockPosition().closerThan(c.altar, 40)) alguemPerto = true;
            if (!alguemPerto) continue;   // ninguém por perto: a onda espera (os monstros podem só estar descarregados)
            if (o >= 3) soltarChave(n, i, c.indice, Vec3.atCenterOf(c.altar.above()));
            else onda(s, n, i, c);
        }
        // relógio, braseiros, ritual e espectro
        for (FendaGerador.Camara c : pl.camaras) if (i.desperta[c.indice] && !i.chaveSaiu[c.indice]) {
            try { tickDesafio(s, n, i, c, gente, agora); }
            catch (Exception e) { FrxWorld.LOG.warn("Fenda {}: desafio {} da câmara {} falhou: {}", i.nome(), c.desafio, c.indice, e.toString()); }
        }
        // chefão
        FendaGerador.Camara arena = pl.arena();
        boolean caminhoAberto = i.seloAberto[pl.camaras.size() - 2];
        if (caminhoAberto && !i.chefeSaiu) {
            for (ServerPlayer p : gente) {
                if (!arena.perto(p.getX(), p.getY(), p.getZ(), -4)) continue;
                if (!i.desperta[arena.indice]) despertar(s, n, i, arena);
                Mob ch = null;
                try { ch = chefeDeMod(n, i, arena, gente.size()); } catch (Exception e) { FrxWorld.LOG.warn("Fenda: chefe de mod falhou: {}", e.toString()); }
                if (ch == null) ch = Chefes.criar(n, Vec3.atBottomCenterOf(arena.centro), i.rank, i.nivel + (i.vermelho ? 9 : 7), (gente.size() - 1) * 0.7 + (i.vermelho ? 0.6 : 0), "portal");
                if (ch != null) {
                    ch.addTag(TAG); ch.addTag(i.tag()); ch.addTag(i.tag() + "_chefe");
                    for (ServerPlayer q : gente) Sistema.avisar(q, "☠ " + ch.getDisplayName().getString(), "O chefão da fenda despertou!", Sistema.VERMELHO);
                    ch.setTarget(gente.get(ThreadLocalRandom.current().nextInt(gente.size())));
                    i.chefe = ch.getUUID();
                    i.chefeSaiu = true;
                    // escolta pequena
                    int esc = i.vermelho ? 4 : 2;
                    for (int k = 0; k < esc && !arena.chao.isEmpty(); k++) {
                        Mob m = criarMonstro(n, i, arena.chao.get(ThreadLocalRandom.current().nextInt(arena.chao.size())), true, arena.indice);
                        if (m != null) colocar(n, m, gente);
                    }
                    n.playSound(null, arena.centro, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.6f, 0.9f);
                } else { i.chefeSaiu = true; i.chefeMorto = true; }
                break;
            }
        }
        if (i.chefeMorto && i.fechaEm == 0) vencer(s, i);
        // monstros sem alvo vão atrás de quem estiver perto
        if (relogio % 40 == 0)
            for (Mob m : n.getEntitiesOfClass(Mob.class, new AABB(i.origem()).inflate(400, 120, 400), m -> m.isAlive() && m.getTags().contains(i.tag()) && m.getTarget() == null)) {
                ServerPlayer alvo = null; double melhor = 24 * 24;
                for (ServerPlayer p : gente) { double d = p.distanceToSqr(m); if (d < melhor) { melhor = d; alvo = p; } }
                if (alvo != null) m.setTarget(alvo);
            }
        // brilho nas paredes rachadas ainda fechadas
        if (relogio % 40 == 0)
            for (FendaGerador.Camara c : pl.camaras) {
                if (c.rachado == null || !n.getBlockState(c.rachado).is(pl.tema.rachado().getBlock())) continue;
                for (ServerPlayer p : gente)
                    if (p.blockPosition().closerThan(c.rachado, 22))
                        n.sendParticles(p, ParticleTypes.END_ROD, true, c.rachado.getX() + 0.5, c.rachado.getY() + 0.5, c.rachado.getZ() + 0.5, 4, 0.6, 0.8, 0.6, 0.01);
            }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END) return;
        MinecraftServer s = ev.getServer();
        for (Inst i : new ArrayList<>(insts.values())) {
            if (i.pronto || i.colocar == null) continue;
            try { construir(s, i); }
            catch (Exception e) { FrxWorld.LOG.error("Fenda: falha ao construir", e); i.falhou = true; i.colocar = null; }
        }
        int relogio = s.getTickCount();
        if (relogio % 10 != 6) return;
        ServerLevel n = mundo(s);
        long agora = System.currentTimeMillis();
        if (n != null)
            for (Inst i : new ArrayList<>(insts.values())) {
                if (!i.pronto) continue;
                try { tickInst(s, n, i, agora, relogio); }
                catch (Exception e) { FrxWorld.LOG.warn("Fenda {} falhou: {}", i.vaga, e.toString(), e); encerrar(s, i, true); }
            }
        if (relogio % 100 == 6) {
            ServerLevel mn = s.overworld();
            for (ServerPlayer p : mn.players())
                if (naZona(p.getBlockX(), p.getBlockZ()) && !(p.isCreative() && p.hasPermissions(2))) {
                    BlockPos sp = mn.getSharedSpawnPos();
                    p.teleportTo(mn, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, 0, 0);
                }
            // na dimensão da fenda sem fenda (entrou por comando ou ficou de um reinício): vai para o spawn
            if (n != null)
                for (ServerPlayer p : n.players())
                    if (de(p) == null && !(p.isCreative() && p.hasPermissions(2))) {
                        BlockPos sp = mn.getSharedSpawnPos();
                        p.teleportTo(mn, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, 0, 0);
                    }
        }
    }

    // ------------------------------------------------------------------ eventos

    /** Morte na fenda: o jogador vai para fora antes de cair, e a lápide fica junto ao portal. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoMorrer(LivingDeathEvent ev) {
        if (ev.getEntity() instanceof ServerPlayer p) {
            Inst i = de(p);
            if (i == null) return;
            sair(p, i, true);
            Sistema.avisar(p, "Você caiu na fenda", "Seus itens ficaram numa lápide junto ao portal, em " + i.saida.getX() + ", " + i.saida.getY() + ", " + i.saida.getZ() + "."
                    + (i.vermelho ? " A fenda vermelha não deixa voltar." : " O portal continua aberto: dá para voltar."), Sistema.VERMELHO);
            return;
        }
        if (!(ev.getEntity() instanceof Mob m) || !naFenda(m.level())) return;
        Inst i = daVaga(m.getX());
        if (i == null || !i.pronto || !m.getTags().contains(i.tag())) return;
        if (m.getTags().contains(i.tag() + "_chefe")) { i.chefeMorto = true; return; }
        if (m.getPersistentData().contains("frx_fenda_chave") && m.getPersistentData().getLong("frx_fenda_inst") == i.id)
            soltarChave((ServerLevel) m.level(), i, m.getPersistentData().getInt("frx_fenda_chave"), m.position());
    }

    @SubscribeEvent
    public void aoSair(PlayerEvent.PlayerLoggedOutEvent ev) {
        if (ev.getEntity() instanceof ServerPlayer p) { Inst i = de(p); if (i != null) sair(p, i, true); }
    }

    /** Sino do altar e fechadura dos selos. */
    @SubscribeEvent
    public void aoUsar(PlayerInteractEvent.RightClickBlock ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !naFenda(p.level())) return;
        Inst i = de(p);
        if (i == null || !i.pronto) return;
        BlockPos pos = ev.getPos();
        MinecraftServer s = p.server;
        ServerLevel n = (ServerLevel) p.level();
        for (FendaGerador.Camara c : i.plano.camaras) {
            if (c.desafio != FendaGerador.Desafio.ALTAR || c.altar == null || !pos.equals(c.altar.above())) continue;
            if (i.onda[c.indice] == 0) { onda(s, n, i, c); }
            else if (!i.chaveSaiu[c.indice]) p.displayClientMessage(Component.literal("As ondas já foram chamadas: vença-as!").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        for (FendaGerador.Camara c : i.plano.camaras) {   // ponteiros do relógio e braseiros
            int k = c.pontos.indexOf(pos);
            if (k < 0) continue;
            ev.setCanceled(true);
            ev.setCancellationResult(InteractionResult.SUCCESS);
            if (ev.getHand() == InteractionHand.MAIN_HAND && i.desperta[c.indice] && !i.chaveSaiu[c.indice]) clicarPeca(s, n, i, c, k, p);
            return;
        }
        for (FendaGerador.Selo sl : i.plano.selos) {
            if (!pos.equals(sl.fechadura) || i.seloAberto[sl.indice]) continue;
            ev.setCanceled(true);
            ev.setCancellationResult(InteractionResult.SUCCESS);
            if (ev.getHand() != InteractionHand.MAIN_HAND) return;
            for (InteractionHand mao : InteractionHand.values()) {
                ItemStack st = p.getItemInHand(mao);
                if (!ItemChaveFenda.eh(st)) continue;
                if (ItemChaveFenda.inst(st) != i.id) { st.shrink(1); p.displayClientMessage(Component.literal("Essa chave era de outra fenda e se desfez.").withStyle(ChatFormatting.GRAY), true); continue; }
                if (ItemChaveFenda.indice(st) != sl.indice) {
                    p.displayClientMessage(Component.literal("Esta é a Chave do Selo " + ROMANOS[Math.min(ROMANOS.length - 1, ItemChaveFenda.indice(st))]
                            + ". Este é o Selo " + ROMANOS[Math.min(ROMANOS.length - 1, sl.indice)] + ".").withStyle(ChatFormatting.YELLOW), true);
                    return;
                }
                st.shrink(1);
                abrirSelo(s, n, i, sl, p);
                return;
            }
            FendaGerador.Camara c = i.plano.camaras.get(sl.indice);
            String r = ROMANOS[Math.min(ROMANOS.length - 1, sl.indice)];
            String dica = switch (c.desafio) {
                case GUARDIAO -> "o Guardião do Selo " + r + " a carrega";
                case ALTAR -> "toque o sino do altar desta câmara e vença as ondas";
                case ESCONDIDA -> "está escondida atrás de uma parede rachada nesta câmara (dá para quebrar)";
                case RELOGIO -> "ponha os três ponteiros do relógio na hora da inscrição escondida nesta câmara";
                case BRASEIROS -> "acenda todos os braseiros desta câmara ao mesmo tempo";
                case RITUAL -> "fique no círculo do altar desta câmara até o ritual terminar";
                case ESPECTRO -> "um espectro fugiu com ela nesta câmara: acerte três golpes nele";
                case CHEFE -> "";
            };
            p.displayClientMessage(Component.literal("🔒 Selo " + r + ": precisa da Chave do Selo " + r + " — " + dica + ".").withStyle(ChatFormatting.AQUA), true);
            return;
        }
    }

    private static boolean livreParaAdmin(Player p) { return p != null && p.isCreative() && p.hasPermissions(2); }

    @SubscribeEvent
    public void aoQuebrar(BlockEvent.BreakEvent ev) {
        if (!(ev.getLevel() instanceof Level l) || !naFenda(l) || livreParaAdmin(ev.getPlayer())) return;
        Inst i = daVaga(ev.getPos().getX());
        if (i != null && i.plano != null && i.plano.rachados.contains(ev.getPos().asLong())) {
            ev.setExpToDrop(0);
            return;
        }
        ev.setCanceled(true);
    }

    @SubscribeEvent
    public void aoColocar(BlockEvent.EntityPlaceEvent ev) {
        if (ev.getLevel() instanceof Level l && naFenda(l) && !(ev.getEntity() instanceof Player p && livreParaAdmin(p))) ev.setCanceled(true);
    }

    @SubscribeEvent
    public void aoBalde(FillBucketEvent ev) {
        if (naFenda(ev.getLevel()) && !livreParaAdmin(ev.getEntity())) ev.setCanceled(true);
    }

    @SubscribeEvent
    public void aoExplodir(ExplosionEvent.Detonate ev) {
        if (naFenda(ev.getLevel())) ev.getAffectedBlocks().clear();
    }

    @SubscribeEvent
    public void aoDestruirMob(EntityMobGriefingEvent ev) {
        if (ev.getEntity() != null && naFenda(ev.getEntity().level())) ev.setResult(Event.Result.DENY);
    }

    /**
     * Nada nasce sozinho na dimensão das fendas: só o que a fenda põe (com o nível dela) e o que os chefes chamam.
     * Sem isto, o escuro das câmaras gerava monstros comuns de nível baixo (esqueletos Nv 3 a 7 numa fenda Rank D).
     */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public void semNaturais(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn ev) {
        if (ev.getLevel() instanceof ServerLevel n && naFenda(n) && (ev.getSpawnType() == MobSpawnType.NATURAL || ev.getSpawnType() == MobSpawnType.CHUNK_GENERATION)) ev.setSpawnCancelled(true);
    }

    /** Monstros e itens de fendas que já acabaram (ou de antes de um reinício) não voltam quando o chunk carrega. */
    @SubscribeEvent
    public void aoAparecer(EntityJoinLevelEvent ev) {
        if (!naFenda(ev.getLevel()) || ev.getLevel().isClientSide() || ev.getEntity() instanceof Player) return;
        Inst i = daVaga(ev.getEntity().getX());
        if (i == null) { ev.setCanceled(true); return; }
        for (String t : ev.getEntity().getTags())
            if (t.startsWith(TAG + "_") && !t.startsWith(i.tag())) { ev.setCanceled(true); return; }
    }

    @SubscribeEvent
    public void aoParar(ServerStoppingEvent ev) {
        for (Inst i : new ArrayList<>(insts.values())) encerrar(ev.getServer(), i, true);
    }

    /** Chaves de fendas que já acabaram somem do inventário. */
    @SubscribeEvent
    public void chavesVelhas(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || ev.player.level().isClientSide() || ev.player.tickCount % 100 != 0) return;
        var inv = ev.player.getInventory();
        for (int k = 0; k < inv.getContainerSize(); k++) {
            ItemStack st = inv.getItem(k);
            if (!ItemChaveFenda.eh(st)) continue;
            long id = ItemChaveFenda.inst(st);
            boolean viva = false;
            for (Inst i : insts.values()) if (i.id == id) viva = true;
            if (!viva) inv.setItem(k, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public void comandos(RegisterCommandsEvent ev) {
        ev.getDispatcher().register(Commands.literal("portal").then(Commands.literal("sair").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Inst i = de(p);
            if (i == null) { p.sendSystemMessage(Component.literal("Você não está numa fenda.").withStyle(ChatFormatting.GRAY)); return 0; }
            if (i.vermelho && i.fechaEm == 0) {
                p.sendSystemMessage(Component.literal("◈ A fenda vermelha não tem saída: vença o chefão ou caia lutando.").withStyle(ChatFormatting.RED));
                return 0;
            }
            sair(p, i, true);
            return 1;
        })));
        ev.getDispatcher().register(Commands.literal("frx").requires(c -> c.hasPermission(2))
                .then(Commands.literal("fenda")
                        .then(Commands.literal("lista").executes(c -> {
                            if (insts.isEmpty()) c.getSource().sendSuccess(() -> Component.literal("Nenhuma fenda aberta."), false);
                            for (Inst i : insts.values()) {
                                String t = i.nome() + " · vaga " + i.vaga + " · " + (i.plano == null ? "calculando" : i.plano.tema.nome() + " · " + (i.pronto ? "pronta" : "montando"))
                                        + " · dentro: " + i.membros.size() + " · portal " + i.saida.toShortString();
                                c.getSource().sendSuccess(() -> Component.literal(t), false);
                            }
                            return 1;
                        }))
                        .then(Commands.literal("ir").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            for (Inst i : insts.values()) if (i.pronto) {
                                BlockPos ch = i.plano.chegada;
                                p.teleportTo(mundo(p.server), ch.getX() + 0.5, ch.getY(), ch.getZ() + 0.5, 0, 0);
                                return 1;
                            }
                            c.getSource().sendFailure(Component.literal("Nenhuma fenda pronta."));
                            return 0;
                        }))));
    }
}
