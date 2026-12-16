package br.com.frxcode.frxworld.reinos;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.moedas.Banco;
import br.com.frxcode.frxworld.moedas.Moedas;
import br.com.frxcode.frxworld.progressao.ConfigJogo;
import br.com.frxcode.frxworld.rede.AbrirMenu;
import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import com.google.gson.JsonObject;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Feiticeiro (NPC de papel "feiticeiro", posto por admin com /frx npc aqui feiticeiro): vende livros encantados de todos os
 * encantamentos do jogo que cabem em livro (menos maldições), em qualquer nível até o máximo de cada um.
 * Como a mesa de encantamentos, mas com moedas de ouro no lugar do lápis-lazúli: cada livro custa moedas (bolsa e, se faltar,
 * banco), níveis de experiência e um livro comum. O preço cresce com o nível (nível ^ expoente) e com a raridade do
 * encantamento (os de tesouro, como Remendo, ainda multiplicam). Limite de livros por dia por personagem.
 * Números no painel (Economia → Feiticeiro), seção "feiticeiro" da configuração.
 */
public final class Feiticeiro {
    public static final int COMPRAR = 1;
    private static final String CHAVE = "frx_feiticeiro";
    /** Abas do menu: 0 armadura, 1 armas, 2 ferramentas, 3 arcos e bestas, 4 água (vara e tridente), 5 outros. */
    public static final String[] ABAS = {"Armadura", "Armas", "Ferramentas", "Arcos", "Água", "Outros"};

    private Feiticeiro() {}

    // ------------------------------------------------------------------ configuração

    private static double num(String k, double padrao) {
        try { JsonObject c = ConfigJogo.secaoCrua("feiticeiro"); if (c != null && c.has(k)) return c.get(k).getAsDouble(); } catch (Exception ignorado) { }
        return padrao;
    }

    public static boolean ativo() {
        try { JsonObject c = ConfigJogo.secaoCrua("feiticeiro"); if (c != null && c.has("ativo")) return c.get("ativo").getAsBoolean(); } catch (Exception ignorado) { }
        return true;
    }

    public static int limiteDiario() { return (int) Math.max(1, num("limiteDiario", 3)); }

    private static double peso(Enchantment e) {
        double r = switch (e.getRarity()) {
            case COMMON -> num("multComum", 1);
            case UNCOMMON -> num("multIncomum", 1.5);
            case RARE -> num("multRaro", 2.5);
            case VERY_RARE -> num("multMuitoRaro", 4);
        };
        return e.isTreasureOnly() ? r * num("multTesouro", 3) : r;
    }

    record Custo(long moedas, int xp) {}

    /** Padrão: Furtividade Ágil III por 10 ouro (pedido do Flavio em 10/12: cara demais para o que faz). */
    private static final java.util.Map<String, Long> PRECOS_PADRAO = java.util.Map.of("minecraft:swift_sneak", 1000L);

    /** Preço do nível máximo definido à parte para este encantamento (cobre), ou -1. */
    private static long precoFixo(Enchantment e) {
        String id = String.valueOf(ForgeRegistries.ENCHANTMENTS.getKey(e));
        try {
            JsonObject c = ConfigJogo.secaoCrua("feiticeiro");
            if (c != null && c.has("precos") && c.get("precos").isJsonObject()) {
                JsonObject p = c.getAsJsonObject("precos");
                return p.has(id) ? Math.max(0, p.get(id).getAsLong()) : -1;
            }
        } catch (Exception ignorado) { }
        return PRECOS_PADRAO.getOrDefault(id, -1L);
    }

    /** Moedas (cobre) e níveis de experiência de um livro do encantamento no nível dado. */
    static Custo custo(Enchantment e, int nivel) {
        double m = peso(e), exp = num("expoente", 1.5);
        long moedas = Math.round(num("moedasPorNivel", 250) * m * Math.pow(nivel, exp));
        // preço próprio de um encantamento (painel: "precos", id → cobre do nível máximo); os níveis de baixo seguem a mesma curva
        long fixo = precoFixo(e);
        if (fixo >= 0) moedas = Math.round(fixo * Math.pow((double) nivel / Math.max(1, e.getMaxLevel()), exp));
        int xp = (int) Math.min(num("xpMax", 30), Math.round(num("xpBase", 5) + num("xpPorNivel", 3) * nivel * m));
        return new Custo(Math.max(0, moedas), Math.max(0, xp));
    }

    // ------------------------------------------------------------------ catálogo

    /** Todos os encantamentos que cabem num livro, menos as maldições, em ordem fixa (pelo id) para o índice valer dos dois lados. */
    static List<Enchantment> catalogo() {
        List<Enchantment> l = new ArrayList<>();
        for (Enchantment e : ForgeRegistries.ENCHANTMENTS.getValues())
            if (!e.isCurse() && e.isAllowedOnBooks() && e.getMaxLevel() >= 1) l.add(e);
        l.sort(Comparator.comparing(e -> String.valueOf(ForgeRegistries.ENCHANTMENTS.getKey(e))));
        return l;
    }

    static int aba(Enchantment e) {
        String c = e.category == null ? "" : e.category.name();
        if (c.startsWith("ARMOR") || c.equals("WEARABLE")) return 0;
        if (c.equals("WEAPON")) return 1;
        if (c.equals("DIGGER")) return 2;
        if (c.equals("BOW") || c.equals("CROSSBOW")) return 3;
        if (c.equals("FISHING_ROD") || c.equals("TRIDENT")) return 4;
        return 5;
    }

    // ------------------------------------------------------------------ limite diário

    private static long hoje() { return (System.currentTimeMillis() - 3 * 3_600_000L) / 86_400_000L; }   // vira à meia-noite de Brasília

    private static CompoundTag pers(ServerPlayer p) {
        CompoundTag raiz = p.getPersistentData();
        if (!raiz.contains(Player.PERSISTED_NBT_TAG)) raiz.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return raiz.getCompound(Player.PERSISTED_NBT_TAG);
    }

    static int compradosHoje(ServerPlayer p) {
        CompoundTag d = pers(p).getCompound(CHAVE);
        return d.getLong("dia") == hoje() ? d.getInt("n") : 0;
    }

    private static void contar(ServerPlayer p) {
        CompoundTag d = new CompoundTag();
        d.putLong("dia", hoje());
        d.putInt("n", compradosHoje(p) + 1);
        pers(p).put(CHAVE, d);
    }

    // ------------------------------------------------------------------ pagamento

    private static int livros(ServerPlayer p) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(Items.BOOK)) n += s.getCount();
        return n;
    }

    private static void tirarLivro(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) if (s.is(Items.BOOK)) { s.shrink(1); return; }
    }

    /** Paga com a bolsa e, se faltar, com o banco. */
    private static boolean pagar(ServerPlayer p, long valor) {
        long bolsa = Moedas.contar(p), banco = Banco.saldo(p);
        if (bolsa + banco < valor) return false;
        long daBolsa = Math.min(bolsa, valor);
        if (daBolsa > 0 && !Moedas.cobrar(p, daBolsa)) return false;
        if (valor - daBolsa > 0) Banco.definirSaldo(p, banco - (valor - daBolsa));
        return true;
    }

    // ------------------------------------------------------------------ menu

    public static void abrir(ServerPlayer p, Entity npc) { enviar(p, npc, "", true, -1); }

    private static void enviar(ServerPlayer p, Entity npc, String msg, boolean ok, int comprado) {
        CompoundTag d = new CompoundTag();
        d.putInt("npc", npc.getId());
        d.putString("nome", npc.getCustomName() != null ? npc.getCustomName().getString() : "Feiticeiro");
        d.putLong("bolsa", Moedas.contar(p));
        d.putLong("banco", Banco.saldo(p));
        d.putInt("xp", p.experienceLevel);
        d.putBoolean("criativo", p.isCreative());
        d.putInt("livros", livros(p));
        d.putInt("limite", limiteDiario());
        d.putInt("usados", compradosHoje(p));
        d.putBoolean("ativo", ativo());
        d.putString("msg", msg);
        d.putBoolean("ok", ok);
        d.putInt("comprado", comprado);
        ListTag l = new ListTag();
        for (Enchantment e : catalogo()) {
            CompoundTag o = new CompoundTag();
            o.putString("id", String.valueOf(ForgeRegistries.ENCHANTMENTS.getKey(e)));
            o.putInt("max", e.getMaxLevel());
            o.putInt("aba", aba(e));
            o.putInt("raridade", e.getRarity().ordinal());
            o.putBoolean("tesouro", e.isTreasureOnly());
            long[] mo = new long[e.getMaxLevel()];
            int[] xp = new int[e.getMaxLevel()];
            for (int n = 1; n <= e.getMaxLevel(); n++) { Custo c = custo(e, n); mo[n - 1] = c.moedas(); xp[n - 1] = c.xp(); }
            o.put("moedas", new LongArrayTag(mo));
            o.put("niveis", new IntArrayTag(xp));
            l.add(o);
        }
        d.put("encs", l);
        Rede.CANAL.send(PacketDistributor.PLAYER.with(() -> p), new AbrirMenu("feiticeiro", d));
    }

    /** AcaoMenu "feiticeiro": COMPRAR com valor = índice no catálogo × 100 + nível. */
    public static void acao(ServerPlayer p, AcaoMenu a) {
        Entity npc = p.level().getEntity(a.npc());
        if (npc == null || npc.distanceToSqr(p) > 144 || !"feiticeiro".equals(npc.getPersistentData().getString("frx_papel"))) return;
        if (a.acao() != COMPRAR) { enviar(p, npc, "", true, -1); return; }
        List<Enchantment> cat = catalogo();
        int i = (int) (a.valor() / 100), nivel = (int) (a.valor() % 100);
        if (i < 0 || i >= cat.size()) { enviar(p, npc, "", true, -1); return; }
        Enchantment e = cat.get(i);
        nivel = Math.max(1, Math.min(e.getMaxLevel(), nivel));
        Custo c = custo(e, nivel);
        String nome = e.getFullname(nivel).getString();
        String msg;
        boolean ok = false;
        if (!ativo()) msg = "O feiticeiro está meditando. Volte mais tarde.";
        else if (compradosHoje(p) >= limiteDiario()) msg = "Por hoje chega: são " + limiteDiario() + " livros por dia. Os astros se realinham à meia-noite.";
        else if (livros(p) < 1) msg = "Traga um livro comum: é nele que a magia é escrita.";
        else if (!p.isCreative() && p.experienceLevel < c.xp()) msg = "Faltam níveis de experiência: são " + c.xp() + ", você tem " + p.experienceLevel + ".";
        else if (Moedas.contar(p) + Banco.saldo(p) < c.moedas()) msg = "Faltam moedas: " + nome + " custa " + Moedas.texto(c.moedas()) + ".";
        else if (!pagar(p, c.moedas())) msg = "Não consegui cobrar as moedas.";
        else {
            tirarLivro(p);
            if (!p.isCreative()) p.giveExperienceLevels(-c.xp());
            ItemStack livro = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, nivel));
            if (!p.getInventory().add(livro)) p.drop(livro, false);
            contar(p);
            p.level().playSound(null, npc.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 1f, 1f);
            p.level().playSound(null, npc.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1f, 0.8f);
            p.serverLevel().sendParticles(ParticleTypes.ENCHANT, npc.getX(), npc.getY() + 1.6, npc.getZ(), 60, 0.6, 0.8, 0.6, 0.8);
            p.serverLevel().sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1.2, p.getZ(), 12, 0.4, 0.5, 0.4, 0.05);
            msg = "✦ " + nome + " foi escrito no livro. Está na sua mochila.";
            ok = true;
            FrxWorld.LOG.info("Feiticeiro: {} comprou {} {} por {} e {} níveis ({} de {} hoje).", p.getGameProfile().getName(),
                    ForgeRegistries.ENCHANTMENTS.getKey(e), nivel, c.moedas(), c.xp(), compradosHoje(p), limiteDiario());
        }
        if (!ok) p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1f);
        enviar(p, npc, msg, ok, ok ? i : -1);
    }

    /** Para testes e para o painel: o id do encantamento. */
    static ResourceLocation id(Enchantment e) { return ForgeRegistries.ENCHANTMENTS.getKey(e); }
}
