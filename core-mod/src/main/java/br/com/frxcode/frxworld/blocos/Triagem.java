package br.com.frxcode.frxworld.blocos;

import br.com.frxcode.frxworld.protecao.Terrenos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.text.Normalizer;
import java.util.*;

/**
 * Mesa de Triagem: guarda os itens da mochila do jogador nos baús em volta, cada um no baú da sua categoria.
 *  - Baús, barris e armazéns do Sophisticated Storage até 48 blocos para cada lado e de 8 abaixo a 16 acima da mesa, só onde o jogador pode mexer (terrenos).
 *  - O que o baú guarda: uma placa colada nele (ou em cima) com o nome da categoria ("Espadas", "Armaduras", "Diamantes", "Diversos"...);
 *    ou uma moldura com um item de exemplo; ou, sem nada disso, o que ele já tem (só um tipo de item = baú daquele item; quase tudo de uma
 *    categoria = baú daquela categoria).
 *  - Ordem: baú daquele item, baú da categoria (ou do grupo: armas, ferramentas, armaduras), baú que já tem o mesmo item, baú "Diversos".
 *  - Fica na mochila: a barra rápida (com Shift, só o item da mão fica), moedas, mochilas e caixas de shulker, e o que não coube.
 */
public final class Triagem {
    private static final int RAIO = 48, ABAIXO = 8, ACIMA = 16, MAX_BAUS = 400;   // cobre uma casa de ~96 × 96 com a mesa no meio

    private Triagem() {}

    // ------------------------------------------------------------------ categorias

    /** Código, nome bonito e palavras que valem na placa. */
    private record Cat(String id, String nome, String... palavras) {}

    private static final List<Cat> CATS = List.of(
            new Cat("espadas", "Espadas", "espada"), new Cat("machados", "Machados", "machado"), new Cat("picaretas", "Picaretas", "picareta"),
            new Cat("pas", "Pás", "pa", "pas"), new Cat("enxadas", "Enxadas", "enxada"), new Cat("arcos", "Arcos e bestas", "arco", "besta"),
            new Cat("flechas", "Flechas", "flecha"), new Cat("escudos", "Escudos", "escudo"),
            new Cat("lancas", "Lanças e tridentes", "lanca", "tridente"), new Cat("armas_outras", "Outras armas", "outras armas", "martelo", "maca", "cajado", "foice", "adaga", "manopla"),
            new Cat("capacetes", "Capacetes", "capacete", "elmo"), new Cat("peitorais", "Peitorais", "peitoral"), new Cat("calcas", "Calças", "calca", "perneira"),
            new Cat("botas", "Botas", "bota"), new Cat("aneis", "Anéis", "anel", "aneis"), new Cat("acessorios", "Acessórios", "acessorio", "amuleto", "colar", "cinto"),
            new Cat("minerios", "Minérios", "minerio"), new Cat("lingotes", "Lingotes", "lingote", "metal"), new Cat("gemas", "Gemas", "gema", "diamante", "esmeralda", "joia"),
            new Cat("comida", "Comida", "comida", "alimento"), new Cat("pocoes", "Poções", "poca", "pocao", "pocoes"), new Cat("livros", "Livros", "livro", "encant", "tomo", "pergaminho"),
            new Cat("drops", "Restos de monstros", "drop", "resto de monstro", "monstro"), new Cat("plantas", "Plantas e sementes", "planta", "semente", "muda", "flor"),
            new Cat("montaria", "Montaria", "cavalo", "montaria", "sela", "armadura de cavalo", "armadura para cavalo"),
            new Cat("madeira", "Madeira", "madeira", "tronco", "tabua"), new Cat("pedras", "Pedras", "pedra"), new Cat("blocos", "Blocos", "bloco"),
            // grupos (aceitam várias categorias)
            new Cat("armaduras", "Armaduras", "armadura"), new Cat("armas", "Armas", "arma"), new Cat("ferramentas", "Ferramentas", "ferramenta"),
            new Cat("diversos", "Diversos", "diverso", "resto", "outro", "geral", "misc"));

    private static final Map<String, Set<String>> GRUPOS = Map.of(
            "armas", Set.of("espadas", "machados", "arcos", "flechas", "escudos", "lancas", "armas_outras"),
            "ferramentas", Set.of("picaretas", "pas", "enxadas", "machados"),
            "armaduras", Set.of("capacetes", "peitorais", "calcas", "botas"),
            "acessorios", Set.of("aneis"));

    private static String nomeDe(String id) {
        for (Cat c : CATS) if (c.id.equals(id)) return c.nome;
        return id;
    }

    private static String normalizar(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    /**
     * Categorias escritas numa placa (uma placa pode ter mais de uma: "Livros e Poções"). Quando um nome está dentro de outro maior,
     * vale o maior: "Armadura de cavalo" é Montaria, não Armaduras.
     */
    static List<String> placaTeste(String texto) { return daPlaca(texto); }

    private static List<String> daPlaca(String texto) {
        String t = " " + normalizar(texto) + " ";
        List<int[]> achados = new ArrayList<>();   // início, fim, índice da categoria
        if (t.isBlank()) return List.of();
        for (int ci = 0; ci < CATS.size(); ci++)
            for (String p : CATS.get(ci).palavras) {
                String w = p.trim(), chave = w.length() <= 3 ? " " + w + " " : w;
                for (int i = t.indexOf(chave); i >= 0; i = t.indexOf(chave, i + 1)) achados.add(new int[]{i, i + chave.length(), ci});
            }
        List<String> ids = new ArrayList<>();
        for (int[] a : achados) {
            boolean dentro = false;
            for (int[] o : achados)
                if (o != a && o[0] <= a[0] && o[1] >= a[1] && (o[1] - o[0]) > (a[1] - a[0]) && o[2] != a[2]) { dentro = true; break; }
            String id = CATS.get(a[2]).id;
            if (!dentro && !ids.contains(id)) ids.add(id);
        }
        return ids;
    }

    private static TagKey<Item> tag(String ns, String caminho) { return TagKey.create(Registries.ITEM, new ResourceLocation(ns, caminho)); }

    private static final TagKey<Item> ORES = tag("forge", "ores"), RAW = tag("forge", "raw_materials"), INGOTS = tag("forge", "ingots"),
            NUGGETS = tag("forge", "nuggets"), GEMS = tag("forge", "gems"), STORAGE = tag("forge", "storage_blocks"), SEEDS = tag("forge", "seeds"),
            STONE = tag("forge", "stone"), COBBLE = tag("forge", "cobblestone"), RING = tag("curios", "ring");

    private static final Set<String> DROPS = Set.of("minecraft:bone", "minecraft:bone_meal", "minecraft:string", "minecraft:rotten_flesh", "minecraft:gunpowder",
            "minecraft:spider_eye", "minecraft:ender_pearl", "minecraft:slime_ball", "minecraft:blaze_rod", "minecraft:blaze_powder", "minecraft:leather",
            "minecraft:feather", "minecraft:phantom_membrane", "minecraft:ghast_tear", "minecraft:magma_cream", "minecraft:prismarine_shard",
            "minecraft:prismarine_crystals", "minecraft:ink_sac", "minecraft:glow_ink_sac", "minecraft:rabbit_hide", "minecraft:scute", "minecraft:shulker_shell");

    /** Categoria de um item. */
    static String categoria(ItemStack s) {
        Item it = s.getItem();
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(it);
        String ns = id == null ? "" : id.getNamespace();
        if (it instanceof SwordItem) return "espadas";
        if (it instanceof AxeItem) return "machados";
        if (it instanceof PickaxeItem) return "picaretas";
        if (it instanceof ShovelItem) return "pas";
        if (it instanceof HoeItem) return "enxadas";
        if (it instanceof ProjectileWeaponItem) return "arcos";
        if (it instanceof ArrowItem) return "flechas";
        if (it instanceof ShieldItem) return "escudos";
        if (it instanceof ArmorItem a) return switch (a.getType()) { case HELMET -> "capacetes"; case CHESTPLATE -> "peitorais"; case LEGGINGS -> "calcas"; default -> "botas"; };
        if (it instanceof TridentItem) return "lancas";
        if (it instanceof ElytraItem) return "peitorais";
        // itens de mod que não herdam das classes do jogo: pelo que fazem
        if (s.canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK)) return "escudos";
        if (!(it instanceof BlockItem) && s.getMaxStackSize() == 1) {
            switch (net.minecraft.world.entity.LivingEntity.getEquipmentSlotForItem(s)) {
                case HEAD: return "capacetes";
                case CHEST: return "peitorais";
                case LEGS: return "calcas";
                case FEET: return "botas";
                default: break;
            }
        }
        if (s.canPerformAction(net.minecraftforge.common.ToolActions.SWORD_SWEEP)) return "espadas";
        if (s.canPerformAction(net.minecraftforge.common.ToolActions.PICKAXE_DIG)) return "picaretas";
        if (s.canPerformAction(net.minecraftforge.common.ToolActions.AXE_DIG)) return "machados";
        if (s.canPerformAction(net.minecraftforge.common.ToolActions.SHOVEL_DIG)) return "pas";
        if (s.canPerformAction(net.minecraftforge.common.ToolActions.HOE_DIG)) return "enxadas";
        if (s.is(RING) || ns.equals("ringsofascension")) return "aneis";
        if (s.getTags().anyMatch(t -> t.location().getNamespace().equals("curios"))) return "acessorios";
        if (it instanceof PotionItem) return "pocoes";
        if (it instanceof HorseArmorItem || it instanceof SaddleItem || it instanceof LeadItem) return "montaria";
        if (it instanceof EnchantedBookItem || it == Items.BOOK || it == Items.WRITABLE_BOOK || it == Items.WRITTEN_BOOK || it == Items.KNOWLEDGE_BOOK
                || it instanceof br.com.frxcode.frxworld.habilidades.ItemTomo) return "livros";
        if (!(it instanceof BlockItem) && id != null && (id.getPath().contains("book") || id.getPath().contains("tome") || id.getPath().contains("tomo") || id.getPath().contains("scroll"))) return "livros";
        if (s.getMaxStackSize() == 1 && !(it instanceof BlockItem) && temDano(s)) return "armas_outras";   // martelos, cajados, adagas de mod...
        if (it instanceof FishingRodItem || it instanceof ShearsItem || it instanceof FlintAndSteelItem || it instanceof CompassItem
                || it == Items.CLOCK || it instanceof SpyglassItem || it instanceof BrushItem) return "ferramentas";
        if (it.isEdible()) return "comida";
        if (s.is(ORES) || s.is(RAW)) return "minerios";
        if (s.is(GEMS) || it == Items.DIAMOND || it == Items.EMERALD) return "gemas";
        if (s.is(INGOTS) || s.is(NUGGETS) || s.is(STORAGE)) return "lingotes";
        if (id != null && DROPS.contains(id.toString())) return "drops";
        if (s.is(ItemTags.SAPLINGS) || s.is(ItemTags.FLOWERS) || s.is(SEEDS) || s.is(ItemTags.LEAVES)) return "plantas";
        if (s.is(ItemTags.LOGS) || s.is(ItemTags.PLANKS) || s.is(ItemTags.WOODEN_SLABS) || s.is(ItemTags.WOODEN_STAIRS)) return "madeira";
        if (s.is(STONE) || s.is(COBBLE) || s.is(ItemTags.STONE_CRAFTING_MATERIALS)) return "pedras";
        if (it instanceof TieredItem) return "ferramentas";
        if (it instanceof BlockItem) return "blocos";
        return "diversos";
    }

    /** Item que dá dano de ataque na mão (arma de mod que não é espada, machado nem arco). */
    private static boolean temDano(ItemStack s) {
        for (net.minecraft.world.entity.ai.attributes.AttributeModifier m : s.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))
            if (m.getAmount() > 0) return true;
        return false;
    }

    /** Testes: quantos itens do jogo caem em cada categoria e quais não têm categoria (vão para Diversos). */
    public static Object[] mapaCategorias() {
        Map<String, Integer> n = new TreeMap<>();
        List<String> semCat = new ArrayList<>();
        for (Item i : ForgeRegistries.ITEMS) {
            ItemStack s = new ItemStack(i);
            if (s.isEmpty()) continue;
            String c;
            try { c = categoria(s); } catch (Exception e) { c = "erro"; }
            n.merge(c, 1, Integer::sum);
            if (c.equals("diversos") && s.getMaxStackSize() == 1 && !(i instanceof BlockItem)) semCat.add(String.valueOf(ForgeRegistries.ITEMS.getKey(i)));
        }
        return new Object[]{n, semCat};
    }

    /** Este baú aceita esta categoria? (nome exato ou o grupo que a contém) */
    private static boolean aceita(String catDoBau, String catDoItem) {
        return catDoBau.equals(catDoItem) || GRUPOS.getOrDefault(catDoBau, Set.of()).contains(catDoItem);
    }

    private static boolean fica(ItemStack s) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(s.getItem());
        if (id == null) return true;
        String ns = id.getNamespace(), p = id.getPath();
        if (ns.equals("frxworld") && p.startsWith("moeda_")) return true;
        if (ns.equals("sophisticatedbackpacks") || ns.equals("travelersbackpack")) return true;
        return s.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock;
    }

    // ------------------------------------------------------------------ baús em volta

    static final class Bau {
        final BlockPos pos; final IItemHandler h; String categoria; Item unico; boolean usado; int guardados;
        /** Todas as categorias do baú (a placa pode ter várias); categoria = a primeira. */
        final List<String> categorias = new ArrayList<>();
        void definir(List<String> cats) { categorias.clear(); categorias.addAll(cats); categoria = cats.isEmpty() ? null : cats.get(0); }
        boolean aceitaCat(String cat) { for (String c : categorias) if (!c.equals("diversos") && aceita(c, cat)) return true; return false; }
        boolean diversos() { return categorias.contains("diversos"); }
        BlockEntity be;
        Bau(BlockPos p, IItemHandler h) { pos = p; this.h = h; }
        boolean vazio() { for (int i = 0; i < h.getSlots(); i++) if (!h.getStackInSlot(i).isEmpty()) return false; return true; }
        boolean tem(Item it) { for (int i = 0; i < h.getSlots(); i++) if (h.getStackInSlot(i).is(it)) return true; return false; }
        String rotulo() {
            if (unico != null) return new ItemStack(unico).getHoverName().getString();
            if (categorias.isEmpty()) return "baú";
            List<String> n = new ArrayList<>();
            for (String c : categorias) n.add(nomeDe(c));
            return String.join(" e ", n);
        }
    }

    private static final java.lang.reflect.Field SAQUE = campoSaque();

    private static java.lang.reflect.Field campoSaque() {
        try { return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.class, "f_59605_"); }
        catch (Throwable t) { return null; }
    }

    /** Baú de masmorra/estrutura que ainda guarda a tabela de saque (nunca foi aberto): ler ou mexer nele geraria o tesouro. */
    static boolean temSaqueGuardado(BlockEntity be) {
        if (!(be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity)) return false;
        try { return SAQUE == null ? be.saveWithoutMetadata().contains("LootTable") : SAQUE.get(be) != null; }
        catch (Throwable t) { return true; }   // na dúvida, fica de fora
    }

    static boolean ehArmazem(BlockEntity be, BlockState st) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        String ns = id == null ? "" : id.getNamespace(), path = id == null ? "" : id.getPath();
        if (ns.equals("lootr") || path.contains("ender_chest")) return false;   // baú de tesouro (um por jogador) e baú do Ender: não são de guardar
        if (temSaqueGuardado(be)) return false;   // baú de estrutura ainda fechado (o tesouro só nasce quando alguém abre): fica de fora
        if (st.getBlock() instanceof ChestBlock) return !(st.hasProperty(ChestBlock.TYPE) && st.getValue(ChestBlock.TYPE) == ChestType.RIGHT);   // baú duplo: só uma metade
        if (st.getBlock() instanceof BarrelBlock) return true;
        if (ns.equals("sophisticatedstorage")) return !path.contains("controller") && !path.contains("link");
        return path.contains("chest") || path.contains("barrel") || path.contains("crate");
    }

    // ------------------------------------------------------------------ baús marcados para a triagem (botão dentro do baú)

    static final String MARCA = "frx_triagem";
    /** Baú vazio que virou o baú de "outros itens" (recebe o que não tem baú certo). */
    static final String OUTROS = "frx_triagem_outros";
    /** Baú vazio que a mesa classificou como continuação de outro que encheu (mesmo item ou mesmas categorias). */
    static final String CLASSE_ITEM = "frx_triagem_item", CLASSE_CAT = "frx_triagem_cat";

    /** O baú vazio passa a ter a mesma classificação do modelo (que está cheio), e isso fica guardado no baú. */
    private static void classificarComo(Bau novo, Bau modelo) {
        CompoundTag t = novo.be == null ? new CompoundTag() : novo.be.getPersistentData();
        if (modelo.unico != null) {
            novo.unico = modelo.unico;
            t.putString(CLASSE_ITEM, String.valueOf(ForgeRegistries.ITEMS.getKey(modelo.unico)));
        } else {
            novo.definir(modelo.categorias);
            t.putString(CLASSE_CAT, String.join(",", modelo.categorias));
        }
        if (novo.be != null) novo.be.setChanged();
    }

    /** Baú marcado pelo dono para a triagem (num baú duplo, vale a marca de qualquer metade). */
    static boolean marcado(ServerLevel nv, BlockPos b) {
        BlockEntity be = nv.getBlockEntity(b);
        if (be != null && be.getPersistentData().getBoolean(MARCA)) return true;
        BlockState st = nv.getBlockState(b);
        if (st.getBlock() instanceof ChestBlock && st.hasProperty(ChestBlock.TYPE) && st.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockEntity outro = nv.getBlockEntity(b.relative(ChestBlock.getConnectedDirection(st)));
            return outro != null && outro.getPersistentData().getBoolean(MARCA);
        }
        return false;
    }

    /** Liga ou desliga a marca (nas duas metades do baú duplo). Devolve o estado novo. */
    static boolean alternar(ServerLevel nv, BlockPos b) {
        boolean novo = !marcado(nv, b);
        List<BlockPos> pos = new ArrayList<>(List.of(b));
        BlockState st = nv.getBlockState(b);
        if (st.getBlock() instanceof ChestBlock && st.hasProperty(ChestBlock.TYPE) && st.getValue(ChestBlock.TYPE) != ChestType.SINGLE)
            pos.add(b.relative(ChestBlock.getConnectedDirection(st)));
        for (BlockPos q : pos) {
            BlockEntity be = nv.getBlockEntity(q);
            if (be == null) continue;
            if (novo) be.getPersistentData().putBoolean(MARCA, true); else be.getPersistentData().remove(MARCA);
            be.setChanged();
        }
        return novo;
    }

    private static List<Bau> baus(ServerLevel nv, BlockPos mesa, ServerPlayer p) { return baus(nv, mesa, b -> Terrenos.podeUsar(p, b)); }

    private static List<Bau> baus(ServerLevel nv, BlockPos mesa, java.util.function.Predicate<BlockPos> pode) {
        List<Bau> lista = baus0(nv, mesa, pode);
        // se o jogador marcou algum baú para a triagem, só os marcados entram; sem nenhum marcado, valem todos
        List<Bau> marcados = new ArrayList<>();
        for (Bau b : lista) if (marcado(nv, b.pos)) marcados.add(b);
        return marcados.isEmpty() ? lista : marcados;
    }

    static List<Bau> baus0(ServerLevel nv, BlockPos mesa, ServerPlayer p) { return baus0(nv, mesa, b -> Terrenos.podeUsar(p, b)); }

    static List<Bau> baus0(ServerLevel nv, BlockPos mesa, java.util.function.Predicate<BlockPos> pode) {
        List<Bau> lista = new ArrayList<>();
        for (int cx = (mesa.getX() - RAIO) >> 4; cx <= (mesa.getX() + RAIO) >> 4; cx++)
            for (int cz = (mesa.getZ() - RAIO) >> 4; cz <= (mesa.getZ() + RAIO) >> 4; cz++) {
                if (!nv.hasChunk(cx, cz)) continue;
                LevelChunk ch = nv.getChunk(cx, cz);
                for (Map.Entry<BlockPos, BlockEntity> e : ch.getBlockEntities().entrySet()) {
                    BlockPos b = e.getKey();
                    if (Math.abs(b.getX() - mesa.getX()) > RAIO || Math.abs(b.getZ() - mesa.getZ()) > RAIO || b.getY() < mesa.getY() - ABAIXO || b.getY() > mesa.getY() + ACIMA) continue;
                    BlockEntity be = e.getValue();
                    if (!ehArmazem(be, be.getBlockState()) || !Terrenos.temLote(b.getX(), b.getZ()) || !pode.test(b)) continue;   // só baús dentro de terreno
                    be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).ifPresent(h -> { Bau nb = new Bau(b.immutable(), h); nb.be = be; lista.add(nb); });
                    if (lista.size() >= MAX_BAUS) return lista;
                }
            }
        return lista;
    }

    /** Descobre o que cada baú guarda: placa, moldura ou o que ele já tem. */
    static void rotular(ServerLevel nv, Bau b) {
        BlockState st = nv.getBlockState(b.pos);
        List<BlockPos> perto = new ArrayList<>();
        perto.add(b.pos);
        if (st.getBlock() instanceof ChestBlock && st.hasProperty(ChestBlock.TYPE) && st.getValue(ChestBlock.TYPE) != ChestType.SINGLE)
            perto.add(b.pos.relative(ChestBlock.getConnectedDirection(st)));
        for (BlockPos q : perto) {
            for (Direction d : Direction.values()) {
                if (nv.getBlockEntity(q.relative(d)) instanceof SignBlockEntity placa) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < 4; i++) sb.append(placa.getFrontText().getMessage(i, false).getString()).append(' ');
                    for (int i = 0; i < 4; i++) sb.append(placa.getBackText().getMessage(i, false).getString()).append(' ');
                    List<String> c = daPlaca(sb.toString());
                    if (!c.isEmpty()) { b.definir(c); return; }
                }
            }
        }
        for (BlockPos q : perto)
            for (ItemFrame f : nv.getEntitiesOfClass(ItemFrame.class, new AABB(q).inflate(0.6))) {
                ItemStack ex = f.getItem();
                if (ex.isEmpty()) continue;
                String cat = categoria(ex);
                // item de pilha ou sem categoria própria (iria para "Diversos" e o baú pegaria tudo): o baú é só daquele item
                if (ex.getMaxStackSize() > 1 || cat.equals("diversos")) b.unico = ex.getItem(); else b.definir(List.of(cat));
                return;
            }
        // baú vazio que a mesa classificou como continuação de um que encheu
        if (b.be != null) {
            CompoundTag t = b.be.getPersistentData();
            if (t.contains(CLASSE_ITEM)) {
                Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(t.getString(CLASSE_ITEM)));
                if (it != null && it != Items.AIR) { b.unico = it; return; }
            }
            if (t.contains(CLASSE_CAT) && !t.getString(CLASSE_CAT).isBlank()) { b.definir(List.of(t.getString(CLASSE_CAT).split(","))); return; }
        }
        // baú vazio que a mesa escolheu para "outros itens" (o que não tinha baú certo): continua sendo
        if (b.be != null && b.be.getPersistentData().getBoolean(OUTROS)) { b.definir(List.of("diversos")); return; }
        // sem placa nem moldura: pelo que já tem dentro
        Map<Item, Integer> itens = new HashMap<>();
        Map<String, Integer> cats = new HashMap<>();
        int total = 0;
        for (int i = 0; i < b.h.getSlots(); i++) {
            ItemStack s = b.h.getStackInSlot(i);
            if (s.isEmpty()) continue;
            itens.merge(s.getItem(), s.getCount(), Integer::sum);
            cats.merge(categoria(s), 1, Integer::sum);
            total++;
        }
        if (total == 0) return;
        if (itens.size() == 1) { b.unico = itens.keySet().iterator().next(); return; }
        Map.Entry<String, Integer> maior = Collections.max(cats.entrySet(), Map.Entry.comparingByValue());
        if (maior.getValue() >= Math.ceil(total * 0.6) && !maior.getKey().equals("diversos")) b.definir(List.of(maior.getKey()));
    }

    // ------------------------------------------------------------------ guardar

    private static ItemStack guardar(Bau b, ItemStack s) {
        ItemStack sobra = ItemHandlerHelper.insertItemStacked(b.h, s, false);
        int foi = s.getCount() - sobra.getCount();
        if (foi > 0) { b.usado = true; b.guardados += foi; }
        return sobra;
    }

    /** A mesa só funciona dentro de um terreno comprado (de qualquer pessoa), no mundo normal. */
    static boolean noTerreno(ServerLevel nv, BlockPos b) {
        return nv.dimension() == net.minecraft.world.level.Level.OVERWORLD && Terrenos.temLote(b.getX(), b.getZ());
    }

    // ------------------------------------------------------------------ de onde sai o que vai ser guardado

    /** 0 = inventário (sem a barra rápida), 1 = a mochila que o jogador está usando, 2 = a mochila (ou baú) em cima da mesa. */
    public static final int INVENTARIO = 0, MOCHILA = 1, MOCHILA_MESA = 2;
    private static final String[] NOME_MODO = {"inventário", "mochila", "mochila da mesa"};

    /** O que esvaziar e o que fazer depois (sincronizar a mochila). */
    private record Fonte(IItemHandler h, Runnable depois) {}

    /** Espaços de acessório (Curios) do jogador, por reflexão, como em protecao/AneisUnicos. */
    private static IItemHandler acessorios(ServerPlayer p) {
        try {
            Object talvez = Class.forName("top.theillusivec4.curios.api.CuriosApi").getMethod("getCuriosInventory", net.minecraft.world.entity.LivingEntity.class).invoke(null, p);
            Object inv = ((net.minecraftforge.common.util.LazyOptional<?>) talvez).resolve().orElse(null);
            if (inv == null) return null;
            Object todos = inv.getClass().getMethod("getEquippedCurios").invoke(inv);
            return todos instanceof IItemHandler h ? h : null;
        } catch (Throwable e) { return null; }
    }

    private static boolean ehMochila(ItemStack s) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(s.getItem());
        return id != null && (id.getNamespace().equals("sophisticatedbackpacks") || id.getNamespace().equals("travelersbackpack")) && !id.getPath().contains("upgrade");
    }

    /** Mochila nas costas: Traveler's Backpack (do próprio mod) ou Sophisticated Backpacks (nas costas, no peito ou na mão). */
    private static Fonte mochilaUsada(ServerPlayer p) {
        try {
            Class<?> cu = Class.forName("com.tiviacz.travelersbackpack.capability.CapabilityUtils");
            if ((Boolean) cu.getMethod("isWearingBackpack", net.minecraft.world.entity.player.Player.class).invoke(null, p)) {
                Object w = cu.getMethod("getBackpackWrapper", net.minecraft.world.entity.player.Player.class).invoke(null, p);
                Object h = w == null ? null : w.getClass().getMethod("getStorage").invoke(w);
                if (h instanceof IItemHandler ih) return new Fonte(ih, () -> {
                    try { cu.getMethod("synchronise", net.minecraft.world.entity.player.Player.class).invoke(null, p); } catch (Throwable ignorado) { }
                });
            }
        } catch (ClassNotFoundException ignorado) { /* sem Traveler's Backpack */ } catch (Throwable e) { br.com.frxcode.frxworld.FrxWorld.LOG.warn("Triagem: não li a Traveler's Backpack: {}", e.toString()); }
        List<ItemStack> candidatas = new ArrayList<>();
        IItemHandler ac = acessorios(p);
        if (ac != null) for (int i = 0; i < ac.getSlots(); i++) candidatas.add(ac.getStackInSlot(i));
        candidatas.add(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
        candidatas.add(p.getMainHandItem());
        candidatas.add(p.getOffhandItem());
        for (ItemStack s : candidatas) {
            if (s.isEmpty() || !ehMochila(s)) continue;
            IItemHandler h = s.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
            if (h != null) return new Fonte(h, () -> p.inventoryMenu.broadcastChanges());
        }
        return null;
    }

    /** Mochila (ou outro baú) posta em cima da mesa. Baú de tesouro e baú do Ender não valem. */
    private static Fonte mochilaDaMesa(ServerLevel nv, BlockPos mesa, ServerPlayer p) {
        BlockPos cima = mesa.above();
        BlockEntity be = nv.getBlockEntity(cima);
        if (be == null || !Terrenos.podeUsar(p, cima)) return null;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(be.getBlockState().getBlock());
        String ns = id == null ? "" : id.getNamespace(), path = id == null ? "" : id.getPath();
        if (ns.equals("lootr") || path.contains("ender_chest") || temSaqueGuardado(be)) return null;
        IItemHandler h = handlerDe(be);
        return h == null ? null : new Fonte(h, be::setChanged);
    }

    private static Fonte fonte(ServerPlayer p, ServerLevel nv, BlockPos mesa, int modo) {
        return switch (modo) {
            case MOCHILA -> mochilaUsada(p);
            case MOCHILA_MESA -> mochilaDaMesa(nv, mesa, p);
            default -> new Fonte(new net.minecraftforge.items.wrapper.RangedWrapper(new net.minecraftforge.items.wrapper.PlayerMainInvWrapper(p.getInventory()), 9, 36),
                    () -> { p.getInventory().setChanged(); p.inventoryMenu.broadcastChanges(); });
        };
    }

    // ------------------------------------------------------------------ automático: mochila (ou baú) em cima da mesa

    /** Resultado de uma rodada de guardar. */
    private record Feito(int guardados, int ficaram, Set<String> semBau) {}

    /** Tira cada pilha da origem, põe no baú certo e devolve o que sobrar (nada duplica). */
    private static Feito guardarDe(IItemHandler origem, List<Bau> baus, BlockPos mesa, java.util.function.Consumer<ItemStack> naoVoltou) {
        int guardados = 0, ficaram = 0;
        // baús vazios e sem placa: o primeiro que precisar (o mais perto da mesa) vira o baú de "outros itens"
        List<Bau> vazios = new ArrayList<>();
        for (Bau b : baus) if (b.unico == null && b.categorias.isEmpty() && b.vazio()) vazios.add(b);
        vazios.sort(java.util.Comparator.comparingDouble(b -> b.pos.distSqr(mesa)));
        Set<String> semBau = new TreeSet<>();
        for (int slot = 0; slot < origem.getSlots(); slot++) {
            ItemStack olhar = origem.getStackInSlot(slot);
            if (olhar.isEmpty() || fica(olhar)) continue;
            ItemStack s = origem.extractItem(slot, olhar.getCount(), false);
            if (s.isEmpty()) continue;
            String cat = categoria(s);
            int antes = s.getCount();
            // 1) baú daquele item  2) baú da categoria  2b) os certos encheram: um baú vazio vira mais um igual
            // 3) baú que já tem o mesmo item  4) Diversos  5) baú vazio vira o de outros itens
            Bau modelo = null;
            for (Bau b : baus) if (b.unico == s.getItem()) { modelo = b; if (!s.isEmpty()) s = guardar(b, s); }
            for (Bau b : baus) if (b.unico == null && b.aceitaCat(cat)) { if (modelo == null) modelo = b; if (!s.isEmpty()) s = guardar(b, s); }
            while (!s.isEmpty() && modelo != null && !vazios.isEmpty()) {
                Bau novo = vazios.remove(0);
                classificarComo(novo, modelo);
                s = guardar(novo, s);
            }
            for (Bau b : baus) if (!s.isEmpty() && b.unico == null && b.categorias.isEmpty() && b.tem(s.getItem())) s = guardar(b, s);
            for (Bau b : baus) if (!s.isEmpty() && b.diversos()) s = guardar(b, s);
            // 5) sem baú para ele: um baú vazio vira o de "outros itens"
            while (!s.isEmpty() && !vazios.isEmpty()) {
                Bau novo = vazios.remove(0);
                if (novo.be != null) { novo.be.getPersistentData().putBoolean(OUTROS, true); novo.be.setChanged(); }
                novo.definir(List.of("diversos"));
                s = guardar(novo, s);
            }
            guardados += antes - s.getCount();
            if (!s.isEmpty()) {
                ficaram += s.getCount();
                semBau.add(nomeDe(cat));
                ItemStack volta = origem.insertItem(slot, s, false);
                if (!volta.isEmpty()) naoVoltou.accept(volta);
            }
        }
        return new Feito(guardados, ficaram, semBau);
    }

    /**
     * Chamado pelo bloco (tick agendado): se há uma mochila ou baú em cima da mesa com itens, manda tudo para os baús,
     * sem ninguém precisar abrir nada. Vale com os baús que o dono do terreno da mesa pode usar.
     * Devolve em quantos ticks olhar de novo.
     */
    static int automatico(ServerLevel nv, BlockPos mesa) {
        if (!noTerreno(nv, mesa)) return 200;
        UUID dono = Terrenos.donoNoPonto(mesa);
        if (dono == null) return 200;
        BlockPos cima = mesa.above();
        BlockEntity be = nv.getBlockEntity(cima);
        if (be == null || !Terrenos.podeUsarComo(dono, cima)) return 40;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(be.getBlockState().getBlock());
        String ns = id == null ? "" : id.getNamespace(), path = id == null ? "" : id.getPath();
        if (ns.equals("lootr") || path.contains("ender_chest") || temSaqueGuardado(be)) return 200;
        IItemHandler h = handlerDe(be);
        if (h == null) return 200;
        boolean tem = false;
        for (int i = 0; i < h.getSlots() && !tem; i++) { ItemStack s = h.getStackInSlot(i); tem = !s.isEmpty() && !fica(s); }
        if (!tem) return 20;
        List<Bau> baus = new ArrayList<>(baus(nv, mesa, b -> Terrenos.podeUsarComo(dono, b)));
        baus.removeIf(b -> b.pos.equals(cima));
        if (baus.isEmpty()) return 200;
        for (Bau b : baus) rotular(nv, b);
        Feito f = guardarDe(h, baus, mesa, sobra -> net.minecraft.world.Containers.dropItemStack(nv, cima.getX() + 0.5, cima.getY() + 1, cima.getZ() + 0.5, sobra));
        be.setChanged();
        if (f.guardados() == 0) return 200;   // nada coube: espera 10 s para não ficar olhando à toa
        Vec3 de = Vec3.atCenterOf(mesa).add(0, 0.6, 0);
        for (Bau b : baus) {
            if (!b.usado) continue;
            Vec3 ate = Vec3.atCenterOf(b.pos);
            for (int i = 1; i <= 6; i++) { Vec3 v = de.lerp(ate, i / 6.0); nv.sendParticles(ParticleTypes.END_ROD, v.x, v.y, v.z, 1, 0, 0, 0, 0); }
        }
        nv.playSound(null, mesa, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.3f, 0.8f);
        return 20;
    }

    private static IItemHandler handlerDe(BlockEntity be) {
        IItemHandler h = be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve()
                .or(() -> be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve()).orElse(null);
        if (h == null) {   // Traveler's Backpack posta: o inventário fica no "wrapper"
            try {
                Object w = be.getClass().getMethod("getWrapper").invoke(be);
                Object s = w == null ? null : w.getClass().getMethod("getStorage").invoke(w);
                if (s instanceof IItemHandler ih) h = ih;
            } catch (Throwable ignorado) { }
        }
        return h;
    }

    /**
     * Guarda o que está em `origem` nos baús que o jogador pode usar em volta da mesa (soltar no espaço de entrada da tela,
     * Shift+clique). Devolve os baús que receberam algo ("" se nenhum; null se não há baú). Não manda mensagem.
     */
    static String guardarHandler(ServerPlayer p, BlockPos mesa, IItemHandler origem, java.util.function.Consumer<ItemStack> naoVoltou) {
        ServerLevel nv = p.serverLevel();
        List<Bau> baus = baus(nv, mesa, p);
        if (baus.isEmpty()) return null;
        for (Bau b : baus) rotular(nv, b);
        guardarDe(origem, baus, mesa, naoVoltou);
        List<String> usados = new ArrayList<>();
        for (Bau b : baus) if (b.usado && usados.size() < 3) usados.add(b.rotulo());
        if (!usados.isEmpty()) nv.playSound(null, mesa, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 0.9f);
        return String.join(", ", usados);
    }

    static boolean ficaComJogador(ItemStack s) { return fica(s); }

    public static void triar(ServerPlayer p, BlockPos mesa, int modo) {
        ServerLevel nv = p.serverLevel();
        if (!noTerreno(nv, mesa)) {
            p.displayClientMessage(Component.literal("A Mesa de Triagem só funciona dentro de um terreno.").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!Terrenos.podeUsar(p, mesa)) {
            p.displayClientMessage(Component.literal("Esta mesa fica no terreno de outra pessoa.").withStyle(ChatFormatting.RED), true);
            return;
        }
        Fonte fonte = fonte(p, nv, mesa, modo);
        if (fonte == null) {
            p.displayClientMessage(Component.literal(modo == MOCHILA ? "Você não está usando mochila (nas costas ou no peito)." : "Ponha uma mochila (ou baú) em cima da mesa.").withStyle(ChatFormatting.RED), true);
            return;
        }
        List<Bau> baus = new ArrayList<>(baus(nv, mesa, p));
        if (modo == MOCHILA_MESA) baus.removeIf(b -> b.pos.equals(mesa.above()));   // o que está em cima da mesa é a origem, não destino
        if (baus.isEmpty()) {
            p.displayClientMessage(Component.literal("Nenhum baú por perto: ponha baús até 48 blocos da mesa.").withStyle(ChatFormatting.RED), true);
            return;
        }
        for (Bau b : baus) rotular(nv, b);
        // tira primeiro da origem e devolve o que sobrar: assim nada duplica se a mochila recusar alguma coisa
        Feito feito = guardarDe(fonte.h(), baus, mesa, volta -> { if (!p.getInventory().add(volta)) p.drop(volta, false); });   // não voltou para o lugar: vai para o jogador
        int guardados = feito.guardados(), ficaram = feito.ficaram();
        Set<String> semBau = feito.semBau();
        fonte.depois().run();

        if (guardados == 0) {
            p.displayClientMessage(Component.literal(ficaram > 0 ? "Nenhum baú aceitou estes itens. Ponha placas nos baús (\"Espadas\", \"Diversos\"...)." : "Nada para guardar.").withStyle(ChatFormatting.YELLOW), true);
            nv.playSound(null, mesa, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.6f, 1f);
            return;
        }
        // rastro de luz até cada baú que recebeu algo
        Vec3 de = Vec3.atCenterOf(mesa).add(0, 0.6, 0);
        StringBuilder resumo = new StringBuilder();
        for (Bau b : baus) {
            if (!b.usado) continue;
            Vec3 ate = Vec3.atCenterOf(b.pos);
            for (int i = 1; i <= 8; i++) {
                Vec3 v = de.lerp(ate, i / 8.0);
                nv.sendParticles(ParticleTypes.END_ROD, v.x, v.y, v.z, 1, 0, 0, 0, 0);
            }
            if (resumo.length() < 220) resumo.append(resumo.length() > 0 ? " · " : "").append(b.rotulo()).append(' ').append(b.guardados);
        }
        nv.playSound(null, mesa, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.8f, 1.2f);
        nv.playSound(null, mesa, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 0.8f);
        p.sendSystemMessage(Component.literal("▦ Triagem (" + NOME_MODO[Math.max(0, Math.min(2, modo))] + "): " + guardados + " itens guardados").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" (" + resumo + ")").withStyle(ChatFormatting.GRAY)));
        if (ficaram > 0) p.sendSystemMessage(Component.literal("  " + ficaram + " ficaram com você, sem baú para: " + String.join(", ", semBau) + " (continuam onde estavam). Ponha um baú vazio por perto: ele vira o baú de outros itens.").withStyle(ChatFormatting.YELLOW));
    }
}
