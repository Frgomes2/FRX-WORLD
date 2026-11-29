package br.com.frxcode.frxworld.progressao;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.moedas.ItemMoeda;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Registro da economia e da progressão, para equilibrar o jogo com dados (Admin → Equilíbrio no painel).
 * Guarda quem ganhou XP, quem ganhou ou gastou moedas e o que foi comprado ou vendido nas lojas, com a foto do
 * personagem no momento: nível, rank, classe, raça, vida máxima, dano e armadura.
 * Para não gerar uma linha por monstro, soma por (personagem, tipo, origem[, item]) e grava a cada minuto em
 * <mundo>/frx_registro/AAAA-MM-DD.jsonl (uma linha JSON por soma). A foto é a do último evento da soma.
 * A origem é a classe e o método do mod que chamou (ex.: "Missoes.concluir"); o painel traduz para um nome.
 *
 * Para achar onde os jogadores empacam (Admin → Equilíbrio → Onde empacam), também grava:
 * - "tempo": 1 por minuto online, com o lugar onde o jogador está como origem ("Parado" se não se mexeu no minuto);
 * - "morte": cada morte, com o lugar como origem e quem matou como item;
 * - "l" em toda linha: o lugar no momento (Superfície 1–10, Terras Inexploradas, Torre Infinita, Fenda, X1...).
 */
public class Registro {
    private static final Set<String> PULAR = Set.of(Registro.class.getName(), Progressao.class.getName(),
            br.com.frxcode.frxworld.moedas.Moedas.class.getName());
    private static final StackWalker PILHA = StackWalker.getInstance();
    private static final Map<String, JsonObject> SOMAS = new LinkedHashMap<>();
    private static int relogio;
    private static final Map<UUID, double[]> ULTIMA_POSICAO = new HashMap<>();

    /** Onde o jogador está, em poucas categorias (a superfície em faixas de 10 níveis de zona). */
    public static String local(ServerPlayer p) {
        try {
            if (br.com.frxcode.frxworld.aventura.X1.emDuelo(p)) return "X1";
            if (br.com.frxcode.frxworld.aventura.Karin.naArea(p.level(), p.getX(), p.getZ())) return "Templo Karin";
            if (br.com.frxcode.frxworld.aventura.Torre.dentro(p)) return "Torre Infinita";
            if (br.com.frxcode.frxworld.aventura.Fenda.dentro(p)) return "Fenda";
            if (br.com.frxcode.frxworld.dungeon.Dungeons.dentro(p)) return "Dungeon";
            net.minecraft.world.level.Level l = p.level();
            if (br.com.frxcode.frxworld.aventura.Expedicao.naExpedicao(l)) return "Terras Inexploradas";
            if (l.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
                if (AreasNivel.em(p.blockPosition()) > 0) return "Masmorra de mod";
                int f = (Math.max(1, Zonas.nivel(l, p.blockPosition())) - 1) / 10;
                return "Superfície " + (f * 10 + 1) + "–" + (f * 10 + 10);
            }
            return Zonas.nomeDimensao(l);
        } catch (Throwable t) { return "?"; }
    }

    /** Quem chamou: primeira classe fora do registro, da progressão e das moedas. */
    private static String origem() {
        return PILHA.walk(s -> s.filter(f -> !PULAR.contains(f.getClassName()))
                .findFirst()
                .map(f -> { String c = f.getClassName(); return c.substring(c.lastIndexOf('.') + 1) + "." + f.getMethodName(); })
                .orElse("?"));
    }

    private static void foto(JsonObject o, ServerPlayer p) {
        DadosJogador d = Progressao.dados(p);
        o.addProperty("p", br.com.frxcode.frxworld.acesso.Personagens.nome(p));
        o.addProperty("n", d.nivel());
        o.addProperty("r", Guilda.rank(p));
        o.addProperty("c", d.classe() == null ? "" : d.classe());
        o.addProperty("ra", br.com.frxcode.frxworld.racas.RacasJogador.racaVisivel(p));
        o.addProperty("v", Math.round(p.getMaxHealth()));
        o.addProperty("d", Math.round(p.getAttributeValue(Attributes.ATTACK_DAMAGE) * 10) / 10.0);
        o.addProperty("a", p.getArmorValue());
        o.addProperty("l", local(p));
    }

    /** Testes automáticos: o que os bonecos (jogadores falsos) gerariam vai para cá ("tipo|origem|item|qtd"), nunca para o arquivo. */
    public static volatile List<String> TESTE;

    private static synchronized void somar(ServerPlayer p, String tipo, String origem, String item, long qtd) {
        if (qtd <= 0 || p == null) return;
        if (p instanceof net.minecraftforge.common.util.FakePlayer) {
            List<String> t = TESTE;
            if (t != null) t.add(tipo + "|" + origem + "|" + item + "|" + qtd);
            return;
        }
        try {
            String chave = p.getUUID() + "|" + br.com.frxcode.frxworld.acesso.Personagens.nome(p) + "|" + tipo + "|" + origem + "|" + item;
            JsonObject o = SOMAS.get(chave);
            if (o == null) {
                o = new JsonObject();
                o.addProperty("t", System.currentTimeMillis());
                o.addProperty("u", p.getUUID().toString());
                o.addProperty("tipo", tipo);
                o.addProperty("o", origem);
                if (!item.isEmpty()) o.addProperty("i", item);
                o.addProperty("q", 0L);
                o.addProperty("x", 0);
                SOMAS.put(chave, o);
            }
            o.addProperty("q", o.get("q").getAsLong() + qtd);
            o.addProperty("x", o.get("x").getAsInt() + 1);
            foto(o, p);
        } catch (Exception e) { FrxWorld.LOG.warn("Registro: {} falhou: {}", tipo, e.toString()); }
    }

    /** XP final (depois de bônus de raça, única, desejo e Sala do Tempo). */
    public static void xp(ServerPlayer p, long qtd) { somar(p, "xp", origem(), "", qtd); }

    /** Moedas que entraram na bolsa (em cobre). */
    public static void ganho(ServerPlayer p, long cobre) { somar(p, "ganho", origem(), "", cobre); }

    /** Moedas que saíram da bolsa (em cobre). */
    public static void gasto(ServerPlayer p, long cobre) { somar(p, "gasto", origem(), "", cobre); }

    /** Moedas criadas fora da bolsa (rendimento do banco cai direto no cofre). */
    public static void ganho(ServerPlayer p, long cobre, String origem) { somar(p, "ganho", origem, "", cobre); }

    private static long valor(ItemStack s) {
        return !s.isEmpty() && s.getItem() instanceof ItemMoeda m ? (long) m.valor() * s.getCount() : 0;
    }

    /** Troca com NPC de loja (armeiro, comprador, mercador...): compra = moedas por item; venda = item por moedas. */
    @SubscribeEvent
    public void aoTrocar(TradeWithVillagerEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        MerchantOffer of = ev.getMerchantOffer();
        ItemStack a = of.getCostA(), b = of.getCostB(), r = of.getResult();
        long pago = valor(a) + valor(b), recebido = valor(r);
        String npc = ev.getAbstractVillager().getName().getString();
        if (pago > 0 && recebido == 0) {
            somar(p, "compra", "Loja: " + npc, BuiltInRegistries.ITEM.getKey(r.getItem()) + "", pago);   // q = moedas; x = trocas
            somar(p, "gasto", "Loja: " + npc, "", pago);
        } else if (recebido > 0 && pago == 0) {
            ItemStack item = !a.isEmpty() ? a : b;
            somar(p, "venda", "Loja: " + npc, BuiltInRegistries.ITEM.getKey(item.getItem()) + "", recebido);
            somar(p, "ganho", "Loja: " + npc, "", recebido);
        }
        // moeda por moeda (câmbio) não cria nem gasta nada
    }

    /** Morte de verdade (prioridade mínima e sem as canceladas: totem, fim de X1 e parecidos não contam). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void aoMorrer(LivingDeathEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        net.minecraft.world.entity.Entity k = ev.getSource().getEntity();
        String quem = k == null ? ev.getSource().getMsgId()
                : k instanceof net.minecraft.world.entity.player.Player ? "jogador"
                : String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(k.getType()));
        somar(p, "morte", local(p), quem, 1);
    }

    /** Um minuto de jogo para cada jogador online, no lugar onde ele está. */
    private static void contarTempo(MinecraftServer s) {
        Set<UUID> online = new HashSet<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p instanceof net.minecraftforge.common.util.FakePlayer || p.isSpectator() || !Progressao.temDados(p)) continue;
            online.add(p.getUUID());
            double[] b = {p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()};
            double[] a = ULTIMA_POSICAO.put(p.getUUID(), b);
            boolean parado = a != null && Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]) < 1.5
                    && Math.abs(a[3] - b[3]) + Math.abs(a[4] - b[4]) < 1;
            somar(p, "tempo", parado ? "Parado" : local(p), "", 1);
        }
        ULTIMA_POSICAO.keySet().retainAll(online);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || ++relogio % 1200 != 0) return;
        try { contarTempo(ev.getServer()); } catch (Exception e) { FrxWorld.LOG.warn("Registro: tempo falhou: {}", e.toString()); }
        gravar(ev.getServer());
    }

    @SubscribeEvent
    public void aoParar(ServerStoppingEvent ev) { gravar(ev.getServer()); }

    private static void gravar(MinecraftServer s) {
        List<String> linhas = new ArrayList<>();
        synchronized (Registro.class) {
            if (SOMAS.isEmpty()) return;
            for (JsonObject o : SOMAS.values()) linhas.add(o.toString());
            SOMAS.clear();
        }
        try {
            Path pasta = s.getWorldPath(LevelResource.ROOT).resolve("frx_registro");
            Files.createDirectories(pasta);
            Files.write(pasta.resolve(LocalDate.now() + ".jsonl"), linhas, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) { FrxWorld.LOG.warn("Registro: não gravei: {}", e.toString()); }
    }
}
