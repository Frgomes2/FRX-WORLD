package br.com.frxcode.frxworld.aventura;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Gerador das masmorras da Fenda (dimensão frxworld:fenda). Tudo é calculado a partir de uma semente, sem tocar no mundo
 * (pode rodar fora da thread do servidor); quem coloca os blocos é a Fenda, aos poucos.
 *
 * Forma: 9 câmaras de caverna (11 no portal vermelho) (cada uma feita de 1 a 3 "bolhas" achatadas, com chão ondulado e teto em cúpula)
 * ligadas por túneis curvos, e a última é a arena do chefão. Cada túnel tem um Selo (parede de deepslate reforçado com
 * uma magnetita no meio) que só abre com a chave da câmara de antes. A chave de cada câmara vem de um desafio:
 * GUARDIAO (um monstro forte que a derruba), ALTAR (tocar o sino chama três ondas) ou ESCONDIDA (num baú no fim de uma
 * passagem atrás de uma parede rachada, a única coisa que dá para quebrar na Fenda). Ainda há salas de tesouro.
 * Cada tema tem a sua paleta, decoração, luz e bioma (cor da névoa, partículas e música).
 */
public final class FendaGerador {
    private FendaGerador() {}

    /**
     * Como se ganha a chave do selo de cada câmara. RELOGIO: três ponteiros para pôr na hora escrita numa inscrição escondida.
     * BRASEIROS: acender todos ao mesmo tempo (cada um apaga depois de alguns segundos). RITUAL: ficar no círculo do altar
     * enquanto os monstros vêm. ESPECTRO: acertar três golpes numa criatura que foge com a chave.
     */
    public enum Desafio { GUARDIAO, ALTAR, ESCONDIDA, RELOGIO, BRASEIROS, RITUAL, ESPECTRO, CHEFE }

    public record Tema(String id, String nome, String bioma, BlockState[] parede, BlockState[] chao, BlockState[] teto,
                       BlockState rachado, BlockState selo, BlockState pedestal, String[] monstros, String[] fortes) {}

    private static BlockState b(Block x) { return x.defaultBlockState(); }

    public static final Tema[] TEMAS = {
            new Tema("cristal", "Caverna de Cristal", "frxworld:fenda_cristal",
                    new BlockState[]{b(Blocks.DEEPSLATE), b(Blocks.TUFF), b(Blocks.DEEPSLATE), b(Blocks.CALCITE), b(Blocks.SMOOTH_BASALT)},
                    new BlockState[]{b(Blocks.DEEPSLATE), b(Blocks.TUFF), b(Blocks.CALCITE)},
                    new BlockState[]{b(Blocks.DEEPSLATE), b(Blocks.AMETHYST_BLOCK), b(Blocks.TUFF)},
                    b(Blocks.CRACKED_DEEPSLATE_BRICKS), b(Blocks.REINFORCED_DEEPSLATE), b(Blocks.POLISHED_DEEPSLATE),
                    new String[]{"minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:witch"},
                    new String[]{"minecraft:vindicator", "minecraft:wither_skeleton"}),
            new Tema("gelo", "Abismo Congelado", "frxworld:fenda_gelo",
                    new BlockState[]{b(Blocks.PACKED_ICE), b(Blocks.SNOW_BLOCK), b(Blocks.BLUE_ICE), b(Blocks.PACKED_ICE)},
                    new BlockState[]{b(Blocks.SNOW_BLOCK), b(Blocks.PACKED_ICE), b(Blocks.SNOW_BLOCK)},
                    new BlockState[]{b(Blocks.PACKED_ICE), b(Blocks.BLUE_ICE)},
                    b(Blocks.CRACKED_STONE_BRICKS), b(Blocks.REINFORCED_DEEPSLATE), b(Blocks.CHISELED_STONE_BRICKS),
                    new String[]{"minecraft:stray", "minecraft:zombie", "minecraft:spider", "minecraft:skeleton"},
                    new String[]{"minecraft:stray", "minecraft:vindicator"}),
            new Tema("fungos", "Selva de Fungos", "frxworld:fenda_fungos",
                    new BlockState[]{b(Blocks.MOSS_BLOCK), b(Blocks.ROOTED_DIRT), b(Blocks.DEEPSLATE), b(Blocks.MOSS_BLOCK), b(Blocks.MUD)},
                    new BlockState[]{b(Blocks.MOSS_BLOCK), b(Blocks.MYCELIUM), b(Blocks.MOSS_BLOCK)},
                    new BlockState[]{b(Blocks.MOSS_BLOCK), b(Blocks.ROOTED_DIRT)},
                    b(Blocks.CRACKED_DEEPSLATE_TILES), b(Blocks.REINFORCED_DEEPSLATE), b(Blocks.MOSSY_STONE_BRICKS),
                    new String[]{"minecraft:zombie", "minecraft:spider", "minecraft:cave_spider", "minecraft:witch", "minecraft:creeper"},
                    new String[]{"minecraft:vindicator", "minecraft:evoker"}),
            new Tema("cinzas", "Fornalha Vulcânica", "frxworld:fenda_cinzas",
                    new BlockState[]{b(Blocks.BASALT), b(Blocks.BLACKSTONE), b(Blocks.SMOOTH_BASALT), b(Blocks.BLACKSTONE)},
                    new BlockState[]{b(Blocks.BLACKSTONE), b(Blocks.BASALT), b(Blocks.BLACKSTONE)},
                    new BlockState[]{b(Blocks.BASALT), b(Blocks.BLACKSTONE)},
                    b(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS), b(Blocks.REINFORCED_DEEPSLATE), b(Blocks.POLISHED_BLACKSTONE),
                    new String[]{"minecraft:husk", "minecraft:magma_cube", "minecraft:blaze", "minecraft:skeleton"},
                    new String[]{"minecraft:wither_skeleton", "minecraft:blaze"}),
            new Tema("abismo", "Abismo de Sculk", "frxworld:fenda_abismo",
                    new BlockState[]{b(Blocks.DEEPSLATE), b(Blocks.SCULK), b(Blocks.COBBLED_DEEPSLATE), b(Blocks.DEEPSLATE)},
                    new BlockState[]{b(Blocks.SCULK), b(Blocks.DEEPSLATE_TILES), b(Blocks.SCULK)},
                    new BlockState[]{b(Blocks.DEEPSLATE), b(Blocks.SCULK)},
                    b(Blocks.CRACKED_DEEPSLATE_TILES), b(Blocks.REINFORCED_DEEPSLATE), b(Blocks.CHISELED_DEEPSLATE),
                    new String[]{"minecraft:zombie", "minecraft:skeleton", "minecraft:creeper", "minecraft:husk"},
                    new String[]{"minecraft:wither_skeleton", "minecraft:vindicator"}),
            new Tema("ruinas", "Ruínas Esquecidas", "frxworld:fenda_ruinas",
                    new BlockState[]{b(Blocks.STONE_BRICKS), b(Blocks.MOSSY_STONE_BRICKS), b(Blocks.ANDESITE), b(Blocks.STONE_BRICKS), b(Blocks.MOSSY_COBBLESTONE)},
                    new BlockState[]{b(Blocks.STONE_BRICKS), b(Blocks.MOSSY_STONE_BRICKS), b(Blocks.POLISHED_ANDESITE)},
                    new BlockState[]{b(Blocks.STONE_BRICKS), b(Blocks.MOSSY_STONE_BRICKS)},
                    b(Blocks.CRACKED_STONE_BRICKS), b(Blocks.REINFORCED_DEEPSLATE), b(Blocks.CHISELED_STONE_BRICKS),
                    new String[]{"minecraft:husk", "minecraft:skeleton", "minecraft:drowned", "minecraft:pillager"},
                    new String[]{"minecraft:vindicator", "minecraft:evoker"}),
    };

    public static final class Camara {
        public final int indice;
        public final BlockPos centro;
        public final int raio, altura;
        public Desafio desafio;
        public final List<BlockPos> chao = new ArrayList<>();
        public BlockPos altar, rachado, bauChave;
        /** Relógio: os três ponteiros. Braseiros: cada braseiro. */
        public final List<BlockPos> pontos = new ArrayList<>();
        /** Relógio: onde fica a inscrição com a hora certa (perto de uma parede, longe do altar). */
        public BlockPos pista;
        Camara(int indice, BlockPos centro, int raio, int altura) { this.indice = indice; this.centro = centro; this.raio = raio; this.altura = altura; }
        public boolean perto(double x, double y, double z, double folga) {
            double dx = x - centro.getX(), dz = z - centro.getZ(), dy = y - centro.getY();
            return dx * dx + dz * dz <= (raio + folga) * (raio + folga) && dy > -6 && dy < altura + 8;
        }
    }

    public static final class Selo {
        public final int indice;
        public final LongArrayList blocos = new LongArrayList();
        public BlockPos fechadura, placa;
        Selo(int indice) { this.indice = indice; }
    }

    public static final class Plano {
        public final Tema tema;
        public final long semente;
        public final BlockPos origem;
        public final Long2ObjectOpenHashMap<BlockState> blocos = new Long2ObjectOpenHashMap<>();
        public final List<Camara> camaras = new ArrayList<>();
        public final List<Selo> selos = new ArrayList<>();
        public final List<BlockPos> baus = new ArrayList<>();
        public BlockPos chegada, portal;
        /** Só para o teste: o ar e as passagens (selos e paredes rachadas). */
        final LongOpenHashSet ar = new LongOpenHashSet(), passagem = new LongOpenHashSet(), rachados = new LongOpenHashSet();
        Plano(Tema tema, long semente, BlockPos origem) { this.tema = tema; this.semente = semente; this.origem = origem; }
        public Camara arena() { return camaras.get(camaras.size() - 1); }
    }

    // ------------------------------------------------------------------ ruído

    private static double hash(long s, int x, int y, int z) {
        long h = s ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h = (h ^ (h >>> 33)) * 0xff51afd7ed558ccdL;
        h = (h ^ (h >>> 33)) * 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return ((h >>> 11) * 0x1.0p-53) * 2 - 1;
    }

    private static double suave(double t) { return t * t * (3 - 2 * t); }

    /** Ruído de valor 3D suave em [-1, 1]. */
    static double ruido(long s, double x, double y, double z) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        double fx = suave(x - x0), fy = suave(y - y0), fz = suave(z - z0);
        double r = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = (i >> 1) & 1, dz = (i >> 2) & 1;
            r += hash(s, x0 + dx, y0 + dy, z0 + dz) * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
        }
        return r;
    }

    private static double ruido2(long s, double x, double y, double z) { return ruido(s, x, y, z) * 0.65 + ruido(s + 7, x * 2.1, y * 2.1, z * 2.1) * 0.35; }

    private static long k(int x, int y, int z) { return BlockPos.asLong(x, y, z); }

    // ------------------------------------------------------------------ geração

    public static Plano gerar(long semente, int rank, boolean vermelho, BlockPos origem) {
        Random rnd = new Random(semente);
        Tema tema = TEMAS[rnd.nextInt(TEMAS.length)];
        Plano pl = new Plano(tema, semente, origem);
        int camaras = vermelho ? 11 : 9;   // 10 etapas no azul (12 no vermelho): 9 (ou 11) câmaras e a arena do chefão

        // 1) câmaras num passeio aleatório, sem encostar umas nas outras
        double ang = rnd.nextDouble() * Math.PI * 2;
        BlockPos c = origem;
        for (int i = 0; i <= camaras; i++) {
            boolean arena = i == camaras;
            int raio = arena ? 20 + rnd.nextInt(5) : 10 + rnd.nextInt(7), alt = arena ? 18 + rnd.nextInt(5) : 8 + rnd.nextInt(6);
            if (i > 0) {
                Camara ant = pl.camaras.get(i - 1);
                BlockPos achado = null;
                for (int t = 0; t < 40 && achado == null; t++) {
                    double a = ang + (rnd.nextDouble() - 0.5) * (t < 20 ? 2.2 : 5.5);
                    double d = ant.raio + raio + 14 + rnd.nextInt(12);
                    BlockPos cand = ant.centro.offset((int) Math.round(Math.cos(a) * d), rnd.nextInt(9) - 4, (int) Math.round(Math.sin(a) * d));
                    boolean livre = true;
                    for (int j = 0; j < pl.camaras.size() - 1; j++) {
                        Camara o = pl.camaras.get(j);
                        if (horiz(o.centro, cand) < o.raio + raio + 10) { livre = false; break; }
                    }
                    if (livre) { achado = cand; ang = a; }
                }
                if (achado == null) achado = ant.centro.offset((int) Math.round(Math.cos(ang) * (ant.raio + raio + 16)), 0, (int) Math.round(Math.sin(ang) * (ant.raio + raio + 16)));
                c = achado;
            }
            pl.camaras.add(new Camara(i, c, raio, alt));
        }
        for (Camara cm : pl.camaras) cavarCamara(pl, cm, rnd);

        // 2) túneis entre câmaras seguidas, com o selo perto da saída de cada uma
        List<double[][]> tuneis = new ArrayList<>();
        for (int i = 0; i < camaras; i++) tuneis.add(cavarTunel(pl, pl.camaras.get(i).centro, pl.camaras.get(i + 1).centro, 2.4, rnd));

        // 3) desafios das chaves e passagens escondidas
        for (int i = 0; i < pl.camaras.size(); i++) {
            Camara cm = pl.camaras.get(i);
            if (i == camaras) { cm.desafio = Desafio.CHEFE; continue; }
            int r = rnd.nextInt(100);
            cm.desafio = r < 24 ? Desafio.GUARDIAO : r < 40 ? Desafio.ALTAR : r < 55 ? Desafio.ESCONDIDA : r < 67 ? Desafio.RELOGIO : r < 79 ? Desafio.BRASEIROS : r < 90 ? Desafio.RITUAL : Desafio.ESPECTRO;
            if (cm.desafio == Desafio.ESCONDIDA && !passagemLateral(pl, cm, rnd, true)) cm.desafio = Desafio.GUARDIAO;
        }
        int tesouros = 1 + rnd.nextInt(2) + (vermelho ? 1 : 0);
        for (int t = 0; t < tesouros; t++) passagemLateral(pl, pl.camaras.get(1 + rnd.nextInt(Math.max(1, camaras - 1))), rnd, false);

        // 4) selos (antes da casca: viram blocos, não ar)
        for (int i = 0; i < camaras; i++) selo(pl, i, tuneis.get(i));

        // 5) chegada e portal de saída na primeira câmara
        Camara inicio = pl.camaras.get(0);
        int y0 = inicio.centro.getY();
        pl.portal = inicio.centro.offset(-2, 0, -2);
        pl.chegada = inicio.centro.offset(0, 0, 2);
        for (int dx = -2; dx <= 5; dx++) for (int dz = -2; dz <= 5; dz++) {   // até a chegada (2 blocos à frente do portal): nunca cai em rocha
            int x = pl.portal.getX() + dx, z = pl.portal.getZ() + dz;
            for (int y = y0; y < y0 + 8; y++) pl.ar.add(k(x, y, z));
            pl.ar.remove(k(x, y0 - 1, z));
        }

        // 6) casca: paredes, chão e teto em volta de todo o ar
        casca(pl);
        for (Selo s : pl.selos) for (int i = 0; i < s.blocos.size(); i++) pl.blocos.put(s.blocos.getLong(i), tema.selo());
        for (Selo s : pl.selos) pl.blocos.put(s.fechadura.asLong(), b(Blocks.LODESTONE));
        if (!vermelho) moldura(pl, pl.portal, br.com.frxcode.frxworld.blocos.Blocos.FENDA_PORTAL_AZUL::get);

        // 7) decoração, luzes, altares e baús
        decorar(pl, rnd);
        for (Camara cm : pl.camaras) {
            List<BlockPos> chao = chaoLivre(pl, cm);
            java.util.Collections.shuffle(chao, rnd);
            for (int i = 0; i < Math.min(90, chao.size()); i++) cm.chao.add(chao.get(i));
            if (cm.desafio == Desafio.ALTAR && !cm.chao.isEmpty()) {
                BlockPos a = maisPerto(cm.chao, cm.centro);
                cm.altar = a;
                pl.blocos.put(a.asLong(), tema.pedestal());
                pl.blocos.put(a.above().asLong(), Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR)
                        .setValue(BellBlock.FACING, Direction.NORTH));
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos v = a.relative(d, 2);
                    if (pl.ar.contains(v.asLong()) && !pl.blocos.containsKey(v.asLong()))
                        pl.blocos.put(v.asLong(), Blocks.SOUL_CAMPFIRE.defaultBlockState());
                }
                cm.chao.removeIf(p -> p.distSqr(a) < 9);
            }
            if ((cm.desafio == Desafio.RELOGIO || cm.desafio == Desafio.BRASEIROS || cm.desafio == Desafio.RITUAL || cm.desafio == Desafio.ESPECTRO) && !montarDesafio(pl, cm))
                cm.desafio = Desafio.GUARDIAO;   // a câmara não tem chão para as peças: vira câmara de guardião
            if (cm.indice > 0 && cm.desafio != Desafio.CHEFE && rnd.nextInt(100) < (vermelho ? 70 : 45)) {
                BlockPos bau = pertoDaParede(pl, cm.chao);
                if (bau != null) { pl.baus.add(bau); cm.chao.remove(bau); }
            }
        }
        // a chegada sempre livre
        pl.blocos.remove(pl.chegada.asLong());
        pl.blocos.remove(pl.chegada.above().asLong());
        // passagem escondida que acabou encostando em outro vão (dá para chegar ao baú sem quebrar a parede):
        // a câmara passa a ter guardião e o baú vira um baú de tesouro comum
        LongOpenHashSet semRachar = alcance(pl, true, false);
        for (Camara cm : pl.camaras)
            if (cm.bauChave != null && semRachar.contains(cm.bauChave.asLong())) {
                pl.baus.add(cm.bauChave);
                cm.bauChave = null;
                cm.rachado = null;
                cm.desafio = Desafio.GUARDIAO;
            }
        // o contrário também acontece (raro): a salinha do baú ficou isolada e nem quebrando a parede se chega nela.
        // Sem isto a fenda não teria como ser terminada; a câmara passa a ter guardião, que carrega a chave.
        LongOpenHashSet comTudo = alcance(pl, true, true);
        for (Camara cm : pl.camaras)
            if (cm.bauChave != null && !comTudo.contains(cm.bauChave.asLong())) {
                br.com.frxcode.frxworld.FrxWorld.LOG.warn("Fenda: baú da chave da câmara {} isolado (semente {}); a câmara virou de guardião.", cm.indice, semente);
                cm.bauChave = null;
                cm.rachado = null;
                cm.desafio = Desafio.GUARDIAO;
            }
        return pl;
    }

    private static double horiz(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static void cavarCamara(Plano pl, Camara cm, Random rnd) {
        long s = pl.semente + cm.indice * 131L;
        int lobos = cm.desafio == Desafio.CHEFE || cm.raio >= 17 ? 1 : 1 + rnd.nextInt(3);
        int cx = cm.centro.getX(), cy = cm.centro.getY(), cz = cm.centro.getZ();
        for (int l = 0; l < lobos; l++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            int off = l == 0 ? 0 : (int) (cm.raio * 0.45);
            int ox = (int) Math.round(Math.cos(a) * off), oz = (int) Math.round(Math.sin(a) * off);
            double rx = cm.raio * (l == 0 ? 1 : 0.55) * (0.85 + rnd.nextDouble() * 0.3), rz = cm.raio * (l == 0 ? 1 : 0.55) * (0.85 + rnd.nextDouble() * 0.3);
            double h = cm.altura * (l == 0 ? 1 : 0.75);
            for (int x = (int) (cx + ox - rx - 4); x <= cx + ox + rx + 4; x++)
                for (int z = (int) (cz + oz - rz - 4); z <= cz + oz + rz + 4; z++) {
                    double dx = (x - cx - ox) / rx, dz = (z - cz - oz) / rz;
                    double e = dx * dx + dz * dz + ruido2(s, x * 0.09, 0, z * 0.09) * 0.32;
                    if (e >= 1) continue;
                    int piso = cy + (int) Math.round(Math.max(0, ruido(s + 3, x * 0.12, 0, z * 0.12)) * 1.6);
                    double teto = h * Math.sqrt(1 - e) * (0.78 + 0.22 * ruido(s + 5, x * 0.1, 1, z * 0.1)) + 1.5;
                    if (teto < 2.6) continue;
                    for (int y = piso; y < piso + teto; y++) pl.ar.add(k(x, y, z));
                }
        }
    }

    /** Túnel curvo (Bézier) de a até b, com chão; devolve os pontos do eixo [x, y(do chão), z]. */
    private static double[][] cavarTunel(Plano pl, BlockPos a, BlockPos b, double raioBase, Random rnd) {
        double ax = a.getX() + 0.5, ay = a.getY(), az = a.getZ() + 0.5, bx = b.getX() + 0.5, by = b.getY(), bz = b.getZ() + 0.5;
        double len = Math.sqrt((bx - ax) * (bx - ax) + (bz - az) * (bz - az));
        double px = -(bz - az) / Math.max(1, len), pz = (bx - ax) / Math.max(1, len), curva = (rnd.nextDouble() - 0.5) * len * 0.6;
        double mx = (ax + bx) / 2 + px * curva, mz = (az + bz) / 2 + pz * curva, my = (ay + by) / 2;
        int passos = (int) (len * 2.5) + 2;
        double[][] eixo = new double[passos + 1][];
        long s = pl.semente + (long) a.getX() * 31 + b.getZ();
        for (int i = 0; i <= passos; i++) {
            double t = i / (double) passos, u = 1 - t;
            double x = u * u * ax + 2 * u * t * mx + t * t * bx, z = u * u * az + 2 * u * t * mz + t * t * bz, y = u * u * ay + 2 * u * t * my + t * t * by;
            eixo[i] = new double[]{x, Math.round(y), z};
            double r = raioBase + 0.7 * ruido(s, t * 6, 0, 0);
            int r0 = (int) Math.ceil(r);
            for (int dx = -r0; dx <= r0; dx++) for (int dz = -r0; dz <= r0; dz++) for (int dy = 0; dy <= r0 * 2; dy++) {
                double cy = r * 0.95;
                double ddx = dx, ddz = dz, ddy = dy - cy;
                if (ddx * ddx + ddz * ddz + ddy * ddy * 0.8 <= r * r) pl.ar.add(k((int) Math.floor(x + dx), (int) Math.round(y) + dy, (int) Math.floor(z + dz)));
            }
        }
        return eixo;
    }

    /** Passagem lateral saindo de uma câmara: termina numa salinha. Escondida = tapada por parede rachada, com a chave num baú. */
    private static boolean passagemLateral(Plano pl, Camara cm, Random rnd, boolean escondida) {
        for (int t = 0; t < 24; t++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double comp = cm.raio + 11 + rnd.nextInt(6);
            BlockPos fim = cm.centro.offset((int) Math.round(Math.cos(a) * comp), rnd.nextInt(3) - 1, (int) Math.round(Math.sin(a) * comp));
            boolean livre = true;
            for (Camara o : pl.camaras) if (o != cm && horiz(o.centro, fim) < o.raio + 8) { livre = false; break; }
            // não pode cair em cima de um túnel: o ponto do meio e o fim têm que estar em rocha (fora do ar)
            BlockPos meio = cm.centro.offset((int) Math.round(Math.cos(a) * (cm.raio + 5)), 1, (int) Math.round(Math.sin(a) * (cm.raio + 5)));
            for (int dx = -4; dx <= 4 && livre; dx += 2) for (int dz = -4; dz <= 4 && livre; dz += 2)
                if (pl.ar.contains(k(fim.getX() + dx, fim.getY() + 1, fim.getZ() + dz)) || pl.ar.contains(k(meio.getX() + dx / 2, meio.getY(), meio.getZ() + dz / 2))) livre = false;
            if (!livre) continue;
            LongOpenHashSet antes = new LongOpenHashSet(pl.ar);
            double[][] eixo = cavarTunel(pl, cm.centro, fim, 1.6, rnd);
            // salinha no fim
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = 0; dy < 4; dy++)
                if (dx * dx + dz * dz <= 16 - dy) pl.ar.add(k(fim.getX() + dx, fim.getY() + dy, fim.getZ() + dz));
            BlockPos bau = fim.offset((int) Math.signum(Math.cos(a)) * 2, 0, (int) Math.signum(Math.sin(a)) * 2);
            pl.ar.add(bau.asLong());
            if (escondida) {
                // a parede rachada fica no primeiro ponto do túnel que já saiu da câmara
                int ini = -1;
                for (int i = 0; i < eixo.length; i++) {
                    long p = k((int) Math.floor(eixo[i][0]), (int) eixo[i][1] + 1, (int) Math.floor(eixo[i][2]));
                    if (!antes.contains(p)) { ini = i; break; }
                }
                if (ini < 0) continue;
                int alvo = Math.min(eixo.length - 2, ini + 5);
                double cx = eixo[alvo][0], cy = eixo[alvo][1], cz = eixo[alvo][2];
                double dirX = eixo[alvo + 1][0] - eixo[alvo - 1][0], dirZ = eixo[alvo + 1][2] - eixo[alvo - 1][2];
                double nd = Math.max(1e-6, Math.sqrt(dirX * dirX + dirZ * dirZ));
                dirX /= nd; dirZ /= nd;
                Camara dona = cm;
                int n = 0;
                for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = -1; dy <= 6; dy++) {
                    int x = (int) Math.floor(cx) + dx, y = (int) cy + dy, z = (int) Math.floor(cz) + dz;
                    long p = k(x, y, z);
                    if (!pl.ar.contains(p) || antes.contains(p)) continue;
                    double ddx = x + 0.5 - cx, ddz = z + 0.5 - cz, ao = ddx * dirX + ddz * dirZ;
                    if (Math.abs(ao) > 1.0 || ddx * ddx + ddz * ddz - ao * ao > 12) continue;
                    pl.ar.remove(p); pl.rachados.add(p); pl.blocos.put(p, pl.tema.rachado()); n++;
                }
                if (n == 0) continue;
                dona.rachado = new BlockPos((int) Math.floor(cx), (int) cy + 1, (int) Math.floor(cz));
                dona.bauChave = bau;
            } else {
                pl.baus.add(bau);
            }
            return true;
        }
        return false;
    }

    private static void selo(Plano pl, int indice, double[][] eixo) {
        Camara de = pl.camaras.get(indice);
        // ponto do eixo logo depois de sair da câmara
        int i0 = 0;
        for (int i = 0; i < eixo.length; i++) {
            double dx = eixo[i][0] - de.centro.getX(), dz = eixo[i][2] - de.centro.getZ();
            if (dx * dx + dz * dz > (de.raio * 1.25 + 3) * (de.raio * 1.25 + 3)) { i0 = i; break; }
        }
        i0 = Math.min(eixo.length - 2, Math.max(1, i0));
        double cx = eixo[i0][0], cy = eixo[i0][1], cz = eixo[i0][2];
        double dx = eixo[i0 + 1][0] - eixo[i0 - 1][0], dz = eixo[i0 + 1][2] - eixo[i0 - 1][2];
        double n = Math.max(1e-6, Math.sqrt(dx * dx + dz * dz));
        dx /= n; dz /= n;
        Selo s = new Selo(indice);
        long melhor = Long.MIN_VALUE; double melhorD = 1e9;
        for (int ox = -5; ox <= 5; ox++) for (int oz = -5; oz <= 5; oz++) for (int oy = -1; oy <= 7; oy++) {
            int x = (int) Math.floor(cx) + ox, y = (int) cy + oy, z = (int) Math.floor(cz) + oz;
            long p = k(x, y, z);
            if (!pl.ar.contains(p)) continue;
            double rx = x + 0.5 - cx, rz = z + 0.5 - cz;
            double ao = rx * dx + rz * dz;
            if (Math.abs(ao) > 1.0) continue;
            if (rx * rx + rz * rz - ao * ao > 25) continue;
            pl.ar.remove(p); pl.passagem.add(p); s.blocos.add(p);
            if (ao < -0.2) {   // face virada para a câmara de onde se vem: a fechadura fica aí, na altura do peito
                double d = Math.abs(y - (cy + 1.5)) * 2 + Math.sqrt(rx * rx + rz * rz - ao * ao);
                if (d < melhorD) { melhorD = d; melhor = p; }
            }
        }
        if (s.blocos.isEmpty()) return;
        if (melhor == Long.MIN_VALUE) melhor = s.blocos.getLong(0);
        s.blocos.rem(melhor);
        s.fechadura = BlockPos.of(melhor);
        s.placa = BlockPos.containing(s.fechadura.getX() + 0.5 - dx * 1.6, s.fechadura.getY() + 1.6, s.fechadura.getZ() + 0.5 - dz * 1.6);
        pl.passagem.add(melhor);
        pl.selos.add(s);
    }

    private static void casca(Plano pl) {
        Tema t = pl.tema;
        long s = pl.semente + 99;
        LongOpenHashSet c1 = new LongOpenHashSet();
        Direction[] dirs = Direction.values();
        // selos e paredes rachadas viram ar quando abertos: a casca precisa cobrir em volta deles também
        LongOpenHashSet oco = new LongOpenHashSet(pl.ar);
        oco.addAll(pl.passagem);
        oco.addAll(pl.rachados);
        oco.forEach((long p) -> {
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            for (Direction d : dirs) {
                long q = k(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                if (!pl.ar.contains(q) && !pl.passagem.contains(q) && !pl.rachados.contains(q)) c1.add(q);
            }
        });
        LongOpenHashSet c2 = new LongOpenHashSet();
        c1.forEach((long p) -> {
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            for (Direction d : dirs) {
                long q = k(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                if (!pl.ar.contains(q) && !c1.contains(q) && !pl.passagem.contains(q) && !pl.rachados.contains(q)) c2.add(q);
            }
        });
        LongOpenHashSet todos = new LongOpenHashSet(c1);
        todos.addAll(c2);
        todos.forEach((long p) -> {
            if (pl.blocos.containsKey(p)) return;
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            BlockState[] pal = pl.ar.contains(k(x, y + 1, z)) ? t.chao() : pl.ar.contains(k(x, y - 1, z)) ? t.teto() : t.parede();
            double r = (ruido(s, x * 0.13, y * 0.13, z * 0.13) + 1) / 2;
            pl.blocos.put(p, pal[Math.min(pal.length - 1, (int) (r * pal.length))]);
        });
    }

    private static void moldura(Plano pl, BlockPos base, Supplier<Block> portal) {
        for (int dx = 0; dx <= 5; dx++) for (int dy = 0; dy <= 6; dy++) {
            boolean borda = dx == 0 || dx == 5 || dy == 0 || dy == 6;
            BlockPos p = base.offset(dx, dy, 0);
            pl.blocos.put(p.asLong(), borda ? b(Blocks.OBSIDIAN) : b(portal.get()));
        }
        pl.blocos.put(base.offset(0, 7, 0).asLong(), b(Blocks.SOUL_LANTERN));
        pl.blocos.put(base.offset(5, 7, 0).asLong(), b(Blocks.SOUL_LANTERN));
    }

    private static boolean livre(Plano pl, long p) { return pl.ar.contains(p) && !pl.blocos.containsKey(p); }

    private static boolean solido(Plano pl, long p) { BlockState s = pl.blocos.get(p); return s != null && s.canOcclude(); }

    private static List<BlockPos> chaoLivre(Plano pl, Camara cm) {
        List<BlockPos> l = new ArrayList<>();
        int r = cm.raio + 3;
        for (int x = cm.centro.getX() - r; x <= cm.centro.getX() + r; x++)
            for (int z = cm.centro.getZ() - r; z <= cm.centro.getZ() + r; z++)
                for (int y = cm.centro.getY() - 2; y <= cm.centro.getY() + 4; y++) {
                    long p = k(x, y, z);
                    if (livre(pl, p) && livre(pl, k(x, y + 1, z)) && solido(pl, k(x, y - 1, z)) && cm.perto(x, y, z, 0)) l.add(new BlockPos(x, y, z));
                }
        l.removeIf(p -> pl.portal != null && Math.abs(p.getX() - pl.portal.getX() - 2) < 5 && Math.abs(p.getZ() - pl.portal.getZ()) < 4 && pl.camaras.get(0) == cm);
        return l;
    }

    private static BlockPos maisPerto(List<BlockPos> l, BlockPos alvo) {
        BlockPos m = l.get(0);
        for (BlockPos p : l) if (p.distSqr(alvo) < m.distSqr(alvo)) m = p;
        return m;
    }

    /** Um bloco de chão livre para pôr uma peça de desafio: ar, sem nada já posto, com chão firme embaixo. */
    private static boolean lugarDePeca(Plano pl, BlockPos v) {
        return pl.ar.contains(v.asLong()) && !pl.blocos.containsKey(v.asLong()) && solido(pl, v.below().asLong()) && pl.ar.contains(v.above().asLong());
    }

    /**
     * Põe na câmara as peças do desafio novo (altar no meio; ponteiros do relógio ou braseiros em volta) e tira esses
     * lugares da lista de chão livre. Devolve false, sem pôr nada, se a câmara não tem lugar para todas as peças.
     */
    private static boolean montarDesafio(Plano pl, Camara cm) {
        if (cm.chao.size() < 12) return false;
        BlockPos a = maisPerto(cm.chao, cm.centro);
        if (!solido(pl, a.below().asLong())) return false;
        List<BlockPos> pecas = new ArrayList<>();
        if (cm.desafio == Desafio.RELOGIO) {
            for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos v = a.relative(d, 2); if (pecas.size() < 3 && lugarDePeca(pl, v)) pecas.add(v); }
            if (pecas.size() < 3) return false;
            BlockPos pista = null;
            double longe = 36;   // a inscrição fica a pelo menos 6 blocos do altar, encostada numa parede
            for (BlockPos p : cm.chao) {
                boolean parede = false;
                for (Direction d : Direction.Plane.HORIZONTAL) if (solido(pl, p.relative(d).asLong())) parede = true;
                if (parede && p.distSqr(a) > longe) { longe = p.distSqr(a); pista = p; }
            }
            if (pista == null) return false;
            cm.pista = pista;
        } else if (cm.desafio == Desafio.BRASEIROS) {
            for (Direction d : Direction.Plane.HORIZONTAL)
                for (int k = Math.max(3, Math.min(8, cm.raio - 4)); k >= 3; k--) { BlockPos v = a.relative(d, k); if (lugarDePeca(pl, v)) { pecas.add(v); break; } }
            if (pecas.size() < 3) return false;
        }
        cm.altar = a;
        if (cm.desafio != Desafio.ESPECTRO) {
            pl.blocos.put(a.asLong(), pl.tema.pedestal());
            if (cm.desafio == Desafio.RITUAL && pl.ar.contains(a.above().asLong()) && !pl.blocos.containsKey(a.above().asLong())) pl.blocos.put(a.above().asLong(), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        for (BlockPos v : pecas) {
            pl.blocos.put(v.asLong(), cm.desafio == Desafio.RELOGIO ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                    : Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
            cm.pontos.add(v);
        }
        final BlockPos pistaFinal = cm.pista;
        cm.chao.removeIf(p -> p.distSqr(a) < (cm.desafio == Desafio.RITUAL ? 16 : 4) || cm.pontos.contains(p) || p.equals(pistaFinal));
        return true;
    }

    private static BlockPos pertoDaParede(Plano pl, List<BlockPos> chao) {
        for (BlockPos p : chao)
            for (Direction d : Direction.Plane.HORIZONTAL)
                if (solido(pl, p.relative(d).asLong())) return p;
        return null;
    }

    // ------------------------------------------------------------------ decoração

    private static void decorar(Plano pl, Random rnd) {
        Tema t = pl.tema;
        LongArrayList chao = new LongArrayList(), teto = new LongArrayList(), paredes = new LongArrayList();
        pl.ar.forEach((long p) -> {
            if (pl.blocos.containsKey(p)) return;
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            if (solido(pl, k(x, y - 1, z))) chao.add(p);
            else if (solido(pl, k(x, y + 1, z))) teto.add(p);
            else for (Direction d : Direction.Plane.HORIZONTAL) if (solido(pl, k(x + d.getStepX(), y, z + d.getStepZ()))) { paredes.add(p); break; }
        });
        // perto da chegada e dos selos não decora (ninguém tropeça no caminho)
        LongOpenHashSet reservado = new LongOpenHashSet();
        List<BlockPos> centros = new ArrayList<>();
        centros.add(pl.chegada);
        for (Selo s : pl.selos) centros.add(s.fechadura);
        for (Camara cm : pl.camaras) if (cm.bauChave != null) centros.add(cm.bauChave);
        centros.addAll(pl.baus);
        for (BlockPos c : centros) for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = -1; dy <= 3; dy++) reservado.add(k(c.getX() + dx, c.getY() + dy, c.getZ() + dz));

        Random r = new Random(pl.semente ^ 0x5DEECE66DL);
        for (int i = 0; i < chao.size(); i++) {
            long p = chao.getLong(i);
            if (reservado.contains(p) || !livre(pl, p)) continue;
            decorarChao(pl, t, p, r);
        }
        for (int i = 0; i < teto.size(); i++) {
            long p = teto.getLong(i);
            if (reservado.contains(p) || !livre(pl, p)) continue;
            decorarTeto(pl, t, p, r);
        }
        for (int i = 0; i < paredes.size(); i++) {
            long p = paredes.getLong(i);
            if (reservado.contains(p) || !livre(pl, p) || r.nextInt(100) >= 3) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                long q = k(BlockPos.getX(p) + d.getStepX(), BlockPos.getY(p), BlockPos.getZ(p) + d.getStepZ());
                if (!solido(pl, q)) continue;
                BlockState luz = switch (t.id()) {
                    case "cristal" -> Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, d.getOpposite());
                    case "abismo", "cinzas" -> null;
                    default -> Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(d), true);
                };
                if (luz != null) pl.blocos.put(p, luz);
                break;
            }
        }
    }

    private static void coluna(Plano pl, long base, int dir, int max, BlockState st) {
        int x = BlockPos.getX(base), y = BlockPos.getY(base), z = BlockPos.getZ(base);
        for (int i = 0; i < max; i++) {
            long p = k(x, y + i * dir, z);
            if (!livre(pl, p)) break;
            pl.blocos.put(p, st);
        }
    }

    private static void decorarChao(Plano pl, Tema t, long p, Random r) {
        int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
        int n = r.nextInt(1000);
        switch (t.id()) {
            case "cristal" -> {
                if (n < 18) pl.blocos.put(p, Blocks.AMETHYST_CLUSTER.defaultBlockState());
                else if (n < 26) pl.blocos.put(p, Blocks.LARGE_AMETHYST_BUD.defaultBlockState());
                else if (n < 29) { coluna(pl, p, 1, 2 + r.nextInt(4), b(Blocks.AMETHYST_BLOCK)); topo(pl, x, y, z, Blocks.AMETHYST_CLUSTER.defaultBlockState()); }
                else if (n < 31) pl.blocos.put(p, b(Blocks.SEA_LANTERN));
            }
            case "gelo" -> {
                if (n < 120) pl.blocos.put(p, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + r.nextInt(2)));
                else if (n < 128) coluna(pl, p, 1, 2 + r.nextInt(4), b(Blocks.PACKED_ICE));
                else if (n < 132) pl.blocos.put(p, b(Blocks.PEARLESCENT_FROGLIGHT));
            }
            case "fungos" -> {
                if (n < 150) pl.blocos.put(p, b(Blocks.MOSS_CARPET));
                else if (n < 175) pl.blocos.put(p, r.nextBoolean() ? b(Blocks.RED_MUSHROOM) : b(Blocks.BROWN_MUSHROOM));
                else if (n < 182) pl.blocos.put(p, b(Blocks.AZALEA));
                else if (n < 186) cogumelo(pl, x, y, z, r);
                else if (n < 189) pl.blocos.put(p, b(Blocks.VERDANT_FROGLIGHT));
            }
            case "cinzas" -> {
                long baixo = k(x, y - 1, z);
                if (n < 22 && cercado(pl, x, y - 1, z)) pl.blocos.put(baixo, b(Blocks.LAVA));
                else if (n < 40) pl.blocos.put(baixo, b(Blocks.MAGMA_BLOCK));
                else if (n < 45) coluna(pl, p, 1, 30, b(Blocks.POLISHED_BASALT));
                else if (n < 52) { pl.blocos.put(baixo, b(Blocks.NETHERRACK)); pl.blocos.put(p, b(Blocks.FIRE)); }
            }
            case "abismo" -> {
                if (n < 10) pl.blocos.put(p, b(Blocks.SCULK_CATALYST));
                else if (n < 22) { pl.blocos.put(k(x, y - 1, z), b(Blocks.SOUL_SOIL)); pl.blocos.put(p, b(Blocks.SOUL_FIRE)); }
                else if (n < 26) coluna(pl, p, 1, 3 + r.nextInt(3), b(Blocks.DEEPSLATE_TILE_WALL));
                else if (n < 40) pl.blocos.put(p, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true).setValue(BlockStateProperties.CANDLES, 1 + r.nextInt(4)));
            }
            case "ruinas" -> {
                if (n < 8) coluna(pl, p, 1, 1 + r.nextInt(5), b(Blocks.STONE_BRICK_WALL));
                else if (n < 14) pl.blocos.put(p, b(Blocks.COBWEB));
                else if (n < 20) pl.blocos.put(p, Blocks.LANTERN.defaultBlockState());
                else if (n < 32) pl.blocos.put(p, b(Blocks.MOSS_CARPET));
            }
            default -> { }
        }
    }

    private static void topo(Plano pl, int x, int y, int z, BlockState st) {
        for (int i = 1; i < 8; i++) if (livre(pl, k(x, y + i, z))) { pl.blocos.put(k(x, y + i, z), st); return; }
    }

    private static boolean cercado(Plano pl, int x, int y, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState s = pl.blocos.get(k(x + d.getStepX(), y, z + d.getStepZ()));
            if (s == null || !(s.canOcclude() || s.is(Blocks.LAVA))) return false;
        }
        return solido(pl, k(x, y - 1, z));
    }

    private static void cogumelo(Plano pl, int x, int y, int z, Random r) {
        int alt = 4 + r.nextInt(3);
        for (int i = 0; i < alt; i++) if (!livre(pl, k(x, y + i, z))) return;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (!livre(pl, k(x + dx, y + alt, z + dz))) return;
        BlockState chapeu = r.nextBoolean() ? b(Blocks.RED_MUSHROOM_BLOCK) : b(Blocks.BROWN_MUSHROOM_BLOCK);
        for (int i = 0; i < alt; i++) pl.blocos.put(k(x, y + i, z), b(Blocks.MUSHROOM_STEM));
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            if (Math.abs(dx) + Math.abs(dz) < 4) pl.blocos.put(k(x + dx, y + alt, z + dz), chapeu);
        pl.blocos.put(k(x, y + alt - 1, z + 1), b(Blocks.SHROOMLIGHT));
    }

    private static void decorarTeto(Plano pl, Tema t, long p, Random r) {
        int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
        int n = r.nextInt(1000);
        switch (t.id()) {
            case "cristal" -> {
                if (n < 22) pl.blocos.put(p, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
                else if (n < 30) coluna(pl, p, -1, 1 + r.nextInt(3), b(Blocks.AMETHYST_BLOCK));
            }
            case "gelo" -> {
                if (n < 30) coluna(pl, p, -1, 1 + r.nextInt(4), b(Blocks.PACKED_ICE));
                else if (n < 40) pl.blocos.put(p, b(Blocks.SEA_LANTERN));
            }
            case "fungos" -> {
                if (n < 40) {
                    int len = 1 + r.nextInt(5);
                    for (int i = 0; i < len; i++) {
                        long q = k(x, y - i, z);
                        if (!livre(pl, q) || !livre(pl, k(x, y - i - 2, z))) break;
                        boolean ponta = i == len - 1;
                        pl.blocos.put(q, (ponta ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState().setValue(CaveVines.BERRIES, r.nextInt(3) == 0));
                    }
                } else if (n < 48) pl.blocos.put(p, b(Blocks.SPORE_BLOSSOM));
                else if (n < 60) pl.blocos.put(p, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.UP), true));
            }
            case "cinzas" -> {
                if (n < 14) pl.blocos.put(k(x, y + 1, z), b(Blocks.GLOWSTONE));
                else if (n < 22) coluna(pl, p, -1, 1 + r.nextInt(3), b(Blocks.BASALT));
            }
            case "abismo" -> {
                if (n < 14) pl.blocos.put(p, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                else if (n < 24) pl.blocos.put(k(x, y + 1, z), b(Blocks.SCULK));
            }
            case "ruinas" -> {
                if (n < 10) {
                    int len = 1 + r.nextInt(3);
                    int i = 0;
                    for (; i < len && livre(pl, k(x, y - i - 1, z)) && livre(pl, k(x, y - i - 3, z)); i++) pl.blocos.put(k(x, y - i, z), b(Blocks.CHAIN));
                    pl.blocos.put(k(x, y - i, z), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                } else if (n < 30) pl.blocos.put(p, b(Blocks.VINE).setValue(BlockStateProperties.UP, true));
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ teste

    /**
     * Confere um plano: da chegada, passando por selos e paredes rachadas, dá para chegar em todas as câmaras, na arena e
     * nos baús das chaves; e só pelo ar (selos fechados) não dá para sair da primeira câmara. Devolve "" se está tudo certo.
     */
    public static String conferir(Plano pl) {
        if (pl.selos.size() != pl.camaras.size() - 1) return "selos: " + pl.selos.size() + " para " + (pl.camaras.size() - 1) + " túneis";
        // casca fechada: todo vão (ar, selo ou parede rachada, que viram ar depois) só encosta em vão ou em bloco
        LongOpenHashSet oco = new LongOpenHashSet(pl.ar);
        oco.addAll(pl.passagem);
        oco.addAll(pl.rachados);
        for (long p : oco) {
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            for (Direction d : Direction.values()) {
                long q = k(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                if (!oco.contains(q) && !pl.blocos.containsKey(q)) return "buraco na casca em " + (x + d.getStepX()) + " " + (y + d.getStepY()) + " " + (z + d.getStepZ());
            }
        }
        LongOpenHashSet comPassagem = alcance(pl, true, true), soSelos = alcance(pl, true, false), soAr = alcance(pl, false, false);
        for (Camara cm : pl.camaras) {
            boolean chega = false;
            for (int dy = 0; dy < 4 && !chega; dy++) chega = comPassagem.contains(cm.centro.above(dy).asLong());
            if (!chega && !cm.chao.isEmpty()) chega = comPassagem.contains(cm.chao.get(0).asLong());
            if (!chega) return "câmara " + cm.indice + " inalcançável";
            if (cm.bauChave != null && !comPassagem.contains(cm.bauChave.asLong())) return "baú da chave da câmara " + cm.indice + " inalcançável";
            if (cm.bauChave != null && soSelos.contains(cm.bauChave.asLong())) return "a passagem escondida da câmara " + cm.indice + " está aberta";
        }
        Camara segunda = pl.camaras.get(1);
        if (!segunda.chao.isEmpty() && soAr.contains(segunda.chao.get(0).asLong())) return "a câmara 2 abre sem chave (selo vazado)";
        return "";
    }

    private static LongOpenHashSet alcance(Plano pl, boolean selos, boolean rachados) {
        LongOpenHashSet visto = new LongOpenHashSet();
        LongArrayFIFOQueue fila = new LongArrayFIFOQueue();
        long ini = pl.chegada.asLong();
        visto.add(ini); fila.enqueue(ini);
        Direction[] dirs = Direction.values();
        while (!fila.isEmpty() && visto.size() < 2_000_000) {
            long p = fila.dequeueLong();
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            for (Direction d : dirs) {
                long q = k(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                if (visto.contains(q)) continue;
                if (pl.ar.contains(q) || selos && pl.passagem.contains(q) || rachados && pl.rachados.contains(q)) { visto.add(q); fila.enqueue(q); }
            }
        }
        return visto;
    }
}
