package br.com.frxcode.frxworld.eventos;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.acesso.PainelApi;
import br.com.frxcode.frxworld.moedas.Moedas;
import br.com.frxcode.frxworld.progressao.Progressao;
import br.com.frxcode.frxworld.progressao.Sistema;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Volta de quem sumiu. Quem fica pelo menos 7 dias sem entrar (painel: Volta e eventos) ganha, ao entrar,
 * um presente que cresce por semana fora (até 4): XP (parte de um nível), moedas e comida, e a Bênção do Retorno
 * (XP a mais por um tempo). Todo jogador cuja última versão vista é mais velha recebe as novidades do site desde então.
 * Estado em <mundo>/frx_volta.json: última saída, última versão vista e fim da bênção, por conta.
 */
public class Volta {
    private static final long DIA = 24 * 3600_000L;
    private static final String SITE = "https://craft.frgomes.com.br/novidades";

    private record Registro(long saida, String versao, long bencaoAte) { }
    private record Pendente(int tick, long diasFora, String versaoVista) { }

    private static final Map<UUID, Registro> REG = new HashMap<>();
    private static final Map<UUID, Pendente> FILA = new HashMap<>();
    private static boolean carregado;
    private static int ticks;

    // ------------------------------------------------------------------ arquivo

    private static Path arquivo(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("frx_volta.json"); }

    private static void carregar(MinecraftServer s) {
        if (carregado) return;
        carregado = true;
        try {
            Path a = arquivo(s);
            if (!Files.exists(a)) return;
            JsonObject o = JsonParser.parseString(Files.readString(a, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("jogadores").entrySet()) {
                JsonObject j = e.getValue().getAsJsonObject();
                REG.put(UUID.fromString(e.getKey()), new Registro(j.get("saida").getAsLong(), j.has("versao") ? j.get("versao").getAsString() : "",
                        j.has("bencaoAte") ? j.get("bencaoAte").getAsLong() : 0));
            }
        } catch (Exception e) { FrxWorld.LOG.warn("Volta: não li frx_volta.json: {}", e.toString()); }
    }

    private static void salvar(MinecraftServer s) {
        try {
            JsonObject o = new JsonObject(), js = new JsonObject();
            for (Map.Entry<UUID, Registro> e : REG.entrySet()) {
                JsonObject j = new JsonObject();
                j.addProperty("saida", e.getValue().saida());
                j.addProperty("versao", e.getValue().versao());
                j.addProperty("bencaoAte", e.getValue().bencaoAte());
                js.add(e.getKey().toString(), j);
            }
            o.add("jogadores", js);
            Files.writeString(arquivo(s), o.toString(), StandardCharsets.UTF_8);
        } catch (Exception e) { FrxWorld.LOG.warn("Volta: não gravei frx_volta.json: {}", e.toString()); }
    }

    private static String versaoAtual() {
        return ModList.get().getModContainerById(FrxWorld.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("");
    }

    // ------------------------------------------------------------------ bênção

    /** Multiplicador de XP da Bênção do Retorno (1 sem ela). */
    public static double multXp(ServerPlayer p) {
        Registro r = REG.get(p.getUUID());
        if (r == null || System.currentTimeMillis() >= r.bencaoAte()) return 1.0;
        return 1 + Engajamento.num("voltaBencaoPct", 50, 0, 300) / 100.0;
    }

    public static long bencaoRestaMin(ServerPlayer p) {
        Registro r = REG.get(p.getUUID());
        return r == null ? 0 : Math.max(0, (r.bencaoAte() - System.currentTimeMillis() + 59_999) / 60_000);
    }

    // ------------------------------------------------------------------ entrada e saída

    @SubscribeEvent
    public void aoEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        carregar(p.server);
        Registro r = REG.get(p.getUUID());
        long saida = r != null ? r.saida() : 0;
        if (saida == 0) {
            // ainda sem registro: a última gravação do arquivo do jogador é a última saída
            try {
                Path dat = p.server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(p.getUUID() + ".dat");
                if (Files.exists(dat)) saida = Files.getLastModifiedTime(dat).toMillis();
            } catch (Exception ignorado) { }
        }
        long dias = saida > 0 ? (System.currentTimeMillis() - saida) / DIA : 0;
        FILA.put(p.getUUID(), new Pendente(ticks + 80, dias, r != null ? r.versao() : ""));
    }

    @SubscribeEvent
    public void aoSair(PlayerEvent.PlayerLoggedOutEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        carregar(p.server);
        Registro r = REG.get(p.getUUID());
        REG.put(p.getUUID(), new Registro(System.currentTimeMillis(), r != null ? r.versao() : versaoAtual(), r != null ? r.bencaoAte() : 0));
        FILA.remove(p.getUUID());
        salvar(p.server);
    }

    @SubscribeEvent
    public void aCadaTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ticks++;
        if (FILA.isEmpty() || ticks % 10 != 0) return;
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        if (s == null) return;
        for (Map.Entry<UUID, Pendente> f : new ArrayList<>(FILA.entrySet())) {
            if (ticks < f.getValue().tick()) continue;
            FILA.remove(f.getKey());
            ServerPlayer p = s.getPlayerList().getPlayer(f.getKey());
            if (p == null || !Progressao.temDados(p)) continue;
            try { receber(s, p, f.getValue()); } catch (Exception ex) { FrxWorld.LOG.warn("Volta: falhou para {}: {}", p.getGameProfile().getName(), ex.toString()); }
        }
    }

    private static void receber(MinecraftServer s, ServerPlayer p, Pendente pend) {
        Registro r = REG.get(p.getUUID());
        long bencaoAte = r != null ? r.bencaoAte() : 0;
        String atual = versaoAtual();
        int minDias = (int) Engajamento.num("voltaDias", 7, 2, 90);
        if (Engajamento.sim("voltaAtivo", true) && pend.diasFora() >= minDias) {
            int semanas = (int) Math.max(1, Math.min(4, pend.diasFora() / 7));
            int nivel = Progressao.dados(p).nivel();
            long xp = Math.round(Progressao.xpParaProximo(nivel) * Engajamento.num("voltaXpPct", 50, 0, 500) / 100.0 * semanas);
            long moedas = Math.round(Engajamento.num("voltaMoedasNivel", 30, 0, 10_000) * Math.max(1, nivel) * semanas);
            long bencaoMin = (long) Engajamento.num("voltaBencaoMin", 60, 0, 600);
            if (xp > 0) Progressao.ganharXp(p, xp);
            if (moedas > 0) Moedas.dar(p, moedas);
            for (ItemStack it : new ItemStack[]{new ItemStack(Items.COOKED_BEEF, 16 * semanas), new ItemStack(Items.GOLDEN_APPLE, 2 * semanas)})
                if (!p.getInventory().add(it)) p.drop(it, false);
            if (bencaoMin > 0) bencaoAte = System.currentTimeMillis() + bencaoMin * 60_000L;
            String bencao = bencaoMin > 0 ? " e a Bênção do Retorno: +" + (int) Engajamento.num("voltaBencaoPct", 50, 0, 300) + "% de XP por " + bencaoMin + " min" : "";
            Sistema.avisar(p, "Bem-vindo de volta!", pend.diasFora() + " dias fora. Presente: " + xp + " XP, " + Moedas.texto(moedas) + ", comida" + bencao + ".", Sistema.OURO);
            p.sendSystemMessage(Component.literal("🎁 Bem-vindo de volta, " + p.getGameProfile().getName() + "! Você ficou " + pend.diasFora() + " dias fora.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            p.sendSystemMessage(Component.literal("   Presente: " + xp + " XP, " + Moedas.texto(moedas) + ", " + (16 * semanas) + " bifes e " + (2 * semanas) + " maçãs douradas" + bencao + ".").withStyle(ChatFormatting.YELLOW));
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1f);
            s.getPlayerList().broadcastSystemMessage(Component.literal("🎁 " + p.getGameProfile().getName() + " voltou depois de " + pend.diasFora() + " dias!").withStyle(ChatFormatting.GOLD), false);
            FrxWorld.LOG.info("Volta: {} voltou depois de {} dias ({} XP, {} cobre)", p.getGameProfile().getName(), pend.diasFora(), xp, moedas);
        }
        REG.put(p.getUUID(), new Registro(r != null ? r.saida() : System.currentTimeMillis(), atual, bencaoAte));
        salvar(s);
        if (!pend.versaoVista().isEmpty() && !pend.versaoVista().equals(atual)) novidades(s, p.getUUID(), pend.versaoVista(), pend.diasFora() >= minDias);
        else if (pend.versaoVista().isEmpty() && pend.diasFora() >= minDias) linkSite(p);
    }

    // ------------------------------------------------------------------ novidades

    private static void linkSite(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("   ").append(Component.literal("[Ver todas as novidades no site]").withStyle(st -> st.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, SITE))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(SITE))))));
    }

    /** Busca no painel as notas desde a versão vista e mostra as que importam para quem joga (sem as de sistemas ainda em testes fechados). */
    private static void novidades(MinecraftServer s, UUID u, String desde, boolean sempreLink) {
        PainelApi.lerNotas(desde).whenComplete((json, erro) -> s.execute(() -> {
            ServerPlayer p = s.getPlayerList().getPlayer(u);
            if (p == null) return;
            List<String> itens = new ArrayList<>();
            String de = desde;
            if (erro == null && json != null && json.has("notas")) {
                for (JsonElement e : json.getAsJsonArray("notas")) {
                    JsonObject n = e.getAsJsonObject();
                    for (JsonElement i : n.getAsJsonArray("itens")) {
                        String t = i.getAsString();
                        if (t.contains("testes fechados") || t.startsWith("Melhorias num sistema")) continue;
                        itens.add(t);
                    }
                }
            }
            if (itens.isEmpty()) { if (sempreLink) linkSite(p); return; }
            p.sendSystemMessage(Component.literal("📰 Novidades desde a sua última visita (versão " + de + "):").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            int max = 6;
            for (int i = 0; i < Math.min(max, itens.size()); i++) {
                String t = itens.get(i);
                if (t.length() > 180) t = t.substring(0, 177) + "...";
                p.sendSystemMessage(Component.literal("   • " + t).withStyle(ChatFormatting.WHITE));
            }
            if (itens.size() > max) p.sendSystemMessage(Component.literal("   ... e mais " + (itens.size() - max) + ".").withStyle(ChatFormatting.GRAY));
            linkSite(p);
        }));
    }

    /** Linha de status para o /evento. */
    public static Component linha(ServerPlayer p) {
        long m = bencaoRestaMin(p);
        return m > 0 ? Component.literal("🎁 Bênção do Retorno: +" + (int) Engajamento.num("voltaBencaoPct", 50, 0, 300) + "% de XP por mais " + m + " min.").withStyle(ChatFormatting.GOLD) : null;
    }
}
