package br.com.frxcode.frxworld.guerra;

import br.com.frxcode.frxworld.guerra.Balanco.Tipo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Modelos padrão das estruturas do reino, gerados por código (sem arquivo de estrutura).
 * Cada estrutura ocupa sempre a mesma área. O nível decide a "era" (a cada 3 níveis muda o material e o estilo:
 * madeira rústica → enxaimel → pedra → fortaleza escura → cidadela branca e dourada) e, dentro da era, os detalhes.
 * Coordenadas do modelo: (0, 0, 0) é o centro da área, na primeira camada acima do chão; y = -1 é o próprio chão;
 * +z é o sul, o lado da frente (portas e portão).
 */
public final class Modelos {
    /** Altura máxima que um modelo pode ter (para limpar a área antes de desenhar). */
    public static final int ALTURA_MAX = 50;

    // paleta de cada era
    private static final Block[] BASE = {Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.SMOOTH_QUARTZ};
    private static final Block[] PAREDE = {Blocks.OAK_PLANKS, Blocks.WHITE_TERRACOTTA, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.QUARTZ_BRICKS};
    private static final Block[] VIGA = {Blocks.OAK_LOG, Blocks.DARK_OAK_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.POLISHED_BLACKSTONE, Blocks.QUARTZ_PILLAR};
    private static final Block[] TELHA_ESCADA = {Blocks.SPRUCE_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.BRICK_STAIRS, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DARK_PRISMARINE_STAIRS};
    private static final Block[] TELHA_LAJE = {Blocks.SPRUCE_SLAB, Blocks.DARK_OAK_SLAB, Blocks.BRICK_SLAB, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DARK_PRISMARINE_SLAB};
    private static final Block[] TELHA = {Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.BRICKS, Blocks.DEEPSLATE_TILES, Blocks.DARK_PRISMARINE};
    private static final Block[] PISO = {Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_DEEPSLATE, Blocks.SMOOTH_QUARTZ};
    private static final Block[] VIDRO = {Blocks.GLASS_PANE, Blocks.GLASS_PANE, Blocks.GLASS_PANE, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.YELLOW_STAINED_GLASS_PANE};
    private static final Block[] CERCA = {Blocks.OAK_FENCE, Blocks.DARK_OAK_FENCE, Blocks.COBBLESTONE_WALL, Blocks.DEEPSLATE_BRICK_WALL, Blocks.DIORITE_WALL};
    private static final Block[] LUZ = {Blocks.LANTERN, Blocks.LANTERN, Blocks.LANTERN, Blocks.SOUL_LANTERN, Blocks.SEA_LANTERN};
    private static final Block[] NOBRE = {Blocks.OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.CHISELED_STONE_BRICKS, Blocks.CHISELED_DEEPSLATE, Blocks.GOLD_BLOCK};
    // muralha do castelo
    private static final Block[] MURO = {Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.QUARTZ_BRICKS};
    private static final Block[] MURO_2 = {Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.QUARTZ_BLOCK};
    private static final Block[] MURO_TOPO = {Blocks.COBBLESTONE_WALL, Blocks.STONE_BRICK_WALL, Blocks.STONE_BRICK_WALL, Blocks.DEEPSLATE_BRICK_WALL, Blocks.DIORITE_WALL};

    private Modelos() {}

    /** Um modelo em montagem: posição relativa → bloco. */
    public static final class Planta {
        public final Map<BlockPos, BlockState> blocos = new LinkedHashMap<>();
        public int topo;
        /** Limite da área: nada é colocado fora de -borda..borda. */
        int borda = 99;

        void p(int x, int y, int z, BlockState s) {
            if (Math.abs(x) > borda || Math.abs(z) > borda || y < -1 || y >= ALTURA_MAX) return;
            blocos.put(new BlockPos(x, y, z), s);
            if (y > topo && !s.isAir()) topo = y;
        }
        void p(int x, int y, int z, Block b) { p(x, y, z, b.defaultBlockState()); }
        void caixa(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) p(x, y, z, b);
        }
        void coluna(int x, int y0, int y1, int z, Block b) { for (int y = y0; y <= y1; y++) p(x, y, z, b); }
    }

    public static int faixa(int nivel) { return Math.max(0, Math.min(4, (nivel - 1) / 3)); }

    private static Block bloco(String id, Block reserva) {
        Block b = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(new ResourceLocation(id));
        return b == null || b == Blocks.AIR ? reserva : b;
    }
    private static String corNome(int cor) { return DyeColor.byId(Math.floorMod(cor, 16)).getName(); }
    public static Block la(int cor) { return bloco(corNome(cor) + "_wool", Blocks.RED_WOOL); }
    private static Block estandarte(int cor) { return bloco(corNome(cor) + "_banner", Blocks.RED_BANNER); }
    private static Block vitral(int cor) { return bloco(corNome(cor) + "_stained_glass_pane", Blocks.GLASS_PANE); }
    private static Block tapete(int cor) { return bloco(corNome(cor) + "_carpet", Blocks.RED_CARPET); }
    private static BlockState estandarteParede(int cor, Direction lado) {
        BlockState s = bloco(corNome(cor) + "_wall_banner", Blocks.RED_WALL_BANNER).defaultBlockState();
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, lado) : s;
    }

    private static BlockState deitado(Block tronco, boolean eixoX) {
        return tronco.defaultBlockState().hasProperty(RotatedPillarBlock.AXIS)
                ? tronco.defaultBlockState().setValue(RotatedPillarBlock.AXIS, eixoX ? Direction.Axis.X : Direction.Axis.Z) : tronco.defaultBlockState();
    }
    private static BlockState laje(Block b, boolean emCima) {
        return b.defaultBlockState().hasProperty(SlabBlock.TYPE) ? b.defaultBlockState().setValue(SlabBlock.TYPE, emCima ? SlabType.TOP : SlabType.BOTTOM) : b.defaultBlockState();
    }
    /** Degrau que sobe na direção {@code para}. */
    private static BlockState escada(Block b, Direction para, boolean invertida) {
        BlockState s = b.defaultBlockState();
        if (s.hasProperty(StairBlock.FACING)) s = s.setValue(StairBlock.FACING, para);
        if (invertida && s.hasProperty(StairBlock.HALF)) s = s.setValue(StairBlock.HALF, Half.TOP);
        return s;
    }
    private static BlockState pendurada(Block lanterna) {
        return lanterna.defaultBlockState().hasProperty(LanternBlock.HANGING) ? lanterna.defaultBlockState().setValue(LanternBlock.HANGING, true) : lanterna.defaultBlockState();
    }
    private static BlockState folhas(Block b) {
        return b.defaultBlockState().hasProperty(LeavesBlock.PERSISTENT) ? b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true) : b.defaultBlockState();
    }

    // ------------------------------------------------------------------ peças

    /** Telhado de duas águas com a cumeeira no eixo X, com beiral de 1 bloco. Devolve a altura da cumeeira. */
    private static int duasAguas(Planta m, int cx, int cz, int rx, int rz, int y, int f, Block empena) {
        for (int k = 0; ; k++) {
            int zn = cz - (rz + 1) + k, zs = cz + (rz + 1) - k;
            if (zn > zs) return y + k - 1;
            for (int x = cx - rx - 1; x <= cx + rx + 1; x++) {
                if (zn == zs) m.p(x, y + k, zn, laje(TELHA_LAJE[f], false));
                else { m.p(x, y + k, zn, escada(TELHA_ESCADA[f], Direction.SOUTH, false)); m.p(x, y + k, zs, escada(TELHA_ESCADA[f], Direction.NORTH, false)); }
            }
            for (int z = zn + 1; z <= zs - 1; z++) { m.p(cx - rx, y + k, z, empena); m.p(cx + rx, y + k, z, empena); }
        }
    }

    /** Telhado de quatro águas (pirâmide de degraus) com raio {@code r}. Devolve a altura do topo. */
    private static int quatroAguas(Planta m, int cx, int cz, int r, int y, int f) {
        for (int k = 0; k <= r; k++) {
            int d = r - k;
            if (d == 0) { m.p(cx, y + k, cz, TELHA[f]); return y + k; }
            for (int a = -d; a <= d; a++) {
                m.p(cx + a, y + k, cz - d, escada(TELHA_ESCADA[f], Direction.SOUTH, false));
                m.p(cx + a, y + k, cz + d, escada(TELHA_ESCADA[f], Direction.NORTH, false));
            }
            for (int a = -d + 1; a <= d - 1; a++) {
                m.p(cx - d, y + k, cz + a, escada(TELHA_ESCADA[f], Direction.EAST, false));
                m.p(cx + d, y + k, cz + a, escada(TELHA_ESCADA[f], Direction.WEST, false));
            }
        }
        return y + r;
    }

    /** Torre fina e pontuda: telhado em degraus que afina de 2 em 2 blocos de altura. */
    private static int agulha(Planta m, int cx, int cz, int r, int y, int f) {
        int topo = quatroAguas(m, cx, cz, r, y, f);
        m.p(cx, topo + 1, cz, CERCA[Math.min(f, 1)]);
        return topo + 1;
    }

    /**
     * Casa com fundação, vigas nos cantos, janelas, porta para o sul e telhado de duas águas.
     * porta: largura do vão (1 ou 3). Devolve a altura da cumeeira.
     */
    private static int casa(Planta m, int cx, int cz, int rx, int rz, int altura, int f, int porta) {
        m.caixa(cx - rx, -1, cz - rz, cx + rx, -1, cz + rz, PISO[f]);
        for (int x = cx - rx; x <= cx + rx; x++) for (int z = cz - rz; z <= cz + rz; z++) {
            boolean bordaX = x == cx - rx || x == cx + rx, bordaZ = z == cz - rz || z == cz + rz;
            if (!bordaX && !bordaZ) continue;
            boolean canto = bordaX && bordaZ;
            boolean meio = f == 1 && !canto && ((bordaZ && Math.floorMod(x - cx, 2) == 0 && x != cx) || (bordaX && Math.floorMod(z - cz, 2) == 0 && z != cz));
            for (int y = 0; y < altura; y++) {
                Block b = canto || meio ? VIGA[f] : y == 0 && f != 0 ? BASE[f] : PAREDE[f];
                if (y == altura - 1 && !canto && f <= 2) { m.p(x, y, z, deitado(VIGA[f], bordaZ)); continue; }
                m.p(x, y, z, b);
            }
        }
        // janelas
        for (int y = 1; y < altura - 1; y += 2) {
            for (int x = cx - rx + 1; x <= cx + rx - 1; x++) if (Math.floorMod(x - cx, 2) == 1 || rx == 1) { m.p(x, y, cz - rz, VIDRO[f]); if (Math.abs(x - cx) > porta / 2 + (porta > 1 ? 1 : 0)) m.p(x, y, cz + rz, VIDRO[f]); }
            for (int z = cz - rz + 1; z <= cz + rz - 1; z++) if (Math.floorMod(z - cz, 2) == 1 || rz == 1) { m.p(cx - rx, y, z, VIDRO[f]); m.p(cx + rx, y, z, VIDRO[f]); }
        }
        // porta
        int alturaPorta = porta > 1 ? Math.min(3, altura - 1) : 2;
        for (int dx = -(porta / 2); dx <= porta / 2; dx++) for (int y = 0; y < alturaPorta; y++) m.p(cx + dx, y, cz + rz, Blocks.AIR);
        if (porta > 1) { m.p(cx - 1, alturaPorta - 1, cz + rz, escada(TELHA_ESCADA[f], Direction.WEST, true)); m.p(cx + 1, alturaPorta - 1, cz + rz, escada(TELHA_ESCADA[f], Direction.EAST, true)); }
        return duasAguas(m, cx, cz, rx, rz, altura, f, PAREDE[f]);
    }

    private static void chamine(Planta m, int x, int z, int ate, int f) {
        m.coluna(x, 0, ate, z, f >= 2 ? Blocks.BRICKS : Blocks.COBBLESTONE);
        m.p(x, ate + 1, z, Blocks.CAMPFIRE);
    }

    private static void poste(Planta m, int x, int z, int f) {
        m.p(x, 0, z, CERCA[f]); m.p(x, 1, z, CERCA[f]);
        m.p(x, 2, z, f == 4 ? Blocks.SEA_LANTERN : LUZ[f]);
    }

    private static void caminho(Planta m, int x, int z0, int z1, int f) {
        for (int z = z0; z <= z1; z++) m.p(x, -1, z, f == 0 ? Blocks.DIRT_PATH : f == 1 ? Blocks.GRAVEL : f == 2 ? Blocks.COBBLESTONE : f == 3 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE);
    }

    private static void arvore(Planta m, int x, int z, int altura) {
        m.coluna(x, 0, altura - 1, z, Blocks.OAK_LOG);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) { m.p(x + dx, altura - 1, z + dz, dx == 0 && dz == 0 ? Blocks.OAK_LOG.defaultBlockState() : folhas(Blocks.OAK_LEAVES)); if (dx == 0 || dz == 0) m.p(x + dx, altura, z + dz, folhas(Blocks.OAK_LEAVES)); }
    }

    private static void espantalho(Planta m, int x, int z) {
        m.p(x, 0, z, Blocks.OAK_FENCE); m.p(x, 1, z, Blocks.HAY_BLOCK); m.p(x, 2, z, Blocks.CARVED_PUMPKIN);
    }

    // ------------------------------------------------------------------ estruturas

    public static Planta montar(Tipo t, int nivel, int cor) {
        Planta m = new Planta();
        int borda = t.lado / 2;
        m.borda = borda;
        if (nivel <= 0) { canteiro(m, borda); return m; }
        int f = faixa(nivel), d = (nivel - 1) % 3;
        switch (t) {
            case CASA -> casaDeAldeao(m, f, d, cor);
            case ARMAZEM -> armazem(m, nivel, f, d, cor);
            case SERRARIA -> serraria(m, nivel, f, d, cor);
            case PEDREIRA -> pedreira(m, nivel, f, d, cor);
            case FAZENDA -> fazenda(m, f, d, cor);
            case MINA -> mina(m, nivel, f, d, cor);
            case POSTO -> posto(m, f, d, cor);
            case CABANA -> { casa(m, 0, 0, 1, 1, 3, 0, 1); m.p(2, 0, 2, Blocks.SCAFFOLDING); m.p(2, 1, 2, Blocks.SCAFFOLDING); m.p(-2, 0, 2, Blocks.CRAFTING_TABLE); m.p(-2, 0, -2, Blocks.OAK_LOG); m.p(2, 0, -2, Blocks.COBBLESTONE); }
            case QUARTEL -> quartel(m, nivel, f, d, cor);
            case TORRE -> torre(m, nivel, f, d, cor);
            case MURALHA -> { }   // a muralha é desenhada em volta do reino (desenharMuralha), não na área da planta
            case ACAMPAMENTO -> acampamento(m, nivel, f, d, cor);
            case CASTELO -> castelo(m, nivel, cor);
        }
        return m;
    }

    private static void canteiro(Planta m, int borda) {
        for (int a = -borda; a <= borda; a++) {
            m.p(a, -1, -borda, Blocks.COARSE_DIRT); m.p(a, -1, borda, Blocks.COARSE_DIRT); m.p(-borda, -1, a, Blocks.COARSE_DIRT); m.p(borda, -1, a, Blocks.COARSE_DIRT);
        }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) m.coluna(sx * borda, 0, 2, sz * borda, Blocks.SCAFFOLDING);
        m.p(0, 0, 0, Blocks.CRAFTING_TABLE); m.p(1, 0, 0, Blocks.OAK_LOG); m.p(-1, 0, 0, Blocks.COBBLESTONE); m.p(0, 0, 1, Blocks.OAK_PLANKS); m.p(1, 1, 0, Blocks.OAK_LOG);
    }

    private static void casaDeAldeao(Planta m, int f, int d, int cor) {
        int altura = 3 + (f >= 2 ? 1 : 0) + (f >= 4 ? 1 : 0);
        int cume = casa(m, 0, 0, 2, 2, altura, f, 1);
        caminho(m, 0, 3, 3, f);
        m.p(-1, 0, -1, Blocks.CRAFTING_TABLE);
        m.p(1, altura - 1, 0, pendurada(f >= 3 ? Blocks.SOUL_LANTERN : Blocks.LANTERN));
        if (d >= 1 || f >= 1) { m.p(-1, 0, 3, Blocks.POTTED_POPPY); m.p(1, 0, 3, Blocks.POTTED_DANDELION); }
        if (d >= 1) { m.p(-3, 0, 3, CERCA[f]); m.p(-3, 1, 3, LUZ[Math.min(f, 3)]); }
        if (d >= 2) chamine(m, 1, -1, cume, f);
        if (f >= 1) { m.p(3, 0, 3, CERCA[f]); m.p(3, 1, 3, LUZ[Math.min(f, 3)]); }
        if (f >= 2) { m.p(-3, 0, -3, folhas(Blocks.FLOWERING_AZALEA_LEAVES)); m.p(3, 0, -3, folhas(Blocks.FLOWERING_AZALEA_LEAVES)); }
        if (f >= 3) m.p(0, 2, 3, estandarteParede(cor, Direction.SOUTH));
        if (f >= 4) { m.p(-2, cume, 0, Blocks.GOLD_BLOCK); m.p(2, cume, 0, Blocks.GOLD_BLOCK); }
        m.p(-3, cume + (f >= 4 ? 1 : 0), 0, la(cor));
    }

    private static void armazem(Planta m, int nivel, int f, int d, int cor) {
        int altura = 4 + f / 2;
        int cume = casa(m, 0, 0, 3, 3, altura, f, 3);
        caminho(m, 0, 4, 4, f); caminho(m, -1, 4, 4, f); caminho(m, 1, 4, 4, f);
        Block[] carga = {Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.OAK_LOG, Blocks.COBBLESTONE, Blocks.BARREL, Blocks.HAY_BLOCK};
        int pilhas = 3 + nivel;
        for (int i = 0; i < pilhas; i++) {
            int x = -2 + (i % 5), z = -2 + (i / 5) % 2, y = i / 10;
            m.p(x, y, z, carga[(i * 7 + nivel) % carga.length]);
        }
        m.p(0, altura - 1, 0, pendurada(Blocks.LANTERN));
        m.p(-4, 0, 4, Blocks.BARREL); m.p(4, 0, 4, Blocks.COMPOSTER);
        if (d >= 1) { m.p(-4, 1, 4, Blocks.BARREL); m.p(4, 0, 3, Blocks.HAY_BLOCK); }
        if (d >= 2) { m.p(-4, 0, 3, Blocks.BARREL); m.p(4, 1, 3, Blocks.HAY_BLOCK); m.p(-4, 0, -4, Blocks.OAK_LOG); m.p(-4, 1, -4, Blocks.OAK_LOG); }
        m.p(0, altura, 4, estandarteParede(cor, Direction.SOUTH));
        if (f >= 2) { m.p(-2, 0, 4, CERCA[f]); m.p(-2, 1, 4, LUZ[Math.min(f, 3)]); m.p(2, 0, 4, CERCA[f]); m.p(2, 1, 4, LUZ[Math.min(f, 3)]); }
        if (f >= 3) { m.p(-3, cume, 0, NOBRE[f]); m.p(3, cume, 0, NOBRE[f]); }
        if (f >= 4) m.p(0, cume + 1, 0, Blocks.GOLD_BLOCK);
    }

    private static void serraria(Planta m, int nivel, int f, int d, int cor) {
        Block chao = f == 0 ? Blocks.COARSE_DIRT : PISO[f];
        m.caixa(-4, -1, -4, 4, -1, 4, chao);
        // galpão aberto na frente e fechado no fundo
        int altura = 3 + f / 2;
        for (int sx = -1; sx <= 1; sx += 2) { m.coluna(sx * 3, 0, altura - 1, -3, VIGA[f]); m.coluna(sx * 3, 0, altura - 1, 2, VIGA[f]); }
        for (int x = -2; x <= 2; x++) for (int y = 0; y < altura; y++) m.p(x, y, -3, y == 1 && Math.abs(x) == 1 ? VIDRO[f].defaultBlockState() : PAREDE[f].defaultBlockState());
        if (f >= 1) for (int z = -2; z <= 1; z++) { m.p(-3, 0, z, BASE[f]); m.p(3, 0, z, BASE[f]); }
        if (f >= 2) for (int z = -2; z <= -1; z++) for (int y = 1; y < altura; y++) { m.p(-3, y, z, PAREDE[f]); m.p(3, y, z, PAREDE[f]); }
        for (int x = -3; x <= 3; x++) m.p(x, altura - 1, 2, deitado(VIGA[f].defaultBlockState().hasProperty(RotatedPillarBlock.AXIS) ? VIGA[f] : Blocks.SPRUCE_LOG, true));
        int cume = duasAguas(m, 0, 0, 3, 3, altura, f, PAREDE[f]);
        if (f < 2) for (int z = -1; z <= 2; z++) for (int y = altura; y <= cume; y++) for (int x = -3; x <= 3; x += 6) {   // galpão aberto: sem parede na empena
            BlockPos a = new BlockPos(x, y, z);
            BlockState s = m.blocos.get(a);
            if (s != null && s.getBlock() == PAREDE[f]) m.blocos.remove(a);
        }
        // bancada de serra e pilhas de toras
        m.p(0, 0, 0, Blocks.STONECUTTER); m.p(-1, 0, 0, Blocks.SPRUCE_PLANKS); m.p(1, 0, 0, Blocks.SPRUCE_PLANKS); m.p(2, 0, -2, Blocks.CRAFTING_TABLE);
        m.p(0, altura - 1, -1, pendurada(Blocks.LANTERN));
        int toras = 4 + nivel;
        for (int i = 0; i < toras; i++) m.p(-4 + (i % 2), i / 6, 3 + (i / 2) % 2 - (i / 2 % 3 == 2 ? 3 : 0), deitado(i % 3 == 0 ? Blocks.SPRUCE_LOG : Blocks.OAK_LOG, false));
        for (int i = 0; i < 2 + d + f; i++) m.p(4, i / 3, 4 - (i % 3), deitado(Blocks.STRIPPED_OAK_LOG, true));
        m.p(4, 0, -4, Blocks.OAK_LOG); m.p(4, 1, -4, Blocks.OAK_LOG);
        if (d >= 1) m.p(-2, 0, 3, Blocks.BARREL);
        if (d >= 2) poste(m, 2, 4, f);
        if (f >= 3) m.p(0, cume + 1, 0, NOBRE[f]);
        m.p(0, altura, 4, estandarteParede(cor, Direction.SOUTH));
        caminho(m, 0, 3, 4, f);
    }

    private static void pedreira(Planta m, int nivel, int f, int d, int cor) {
        m.caixa(-4, -1, -4, 4, -1, 4, Blocks.GRAVEL);
        Block[] rochas = f >= 3 ? new Block[]{Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.STONE}
                : new Block[]{Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLESTONE, f >= 1 ? Blocks.DIORITE : Blocks.STONE};
        // paredão em degraus no fundo
        int h = 3 + f + d / 2;
        for (int y = 0; y < h; y++) {
            int fundo = -4 + y * 3 / h;
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= fundo + 2 - Math.abs(x) / 3; z++) {
                if (z < -4 + y / 2) continue;
                m.p(x, y, z, rochas[Math.floorMod(x * 31 + z * 17 + y * 7, rochas.length)]);
            }
        }
        // blocos cortados na frente
        Block cortado = f >= 3 ? Blocks.POLISHED_DEEPSLATE : f >= 1 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE;
        for (int i = 0; i < 2 + nivel / 2; i++) m.p(-3 + (i % 3), i / 6, 2 + (i / 3) % 2, cortado);
        // guindaste
        int g = 4 + f / 2;
        m.coluna(3, 0, g, 2, VIGA[Math.min(f, 2)]);
        for (int x = 0; x <= 2; x++) m.p(x, g, 2, deitado(VIGA[Math.min(f, 2)], true));
        m.p(4, g - 1, 2, CERCA[0]);
        m.p(0, g - 1, 2, Blocks.CHAIN); m.p(0, g - 2, 2, Blocks.CHAIN); m.p(0, g - 3, 2, cortado);
        m.p(3, g + 1, 2, la(cor));
        m.p(4, 0, 4, Blocks.STONECUTTER); m.p(3, 0, 4, Blocks.BARREL);
        if (d >= 1) poste(m, -4, 4, f);
        if (d >= 2) { m.p(2, 0, 3, Blocks.RAIL); m.p(1, 0, 3, Blocks.RAIL); }
        if (f >= 2) { m.p(-4, 0, 3, Blocks.CAULDRON); m.p(4, 0, 3, Blocks.SMITHING_TABLE); }
        if (f >= 4) { m.p(-2, 0, -4, Blocks.DEEPSLATE_GOLD_ORE); m.p(1, 1, -4, Blocks.DEEPSLATE_GOLD_ORE); m.p(3, 0, -4, Blocks.DEEPSLATE_DIAMOND_ORE); }
    }

    private static void fazenda(Planta m, int f, int d, int cor) {
        Block[] plantas = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
        for (int a = -4; a <= 4; a++) for (int c = -4; c <= 4; c++) {
            if (a == 0 || (f >= 2 && c == 0)) { m.p(a, -1, c, Blocks.WATER); continue; }
            m.p(a, -1, c, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            Block planta = plantas[Math.floorMod((a > 0 ? 1 : 0) + (c > 0 && f >= 1 ? 2 : 0) + f, f >= 1 ? 4 : 1)];
            BlockState s = planta.defaultBlockState();
            if (planta instanceof CropBlock cb) s = cb.getStateForAge(cb.getMaxAge());
            m.p(a, 0, c, s);
        }
        Block cerca = CERCA[Math.min(f, 2)];
        for (int a = -5; a <= 5; a++) {
            m.p(a, -1, -5, BASE[f]); m.p(a, -1, 5, BASE[f]); m.p(-5, -1, a, BASE[f]); m.p(5, -1, a, BASE[f]);
            m.p(a, 0, -5, cerca); m.p(-5, 0, a, cerca); m.p(5, 0, a, cerca); if (a != 0) m.p(a, 0, 5, cerca);
        }
        m.p(0, 0, 5, Blocks.OAK_FENCE_GATE);
        m.p(0, -1, 5, PISO[f]); m.p(0, -1, -5, PISO[f]);
        if (f >= 2) { m.p(-5, -1, 0, PISO[f]); m.p(5, -1, 0, PISO[f]); }
        espantalho(m, -2, -2);
        if (f >= 1) espantalho(m, 3, 2);
        m.p(-5, 1, -5, Blocks.HAY_BLOCK); m.p(5, 1, -5, Blocks.HAY_BLOCK);
        if (d >= 1) { m.p(-5, 1, 5, LUZ[Math.min(f, 3)]); m.p(5, 1, 5, LUZ[Math.min(f, 3)]); }
        if (d >= 2) { m.p(-5, 1, 0, Blocks.HAY_BLOCK); m.p(5, 1, 0, Blocks.MELON); }
        if (f >= 1) { m.p(-1, 1, 5, cerca); m.p(1, 1, 5, cerca); m.p(-1, 2, 5, cerca); m.p(1, 2, 5, cerca); m.p(-1, 3, 5, laje(TELHA_LAJE[f], false)); m.p(0, 3, 5, laje(TELHA_LAJE[f], false)); m.p(1, 3, 5, laje(TELHA_LAJE[f], false)); }
        if (f >= 3) { m.p(-4, 0, -4, Blocks.BEE_NEST); m.p(4, 0, -4, Blocks.PUMPKIN); m.p(4, 0, 4, Blocks.MELON); m.p(-4, 0, 4, Blocks.PUMPKIN); }
        if (f >= 4) { m.p(-5, 1, -5, Blocks.GOLD_BLOCK); m.p(5, 1, -5, Blocks.GOLD_BLOCK); }
        m.p(0, f >= 1 ? 4 : 1, 5, f >= 1 ? estandarte(cor).defaultBlockState() : la(cor).defaultBlockState());
    }

    private static void mina(Planta m, int nivel, int f, int d, int cor) {
        Block rocha = f >= 3 ? Blocks.DEEPSLATE : Blocks.STONE, pedra2 = f >= 3 ? Blocks.COBBLED_DEEPSLATE : Blocks.COBBLESTONE;
        m.caixa(-4, -1, -4, 4, -1, 4, Blocks.GRAVEL);
        int h = 4 + f;
        for (int y = 0; y < h; y++) {
            int k = 4 - (y * 4) / (h + 1);
            for (int a = -k; a <= k; a++) for (int c = -4; c <= -4 + 2 * k - (y > 1 ? 1 : 0); c++) {
                if (Math.abs(a) + Math.max(0, c + 1) > k + 3) continue;
                int ruido = Math.floorMod(a * 73 + c * 37 + y * 11, 16);
                Block b = ruido == 0 ? (f >= 3 ? Blocks.DEEPSLATE_COAL_ORE : Blocks.COAL_ORE) : ruido == 1 && nivel >= 2 ? (f >= 3 ? Blocks.DEEPSLATE_IRON_ORE : Blocks.IRON_ORE)
                        : ruido == 2 && nivel >= 3 ? (f >= 3 ? Blocks.DEEPSLATE_GOLD_ORE : Blocks.GOLD_ORE) : ruido == 3 && nivel >= 6 ? (f >= 3 ? Blocks.DEEPSLATE_DIAMOND_ORE : Blocks.DIAMOND_ORE)
                        : ruido < 7 ? pedra2 : rocha;
                m.p(a, y, c, b);
            }
        }
        // túnel de entrada com escoras de madeira e trilho
        for (int z = -2; z <= 4; z++) { m.p(0, 0, z, Blocks.AIR); m.p(0, 1, z, Blocks.AIR); if (z <= 1) { m.p(-1, 0, z, Blocks.AIR); m.p(1, 0, z, Blocks.AIR); m.p(-1, 1, z, Blocks.AIR); m.p(1, 1, z, Blocks.AIR); } m.p(0, -1, z, Blocks.COBBLESTONE); }
        for (int z = 1; z <= 4; z++) m.p(0, 0, z, Blocks.RAIL);
        Block escora = VIGA[Math.min(f, 2)];
        for (int sx = -1; sx <= 1; sx += 2) { m.coluna(sx * 2, 0, 2, 2, escora); }
        for (int x = -2; x <= 2; x++) m.p(x, 3, 2, deitado(escora, true));
        m.p(-1, 2, 2, escada(TELHA_ESCADA[Math.min(f, 1)], Direction.WEST, true)); m.p(1, 2, 2, escada(TELHA_ESCADA[Math.min(f, 1)], Direction.EAST, true));
        m.p(0, 2, 2, pendurada(f >= 3 ? Blocks.SOUL_LANTERN : Blocks.LANTERN));
        m.p(0, 1, -1, pendurada(Blocks.LANTERN));
        m.p(3, 0, 4, Blocks.BARREL); m.p(-3, 0, 4, f >= 3 ? Blocks.DEEPSLATE_IRON_ORE : Blocks.IRON_ORE);
        if (d >= 1) { m.p(-4, 0, 4, Blocks.COAL_BLOCK); m.p(3, 1, 4, Blocks.BARREL); }
        if (d >= 2) poste(m, 4, 4, f);
        if (f >= 2) { m.p(-3, 0, 3, Blocks.BLAST_FURNACE); m.p(-4, 0, 3, Blocks.ANVIL); }
        if (f >= 3) { m.p(4, 0, 3, Blocks.RAW_GOLD_BLOCK); }
        if (f >= 4) { m.p(-4, 1, 4, Blocks.DIAMOND_BLOCK); m.p(4, 0, 2, Blocks.RAW_GOLD_BLOCK); }
        m.p(0, 4, 2, estandarte(cor));
    }

    /** Quartel: salão no fundo e pátio de treino na frente, com bonecos e alvos. */
    private static void quartel(Planta m, int nivel, int f, int d, int cor) {
        int altura = 4 + f / 2;
        int cume = casa(m, 0, -2, 4, 2, altura, f, 3);
        Block chao = f == 0 ? Blocks.COARSE_DIRT : f == 1 ? Blocks.GRAVEL : PISO[f];
        for (int x = -5; x <= 5; x++) for (int z = 1; z <= 5; z++) m.p(x, -1, z, chao);
        Block cerca = CERCA[Math.min(f, 3)];
        for (int x = -5; x <= 5; x++) if (Math.abs(x) > 1) m.p(x, 0, 5, cerca);
        for (int z = 2; z <= 5; z++) { m.p(-5, 0, z, cerca); m.p(5, 0, z, cerca); }
        espantalho(m, -3, 3);
        m.p(3, 0, 3, CERCA[0]); m.p(3, 1, 3, Blocks.TARGET);
        m.p(-4, 0, 1, Blocks.GRINDSTONE); m.p(4, 0, 1, Blocks.BARREL);
        m.p(-2, altura, 1, estandarteParede(cor, Direction.SOUTH)); m.p(2, altura, 1, estandarteParede(cor, Direction.SOUTH));
        m.p(0, altura - 1, -2, pendurada(f >= 3 ? Blocks.SOUL_LANTERN : Blocks.LANTERN));
        m.p(-3, 0, -3, Blocks.CRAFTING_TABLE); m.p(3, 0, -3, Blocks.SMITHING_TABLE);
        if (d >= 1) { m.p(0, 0, 3, CERCA[0]); m.p(0, 1, 3, Blocks.HAY_BLOCK); m.p(0, 2, 3, Blocks.CARVED_PUMPKIN); }
        if (d >= 2) { m.p(-2, 1, 5, LUZ[Math.min(f, 3)]); m.p(2, 1, 5, LUZ[Math.min(f, 3)]); }
        if (f >= 1) { m.p(-5, 1, 5, cerca); m.p(-5, 2, 5, estandarte(cor)); m.p(5, 1, 5, cerca); m.p(5, 2, 5, estandarte(cor)); }
        if (f >= 2) { m.p(4, 0, 2, Blocks.ANVIL); chamine(m, 3, -3, cume, f); }
        if (f >= 3) { m.p(-4, 0, 4, Blocks.TARGET); m.p(-4, 1, 4, Blocks.TARGET); }
        if (f >= 4) { m.p(-4, cume, -2, Blocks.GOLD_BLOCK); m.p(4, cume, -2, Blocks.GOLD_BLOCK); }
        caminho(m, 0, 1, 5, f);
    }

    /** Torre de Arqueiros: 3×3 de pedra com plataforma de tiro no topo; sobe e ganha telhado com o nível. */
    private static void torre(Planta m, int nivel, int f, int d, int cor) {
        Block muro = f == 0 ? Blocks.COBBLESTONE : MURO[f], canto = f == 0 ? Blocks.OAK_LOG : NOBRE[Math.max(2, Math.min(f, 3))];
        if (f == 4) canto = Blocks.QUARTZ_PILLAR;
        int h = 5 + f + d / 2;
        m.caixa(-2, -1, -2, 2, -1, 2, f == 0 ? Blocks.COARSE_DIRT : BASE[f]);
        for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) {
            if (a == 0 && c == 0) continue;
            for (int y = 0; y < h; y++) m.p(a, y, c, Math.abs(a) == 1 && Math.abs(c) == 1 ? canto : y == h - 2 ? Blocks.IRON_BARS : muro);
        }
        m.p(0, 0, 1, Blocks.AIR); m.p(0, 1, 1, Blocks.AIR);
        for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) {
            m.p(a, h, c, f == 0 ? Blocks.SPRUCE_PLANKS : PISO[f]);
            if (Math.max(Math.abs(a), Math.abs(c)) == 2 && Math.floorMod(a + c, 2) == 0) m.p(a, h + 1, c, MURO_TOPO[f]);
        }
        // escada por dentro, da porta ao topo (onde ficam os vigias): presa na parede norte, que ali é toda de muro
        m.p(0, h - 2, -1, muro);
        for (int y = 0; y <= h; y++) m.p(0, y, 0, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH));
        if (f >= 1) {
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) m.coluna(sx * 2, h + 1, h + 2, sz * 2, CERCA[Math.min(f, 1)]);
            int topo = quatroAguas(m, 0, 0, 2, h + 3, f);
            m.p(0, topo + 1, 0, estandarte(cor));
        } else m.p(2, h + 2, 2, estandarte(cor));
        if (f >= 4) { m.p(-2, h + 1, 0, Blocks.GOLD_BLOCK); m.p(2, h + 1, 0, Blocks.GOLD_BLOCK); }
    }

    private static void tenda(Planta m, int cx, int cz, Block pano) {
        for (int dz = -1; dz <= 1; dz++) { m.p(cx - 1, 0, cz + dz, pano); m.p(cx + 1, 0, cz + dz, pano); m.p(cx, 1, cz + dz, pano); }
        m.p(cx, 0, cz - 1, Blocks.WHITE_WOOL);
    }

    /** Acampamento: tendas em volta de uma fogueira; ganha tendas, paliçada e postos de vigia com o nível. */
    private static void acampamento(Planta m, int nivel, int f, int d, int cor) {
        Block chao = f == 0 ? Blocks.COARSE_DIRT : f == 1 ? Blocks.GRAVEL : f == 2 ? Blocks.COBBLESTONE : PISO[f];
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) if (Math.max(Math.abs(x), Math.abs(z)) <= 4 || f >= 1) m.p(x, -1, z, chao);
        m.p(0, 0, 0, Blocks.CAMPFIRE);
        m.p(-2, 0, 0, deitado(Blocks.OAK_LOG, false)); m.p(2, 0, 0, deitado(Blocks.OAK_LOG, false)); m.p(0, 0, -2, deitado(Blocks.OAK_LOG, true)); m.p(0, 0, 2, deitado(Blocks.OAK_LOG, true));
        int[][] lugares = {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        int tendas = Math.min(4, 2 + d + f);
        for (int i = 0; i < tendas; i++) tenda(m, lugares[i][0], lugares[i][1], i % 2 == 0 ? la(cor) : Blocks.WHITE_WOOL);
        m.coluna(0, 0, 3, -5, CERCA[0]); m.p(0, 4, -5, estandarte(cor));
        m.p(-1, 0, -4, Blocks.BARREL); m.p(1, 0, -4, Blocks.HAY_BLOCK);
        if (f >= 1) {   // paliçada com entrada ao sul
            Block cerca = f >= 2 ? CERCA[Math.min(f, 3)] : Blocks.SPRUCE_FENCE;
            for (int a = -5; a <= 5; a++) { if (a != 0) m.p(a, 0, -5, cerca); m.p(-5, 0, a, cerca); m.p(5, 0, a, cerca); if (Math.abs(a) > 1) m.p(a, 0, 5, cerca); }
        }
        if (f >= 2) for (int sx = -1; sx <= 1; sx += 2) { m.coluna(sx * 5, 0, 2, 5, VIGA[Math.min(f, 2)]); m.p(sx * 5, 3, 5, LUZ[Math.min(f, 3)]); }
        if (f >= 3) { m.p(-1, 0, 4, Blocks.GRINDSTONE); m.p(1, 0, 4, Blocks.ANVIL); for (int sx = -1; sx <= 1; sx += 2) { m.coluna(sx * 5, 0, 2, -5, VIGA[2]); m.p(sx * 5, 3, -5, estandarte(cor)); } }
        if (f >= 4) { m.p(0, 0, 0, Blocks.SOUL_CAMPFIRE); m.p(-5, 4, 5, Blocks.GOLD_BLOCK); m.p(5, 4, 5, Blocks.GOLD_BLOCK); }
    }

    private static void posto(Planta m, int f, int d, int cor) {
        Block listra = la(cor);
        m.caixa(-3, -1, -3, 3, -1, 3, f == 0 ? Blocks.DIRT_PATH : PISO[f]);
        m.caixa(-2, -1, -2, 2, -1, 2, PISO[f]);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) { m.coluna(sx * 2, 0, 2, sz * 2, f >= 2 ? VIGA[f] : CERCA[f]); }
        // toldo listrado em duas águas
        for (int x = -3; x <= 3; x++) {
            Block faixaToldo = Math.floorMod(x, 2) == 0 ? listra : Blocks.WHITE_WOOL;
            m.p(x, 3, -3, faixaToldo); m.p(x, 3, 3, faixaToldo); m.p(x, 4, -2, faixaToldo); m.p(x, 4, 2, faixaToldo); m.p(x, 4, -1, faixaToldo); m.p(x, 4, 1, faixaToldo); m.p(x, 5, 0, faixaToldo);
        }
        // balcões com a mercadoria
        Block balcao = f >= 3 ? Blocks.POLISHED_DEEPSLATE : f >= 2 ? Blocks.POLISHED_ANDESITE : Blocks.STRIPPED_OAK_LOG;
        for (int x = -1; x <= 1; x++) m.p(x, 0, 2, balcao);
        m.p(-2, 0, 0, balcao); m.p(2, 0, 0, balcao);
        m.p(-1, 1, 2, Blocks.COAL_BLOCK); m.p(1, 1, 2, Blocks.RAW_IRON_BLOCK);
        if (f >= 1) m.p(-2, 1, 0, Blocks.RAW_GOLD_BLOCK);
        if (f >= 2) m.p(2, 1, 0, Blocks.GOLD_BLOCK);
        if (f >= 3) m.p(0, 1, 2, Blocks.DIAMOND_BLOCK);
        if (f >= 4) m.p(0, 0, 0, Blocks.EMERALD_BLOCK);
        m.p(0, 0, -2, Blocks.BARREL); m.p(-1, 0, -2, Blocks.BARREL);
        if (d >= 1) m.p(1, 0, -2, Blocks.BARREL);
        if (d >= 2) m.p(0, 1, -2, Blocks.BARREL);
        m.p(0, 3, 0, pendurada(f >= 3 ? Blocks.SOUL_LANTERN : Blocks.LANTERN));
        m.p(0, 4, 0, CERCA[0]);
        m.p(-1, 0, 0, tapete(cor)); m.p(1, 0, 0, tapete(cor)); m.p(0, 0, 1, tapete(cor));
        m.p(-3, 0, 3, CERCA[f]); m.p(-3, 1, 3, LUZ[Math.min(f, 3)]);
        if (f >= 1) { m.p(3, 0, 3, CERCA[f]); m.p(3, 1, 3, LUZ[Math.min(f, 3)]); }
        m.p(0, 6, 0, estandarte(cor));
    }

    /**
     * Castelo: muralha com quatro torres, portão para o sul e a torre de menagem no meio. Um visual por nível:
     * a torre de menagem sobe um bloco por nível, a muralha e as torres sobem aos poucos, o estilo muda a cada 3 níveis
     * e cada nível acrescenta alguma coisa (poço, telhados nas torres, guaritas, estábulo, jardins, agulha, fontes, coroa).
     */
    private static void castelo(Planta m, int n, int cor) {
        int f = faixa(n);
        boolean palicada = n == 1;
        Block muro = palicada ? Blocks.SPRUCE_LOG : MURO[f], muro2 = palicada ? Blocks.STRIPPED_SPRUCE_LOG : MURO_2[f], ameia = palicada ? Blocks.SPRUCE_FENCE : MURO_TOPO[f];
        Block parede = palicada ? Blocks.OAK_PLANKS : f == 0 ? Blocks.COBBLESTONE : PAREDE[Math.max(2, f)], viga = palicada ? Blocks.OAK_LOG : f <= 1 ? Blocks.STONE_BRICKS : f == 4 ? Blocks.QUARTZ_PILLAR : NOBRE[f];
        int tf = Math.max(f, n >= 2 ? 1 : 0);                       // telhados: a partir do nível 2 já não são de palha
        int hm = 3 + (n - 1) / 2;                                    // muralha: 3 a 10
        int ht = hm + 2 + n / 3;                                     // torres: 5 a 17
        int hs = 5 + n;                                              // torre de menagem: 6 a 20
        Block patio = n <= 2 ? Blocks.COARSE_DIRT : n <= 5 ? Blocks.GRAVEL : n <= 8 ? Blocks.COBBLESTONE : n <= 11 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE;
        m.caixa(-8, -1, -8, 8, -1, 8, patio);
        // faixa de fora: grama aparada, depois calçada
        if (n >= 7) for (int a = -10; a <= 10; a++) for (int c = -10; c <= 10; c++) if (Math.max(Math.abs(a), Math.abs(c)) >= 9) m.p(a, -1, c, n >= 13 ? Blocks.POLISHED_DIORITE : Blocks.STONE_BRICKS);

        // muralha (em ±8), com ameias e passarela
        for (int a = -8; a <= 8; a++) for (int y = 0; y < hm; y++) {
            Block b = Math.floorMod(a * 13 + y * 7, 9) == 0 ? muro2 : muro;
            m.p(a, y, -8, b); m.p(a, y, 8, b); m.p(-8, y, a, b); m.p(8, y, a, b);
        }
        for (int a = -8; a <= 8; a++) {
            if (Math.floorMod(a, 2) == 0) { m.p(a, hm, -8, ameia); m.p(a, hm, 8, ameia); m.p(-8, hm, a, ameia); m.p(8, hm, a, ameia); }
            if (n >= 3 && Math.abs(a) <= 6) { m.p(a, hm - 1, -7, laje(TELHA_LAJE[Math.min(tf, 2)], true)); m.p(a, hm - 1, 7, laje(TELHA_LAJE[Math.min(tf, 2)], true)); m.p(-7, hm - 1, a, laje(TELHA_LAJE[Math.min(tf, 2)], true)); m.p(7, hm - 1, a, laje(TELHA_LAJE[Math.min(tf, 2)], true)); }
        }
        if (n >= 6) for (int a = -4; a <= 4; a += 4) if (a != 0) { m.p(a, 1, -8, Blocks.IRON_BARS); m.p(-8, 1, a, Blocks.IRON_BARS); m.p(8, 1, a, Blocks.IRON_BARS); m.p(a * 3 / 2, 1, 8, Blocks.IRON_BARS); }

        // portão (sul): arco, guaritas e grade
        int arco = Math.min(hm - 1, 3);
        for (int dx = -1; dx <= 1; dx++) for (int y = 0; y < arco; y++) m.p(dx, y, 8, Blocks.AIR);
        if (!palicada) { m.p(-1, arco - 1, 8, escada(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true)); m.p(1, arco - 1, 8, escada(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true)); }
        if (n >= 6) for (int dx = -1; dx <= 1; dx++) m.p(dx, arco, 8, Blocks.IRON_BARS);
        for (int sx = -1; sx <= 1; sx += 2) {
            m.coluna(sx * 2, 0, hm + (n >= 3 ? 1 : 0), 8, viga);
            if (n >= 3) { m.coluna(sx * 2, 0, hm + 1, 9, muro); m.coluna(sx * 3, 0, hm + 1, 9, muro); m.coluna(sx * 3, 0, hm + 1, 8, muro); m.p(sx * 2, hm + 2, 9, ameia); m.p(sx * 3, hm + 2, 8, ameia); }
            m.p(sx * 2, hm + (n >= 3 ? 2 : 1), 8, estandarte(cor));
            m.p(sx * 2, 2, 10, estandarteParede(cor, Direction.SOUTH));
            if (n >= 4) { m.p(sx * 2, 0, 10, CERCA[Math.min(f, 3)]); m.p(sx * 2, 1, 10, LUZ[Math.min(f, 3)]); }
        }
        for (int z = 9; z <= 10; z++) for (int dx = -1; dx <= 1; dx++) m.p(dx, -1, z, n <= 3 ? Blocks.DIRT_PATH : n <= 9 ? Blocks.COBBLESTONE : Blocks.POLISHED_ANDESITE);
        if (n >= 9) for (int dx = -1; dx <= 1; dx++) m.p(dx, 0, 10, tapete(cor));

        // torres dos cantos (3×3 em ±8), com telhado a partir do nível 4
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            int cx = sx * 8, cz = sz * 8;
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) {
                boolean casca = a != 0 || c != 0;
                for (int y = 0; y < ht; y++) if (casca) m.p(cx + a, y, cz + c, Math.abs(a) == 1 && Math.abs(c) == 1 ? viga : (y == ht - 2 && n >= 2 ? Blocks.IRON_BARS : muro));
                m.p(cx + a, ht, cz + c, palicada ? Blocks.SPRUCE_PLANKS : muro);
            }
            if (n >= 4) {
                for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) if (Math.abs(a) == 2 || Math.abs(c) == 2) m.p(cx + a, ht, cz + c, laje(TELHA_LAJE[tf], true));
                int topo = n >= 10 ? agulhaAlta(m, cx, cz, tf, ht + 1, 2 + (n - 10) / 2) : quatroAguas(m, cx, cz, 2, ht + 1, tf);
                m.p(cx, topo + 1, cz, n >= 13 ? Blocks.GOLD_BLOCK : CERCA[0]);
                m.p(cx, topo + 2, cz, estandarte(cor));
            } else {
                for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if ((a + c & 1) == 0 && (a != 0 || c != 0)) m.p(cx + a, ht + 1, cz + c, ameia);
                m.p(cx, ht + 1, cz, estandarte(cor));
            }
        }

        // torre de menagem (9×9 em ±4; do nível 7 em diante ganha cantos salientes)
        Block piso = palicada ? Blocks.OAK_PLANKS : PISO[Math.max(1, f)];
        m.caixa(-4, -1, -4, 4, -1, 4, piso);
        for (int a = -4; a <= 4; a++) for (int y = 0; y < hs; y++) {
            boolean canto = Math.abs(a) == 4;
            Block b = canto ? viga : y == 0 && !palicada ? MURO[f] : parede;
            m.p(a, y, -4, b); m.p(a, y, 4, b); m.p(-4, y, a, b); m.p(4, y, a, b);
        }
        Block janela = f >= 3 ? vitral(cor) : Blocks.GLASS_PANE;
        for (int y = 2; y < hs - 1; y += 3) for (int a = -2; a <= 2; a += 2) {
            m.p(a, y, -4, janela); m.p(-4, y, a, janela); m.p(4, y, a, janela); if (y > 2) m.p(a, y, 4, janela);
            if (y + 1 < hs - 1 && f >= 2) { m.p(a, y + 1, -4, janela); m.p(-4, y + 1, a, janela); m.p(4, y + 1, a, janela); if (y > 2) m.p(a, y + 1, 4, janela); }
        }
        for (int y = 4; y < hs; y += 4) for (int a = -3; a <= 3; a++) for (int c = -3; c <= 3; c++) if (Math.abs(a) > 1 || Math.abs(c) > 1) m.p(a, y, c, laje(Blocks.SPRUCE_SLAB, false));
        // porta com degraus e estandartes
        for (int dx = -1; dx <= 1; dx++) for (int y = 0; y <= 2; y++) m.p(dx, y, 4, Blocks.AIR);
        if (!palicada) { m.p(-1, 2, 4, escada(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true)); m.p(1, 2, 4, escada(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true)); }
        m.p(-2, 3, 5, estandarteParede(cor, Direction.SOUTH)); m.p(2, 3, 5, estandarteParede(cor, Direction.SOUTH));
        if (hs >= 9) m.p(0, 6, 5, estandarteParede(cor, Direction.SOUTH));
        if (n >= 7) for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {   // torreões nos cantos da torre de menagem
            m.coluna(sx * 5, hs - 4, hs + 1, sz * 5, viga); m.coluna(sx * 5, hs - 4, hs + 1, sz * 4, parede); m.coluna(sx * 4, hs - 4, hs + 1, sz * 5, parede);
            m.p(sx * 5, hs - 5, sz * 5, escada(Blocks.STONE_BRICK_STAIRS, sx > 0 ? Direction.WEST : Direction.EAST, true));
            m.p(sx * 5, hs + 2, sz * 5, n >= 13 ? Blocks.GOLD_BLOCK : ameia); m.p(sx * 5, hs + 3, sz * 5, n >= 10 ? estandarte(cor).defaultBlockState() : LUZ[Math.min(f, 3)].defaultBlockState());
        }
        // cornija e telhado
        for (int a = -5; a <= 5; a++) for (int c = -5; c <= 5; c++) if (Math.max(Math.abs(a), Math.abs(c)) == 5 && !(n >= 7 && Math.abs(a) == 5 && Math.abs(c) == 5)) m.p(a, hs - 1, c, laje(TELHA_LAJE[tf], true));
        int topo;
        if (palicada) topo = quatroAguas(m, 0, 0, 5, hs, 0);
        else if (n < 10) topo = quatroAguas(m, 0, 0, 5, hs, tf);
        else {   // do nível 10 em diante: terraço com ameias e uma torre central com agulha
            for (int a = -4; a <= 4; a++) for (int c = -4; c <= 4; c++) m.p(a, hs, c, Math.max(Math.abs(a), Math.abs(c)) == 4 ? (Math.floorMod(a + c, 2) == 0 ? ameia : Blocks.AIR) : Blocks.AIR);
            m.caixa(-4, hs - 1, -4, 4, hs - 1, 4, parede);
            int hc = hs + 3 + (n - 10);
            for (int a = -2; a <= 2; a++) for (int y = hs; y < hc; y++) {
                Block b = Math.abs(a) == 2 ? viga : parede;
                m.p(a, y, -2, b); m.p(a, y, 2, b); m.p(-2, y, a, b); m.p(2, y, a, b);
            }
            for (int y = hs + 1; y < hc - 1; y += 2) { m.p(0, y, -2, janela); m.p(0, y, 2, janela); m.p(-2, y, 0, janela); m.p(2, y, 0, janela); }
            for (int a = -3; a <= 3; a++) for (int c = -3; c <= 3; c++) if (Math.max(Math.abs(a), Math.abs(c)) == 3) m.p(a, hc - 1, c, laje(TELHA_LAJE[tf], true));
            topo = agulhaAlta(m, 0, 0, tf, hc, 3 + (n - 10) / 2);
        }
        m.p(0, topo + 1, 0, n >= 13 ? Blocks.GOLD_BLOCK : CERCA[0]);
        if (n >= 15) { m.p(0, topo + 2, 0, Blocks.SEA_LANTERN); m.p(0, topo + 3, 0, Blocks.GOLD_BLOCK); m.p(0, topo + 4, 0, estandarte(cor)); }
        else { m.p(0, topo + 2, 0, CERCA[0]); m.p(0, topo + 3, 0, estandarte(cor)); }

        // o Coração do reino, no salão
        m.p(0, 0, 0, n >= 10 ? Blocks.GOLD_BLOCK : n >= 4 ? Blocks.CHISELED_STONE_BRICKS : Blocks.POLISHED_ANDESITE); m.p(0, 1, 0, Blocks.REDSTONE_BLOCK);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) m.p(sx * 3, 0, sz * 3, f >= 4 ? Blocks.SEA_LANTERN : LUZ[Math.min(f, 3)]);
        if (n >= 5) for (int z = 1; z <= 3; z++) m.p(0, 0, z, tapete(cor));
        if (n >= 8) { m.p(0, 0, -3, escada(Blocks.QUARTZ_STAIRS, Direction.NORTH, false)); m.p(-1, 0, -3, n >= 13 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_STONE_BRICKS); m.p(1, 0, -3, n >= 13 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_STONE_BRICKS); }

        // pátio: caminho do portão ao salão e o que cada nível acrescenta
        for (int z = 5; z <= 7; z++) for (int dx = -1; dx <= 1; dx++) m.p(dx, -1, z, n <= 3 ? Blocks.DIRT_PATH : n <= 9 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE);
        if (n >= 2) {   // poço
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) m.p(-6 + a, 0, 6 + c, a == 0 && c == 0 ? Blocks.WATER : Blocks.COBBLESTONE_WALL);
            m.p(-6, -1, 6, Blocks.COBBLESTONE);
            if (n >= 5) { m.p(-7, 1, 6, Blocks.OAK_FENCE); m.p(-5, 1, 6, Blocks.OAK_FENCE); m.p(-7, 2, 6, laje(Blocks.SPRUCE_SLAB, false)); m.p(-6, 2, 6, laje(Blocks.SPRUCE_SLAB, false)); m.p(-5, 2, 6, laje(Blocks.SPRUCE_SLAB, false)); }
        }
        if (n >= 3) { m.p(6, 0, 6, Blocks.HAY_BLOCK); m.p(6, 0, 5, Blocks.BARREL); m.p(5, 0, 6, Blocks.BARREL); }
        if (n >= 4) espantalho(m, 6, -6);                                                    // boneco de treino
        if (n >= 5) { m.p(-6, 0, -6, Blocks.ANVIL); m.p(-5, 0, -6, Blocks.SMITHING_TABLE); m.p(-6, 0, -5, Blocks.BLAST_FURNACE); }   // ferraria do pátio
        if (n >= 8) for (int z = -3; z <= 3; z += 3) { m.p(6, 0, z, CERCA[Math.min(f, 3)]); m.p(6, 1, z, LUZ[Math.min(f, 3)]); m.p(-6, 0, z, CERCA[Math.min(f, 3)]); m.p(-6, 1, z, LUZ[Math.min(f, 3)]); }
        if (n >= 9) { for (int x = 5; x <= 7; x++) for (int z = 1; z <= 3; z++) m.p(x, 3, z, laje(TELHA_LAJE[tf], false)); m.coluna(5, 0, 2, 1, Blocks.OAK_FENCE); m.coluna(5, 0, 2, 3, Blocks.OAK_FENCE); m.p(7, 0, 2, Blocks.HAY_BLOCK); m.p(6, 0, 2, Blocks.HAY_BLOCK); }   // estábulo
        if (n >= 11) for (int a = -7; a <= 7; a++) if (Math.abs(a) >= 3 && Math.abs(a) <= 5) { m.p(a, 0, -6, folhas(Blocks.AZALEA_LEAVES)); m.p(a, 0, -7, folhas(Math.floorMod(a, 2) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES)); }   // jardim
        if (n >= 12) { arvore(m, -6, 2, 4); }
        if (n >= 13) for (int sx = -1; sx <= 1; sx += 2) {   // fontes ao lado do caminho
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) m.p(sx * 3 + a, 0, 6 + c, a == 0 && c == 0 ? Blocks.QUARTZ_PILLAR : Blocks.QUARTZ_SLAB);
            m.p(sx * 3, 1, 6, Blocks.SEA_LANTERN);
        }
        if (n >= 14) for (int sx = -1; sx <= 1; sx += 2) for (int z = -10; z <= 10; z += 5) { m.p(sx * 10, 0, z, Blocks.DIORITE_WALL); m.p(sx * 10, 1, z, Blocks.SEA_LANTERN); }
        if (n >= 15) for (int a = -6; a <= 6; a += 4) { m.p(a, hm, -8, Blocks.GOLD_BLOCK); m.p(a, hm, 8, Blocks.GOLD_BLOCK); m.p(-8, hm, a, Blocks.GOLD_BLOCK); m.p(8, hm, a, Blocks.GOLD_BLOCK); }
    }

    /** Agulha: uma coluna que afina, com {@code corpo} blocos de altura em cada degrau. Devolve a altura do topo. */
    private static int agulhaAlta(Planta m, int cx, int cz, int f, int y, int corpo) {
        int r = 2;
        for (int a = -r; a <= r; a++) {
            m.p(cx + a, y, cz - r, escada(TELHA_ESCADA[f], Direction.SOUTH, false)); m.p(cx + a, y, cz + r, escada(TELHA_ESCADA[f], Direction.NORTH, false));
            if (Math.abs(a) < r) { m.p(cx - r, y, cz + a, escada(TELHA_ESCADA[f], Direction.EAST, false)); m.p(cx + r, y, cz + a, escada(TELHA_ESCADA[f], Direction.WEST, false)); }
        }
        for (int k = 0; k < corpo; k++) for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if (a != 0 || c != 0) m.p(cx + a, y + 1 + k, cz + c, TELHA[f]);
        int y2 = y + 1 + corpo;
        for (int a = -1; a <= 1; a++) {
            m.p(cx + a, y2, cz - 1, escada(TELHA_ESCADA[f], Direction.SOUTH, false)); m.p(cx + a, y2, cz + 1, escada(TELHA_ESCADA[f], Direction.NORTH, false));
        }
        m.p(cx - 1, y2, cz, escada(TELHA_ESCADA[f], Direction.EAST, false)); m.p(cx + 1, y2, cz, escada(TELHA_ESCADA[f], Direction.WEST, false));
        for (int k = 0; k < Math.max(1, corpo / 2); k++) m.p(cx, y2 + k, cz, TELHA[f]);
        return y2 + Math.max(1, corpo / 2) - 1;
    }

    /** Desenha o modelo no mundo: limpa a área, coloca os blocos e acerta cercas, vidraças e degraus. */
    public static int desenhar(ServerLevel n, int cx, int cz, Tipo t, int nivel, int cor) {
        Planta m = montar(t, nivel, cor);
        int r = t.lado / 2, y0 = Terra.CHAO + 1;
        BlockState ar = Blocks.AIR.defaultBlockState(), grama = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) {
            for (int y = y0 + ALTURA_MAX; y >= y0; y--) { pos.set(x, y, z); if (!n.getBlockState(pos).isAir()) n.setBlock(pos, ar, 2 | 16); }
            pos.set(x, Terra.CHAO, z);
            if (!m.blocos.containsKey(new BlockPos(x - cx, -1, z - cz)) && n.getBlockState(pos) != grama) n.setBlock(pos, grama, 2 | 16);
        }
        for (Map.Entry<BlockPos, BlockState> e : m.blocos.entrySet()) {
            pos.set(cx + e.getKey().getX(), y0 + e.getKey().getY(), cz + e.getKey().getZ());
            n.setBlock(pos, e.getValue(), 2 | 16);
        }
        for (int passada = 0; passada < 2; passada++) for (BlockPos rel : m.blocos.keySet()) {
            pos.set(cx + rel.getX(), y0 + rel.getY(), cz + rel.getZ());
            BlockState atual = n.getBlockState(pos);
            if (atual.isAir() || atual.is(Blocks.FARMLAND) || atual.is(Blocks.WATER) || atual.getBlock() instanceof CropBlock || atual.is(Blocks.RAIL)) continue;
            BlockState certo = Block.updateFromNeighbourShapes(atual, n, pos);
            if (certo != atual && !certo.isAir()) n.setBlock(pos, certo, 2 | 16);
        }
        return m.topo;
    }

    // ------------------------------------------------------------------ muralha (em volta do reino)

    /** Onde ficam os quatro portões: {dx, dz} a partir do centro, na ordem sul, norte, leste, oeste. */
    /** Estrutura danificada na guerra: buracos no telhado e nas paredes, entulho no chão em volta. */
    public static void danificar(ServerLevel n, int cx, int cz, Balanco.Tipo tipo, int nivel) {
        int raio = tipo.lado / 2, topo = Terra.CHAO + 2 + altura(tipo, nivel);
        for (int x = cx - raio; x <= cx + raio; x++) for (int z = cz - raio; z <= cz + raio; z++) for (int y = Terra.CHAO + 3; y <= topo; y++) {
            int h = Math.floorMod(x * 73428767 ^ z * 91227331 ^ y * 3571, 100);
            if (h >= 24) continue;
            BlockPos p = new BlockPos(x, y, z);
            if (!n.getBlockState(p).isAir()) n.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        for (int i = 0; i < 6; i++) {
            int x = cx - raio + Math.floorMod(cx * 31 + i * 17, tipo.lado), z = cz - raio + Math.floorMod(cz * 13 + i * 29, tipo.lado);
            BlockPos p = new BlockPos(x, Terra.CHAO + 1, z);
            if (n.getBlockState(p).isAir()) n.setBlock(p, (i % 2 == 0 ? Blocks.COBBLESTONE : Blocks.COARSE_DIRT).defaultBlockState(), 2 | 16);
        }
    }

    public static int[][] portoes(int raio) { return new int[][]{{0, raio}, {0, -raio}, {raio, 0}, {-raio, 0}}; }

    public static int alturaMuralha(int nivel) { return nivel <= 0 ? 0 : 3 + faixa(nivel); }

    /** Tira a muralha desenhada no raio dado (e o que estiver no caminho dela). */
    public static void apagarMuralha(ServerLevel n, int cx, int cz, int raio) {
        if (raio <= 0) return;
        BlockState ar = Blocks.AIR.defaultBlockState(), grama = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int a = -raio - 1; a <= raio + 1; a++) for (int l = 0; l < 4; l++) for (int e = -1; e <= 1; e++) {
            int x = l == 0 ? cx + a : l == 1 ? cx + a : l == 2 ? cx - raio + e : cx + raio + e;
            int z = l == 0 ? cz - raio + e : l == 1 ? cz + raio + e : cz + a;
            for (int y = Terra.CHAO + 16; y > Terra.CHAO; y--) { pos.set(x, y, z); if (!n.getBlockState(pos).isAir()) n.setBlock(pos, ar, 2 | 16); }
            pos.set(x, Terra.CHAO, z);
            if (n.getBlockState(pos) != grama) n.setBlock(pos, grama, 2 | 16);
        }
    }

    /**
     * Desenha a muralha: um quadrado de raio {@code raio} em volta do centro, com torreões nos cantos e um portão de 3 blocos
     * no meio de cada lado. fechados[i] diz se o portão i (sul, norte, leste, oeste) está fechado com grade.
     */
    public static void desenharMuralha(ServerLevel n, int cx, int cz, int raio, int nivel, int cor, boolean[] fechados) {
        apagarMuralha(n, cx, cz, raio);
        int f = faixa(nivel), h = alturaMuralha(nivel), y0 = Terra.CHAO + 1;
        java.util.List<BlockPos> postos = new java.util.ArrayList<>();
        if (nivel <= 0) {   // em obra: só os andaimes dos cantos e dos portões
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) for (int y = 0; y < 3; y++) n.setBlock(new BlockPos(cx + sx * raio, y0 + y, cz + sz * raio), Blocks.SCAFFOLDING.defaultBlockState(), 2 | 16);
            return;
        }
        Block muro = f == 0 ? Blocks.SPRUCE_LOG : MURO[f], muro2 = f == 0 ? Blocks.STRIPPED_SPRUCE_LOG : MURO_2[f], ameia = f == 0 ? Blocks.SPRUCE_FENCE : MURO_TOPO[f];
        Block grade = f == 0 ? Blocks.SPRUCE_FENCE : Blocks.IRON_BARS;
        BlockState chao = (f == 0 ? Blocks.COARSE_DIRT : BASE[f]).defaultBlockState();
        for (int a = -raio; a <= raio; a++) for (int l = 0; l < 4; l++) {
            int x = l == 0 ? cx + a : l == 1 ? cx + a : l == 2 ? cx - raio : cx + raio;
            int z = l == 0 ? cz - raio : l == 1 ? cz + raio : cz + a;
            boolean vao = Math.abs(a) <= 1, batente = Math.abs(a) == 2, canto = Math.abs(a) == raio;
            int portao = l == 0 ? 1 : l == 1 ? 0 : l == 2 ? 3 : 2;   // l: norte, sul, oeste, leste → índice em portoes()
            n.setBlock(new BlockPos(x, Terra.CHAO, z), vao ? Blocks.COBBLESTONE.defaultBlockState() : chao, 2 | 16);
            int alt = canto || batente ? h + 2 : h;
            for (int y = 0; y < alt; y++) {
                BlockState s;
                if (vao && y < 3) s = fechados != null && fechados[portao] ? grade.defaultBlockState() : Blocks.AIR.defaultBlockState();
                else s = (canto || batente ? (f == 4 ? Blocks.QUARTZ_PILLAR : f == 0 ? Blocks.SPRUCE_LOG : NOBRE[Math.max(2, Math.min(3, f))]) : Math.floorMod(a * 13 + y * 7, 9) == 0 ? muro2 : muro).defaultBlockState();
                BlockPos p = new BlockPos(x, y0 + y, z);
                n.setBlock(p, s, 2 | 16);
                if (vao && y < 3 && !s.isAir()) postos.add(p);
            }
            BlockPos topo = new BlockPos(x, y0 + alt, z);
            if (canto || batente) n.setBlock(topo, (batente ? estandarte(cor) : LUZ[Math.min(f, 3)]).defaultBlockState(), 2 | 16);
            else if (Math.floorMod(a, 2) == 0) { n.setBlock(topo, ameia.defaultBlockState(), 2 | 16); postos.add(topo); }
        }
        for (int passada = 0; passada < 2; passada++) for (BlockPos p : postos) {
            BlockState atual = n.getBlockState(p);
            if (atual.isAir()) continue;
            BlockState certo = Block.updateFromNeighbourShapes(atual, n, p);
            if (certo != atual && !certo.isAir()) n.setBlock(p, certo, 2 | 16);
        }
    }

    /** Altura (acima do chão) do ponto mais alto do modelo, para pendurar o letreiro. */
    public static int altura(Tipo t, int nivel) { return montar(t, nivel, 0).topo; }

    /** Altura (a partir do chão da estrutura) do piso do topo da Torre de Arqueiros, onde ficam os vigias. */
    public static int pisoTorre(int nivel) { return 5 + faixa(nivel) + ((nivel - 1) % 3) / 2; }
}
