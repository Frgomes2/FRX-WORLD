package br.com.frxcode.frxworld.missoes;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.eventos.Engajamento;
import br.com.frxcode.frxworld.moedas.Moedas;
import br.com.frxcode.frxworld.progressao.Progressao;
import br.com.frxcode.frxworld.progressao.Sistema;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Desafios de grupo do dia: dois desafios que só andam jogando junto, renovados todo dia à meia-noite (horário de Brasília).
 *  - Caçada em grupo: matar monstros com outro jogador a até 48 blocos (cada um que estiver perto ganha o ponto).
 *  - Portal em grupo: fechar portais de rank com pelo menos 2 pessoas no grupo que venceu o chefão.
 * Cada desafio paga uma vez por dia, a cada jogador: parte de um nível em XP e moedas pelo nível (painel: Volta e eventos).
 * Estado em <mundo>/frx_desafios_grupo.json. Jogador: /desafios.
 */
public class DesafiosGrupo {
    private static final double DISTANCIA = 48;

    private static final class Prog { int caca, portal; boolean cacaOk, portalOk; }

    private static String dia = "";
    private static final Map<UUID, Prog> PROG = new HashMap<>();
    private static boolean carregado;
    private static long ultimoSalvo;

    private static boolean ligado() { return Engajamento.sim("grupoAtivo", true); }
    public static int metaCaca() { return (int) Engajamento.num("grupoMonstros", 150, 10, 5000); }
    public static int metaPortal() { return (int) Engajamento.num("grupoPortais", 1, 1, 20); }

    // ------------------------------------------------------------------ arquivo

    private static Path arquivo(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("frx_desafios_grupo.json"); }

    private static void carregar(MinecraftServer s) {
        if (carregado) return;
        carregado = true;
        try {
            Path a = arquivo(s);
            if (!Files.exists(a)) return;
            JsonObject o = JsonParser.parseString(Files.readString(a, StandardCharsets.UTF_8)).getAsJsonObject();
            dia = o.get("dia").getAsString();
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("jogadores").entrySet()) {
                JsonObject j = e.getValue().getAsJsonObject();
                Prog p = new Prog();
                p.caca = j.get("caca").getAsInt();
                p.portal = j.get("portal").getAsInt();
                p.cacaOk = j.get("cacaOk").getAsBoolean();
                p.portalOk = j.get("portalOk").getAsBoolean();
                PROG.put(UUID.fromString(e.getKey()), p);
            }
        } catch (Exception e) { FrxWorld.LOG.warn("Desafios de grupo: não li o arquivo: {}", e.toString()); }
    }

    private static void salvar(MinecraftServer s, boolean agora) {
        long t = System.currentTimeMillis();
        if (!agora && t - ultimoSalvo < 30_000) return;
        ultimoSalvo = t;
        try {
            JsonObject o = new JsonObject(), js = new JsonObject();
            o.addProperty("dia", dia);
            for (Map.Entry<UUID, Prog> e : PROG.entrySet()) {
                JsonObject j = new JsonObject();
                j.addProperty("caca", e.getValue().caca);
                j.addProperty("portal", e.getValue().portal);
                j.addProperty("cacaOk", e.getValue().cacaOk);
                j.addProperty("portalOk", e.getValue().portalOk);
                js.add(e.getKey().toString(), j);
            }
            o.add("jogadores", js);
            Files.writeString(arquivo(s), o.toString(), StandardCharsets.UTF_8);
        } catch (Exception e) { FrxWorld.LOG.warn("Desafios de grupo: não gravei o arquivo: {}", e.toString()); }
    }

    private static Prog de(MinecraftServer s, UUID u) {
        carregar(s);
        String hoje = LocalDate.now(Engajamento.FUSO).toString();
        if (!hoje.equals(dia)) { dia = hoje; PROG.clear(); }
        return PROG.computeIfAbsent(u, k -> new Prog());
    }

    // ------------------------------------------------------------------ progresso

    /** Outros jogadores vivos, fora do modo espectador, na mesma dimensão e a até 48 blocos. */
    private static List<ServerPlayer> companheiros(ServerPlayer p) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer m : p.serverLevel().players())
            if (m != p && m.isAlive() && !m.isSpectator() && m.distanceTo(p) <= DISTANCIA) l.add(m);
        return l;
    }

    @SubscribeEvent
    public void aoMatar(LivingDeathEvent ev) {
        if (!ligado() || ev.getEntity() instanceof Player || !(ev.getEntity() instanceof Enemy)) return;
        if (!(ev.getSource().getEntity() instanceof ServerPlayer matador)) return;
        List<ServerPlayer> perto = companheiros(matador);
        if (perto.isEmpty()) return;
        perto.add(0, matador);
        int meta = metaCaca();
        for (ServerPlayer p : perto) {
            Prog g = de(p.server, p.getUUID());
            if (g.cacaOk) continue;
            g.caca++;
            if (g.caca >= meta) { g.cacaOk = true; pagar(p, "Caçada em grupo"); }
            else if (g.caca % Math.max(1, meta / 4) == 0)
                p.displayClientMessage(Component.literal("👥 Caçada em grupo: " + g.caca + "/" + meta).withStyle(ChatFormatting.AQUA), true);
        }
        salvar(matador.server, false);
    }

    /** Chamado quando um grupo vence o chefão de um portal de rank. */
    public static void portalVencido(List<ServerPlayer> quem) {
        if (!ligado() || quem.size() < 2) return;
        int meta = metaPortal();
        MinecraftServer s = quem.get(0).server;
        for (ServerPlayer p : quem) {
            Prog g = de(s, p.getUUID());
            if (g.portalOk) continue;
            g.portal++;
            if (g.portal >= meta) { g.portalOk = true; pagar(p, "Portal em grupo"); }
            else p.sendSystemMessage(Component.literal("👥 Portal em grupo: " + g.portal + "/" + meta).withStyle(ChatFormatting.AQUA));
        }
        salvar(s, true);
    }

    private static void pagar(ServerPlayer p, String desafio) {
        int nivel = Progressao.dados(p).nivel();
        long xp = Math.round(Progressao.xpParaProximo(nivel) * Engajamento.num("grupoXpPct", 100, 0, 500) / 100.0);
        long moedas = Math.round(Engajamento.num("grupoMoedasNivel", 40, 0, 10_000) * Math.max(1, nivel));
        if (xp > 0) Progressao.ganharXp(p, xp);
        if (moedas > 0) Moedas.dar(p, moedas);
        Sistema.avisar(p, "Desafio de grupo: " + desafio, "Concluído! " + xp + " XP e " + Moedas.texto(moedas) + ". Amanhã tem outro.", Sistema.VERDE);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
        p.server.getPlayerList().broadcastSystemMessage(Component.literal("👥 " + p.getGameProfile().getName() + " concluiu o desafio do dia \"" + desafio + "\" (+" + xp + " XP, " + Moedas.texto(moedas) + ").").withStyle(ChatFormatting.AQUA), false);
        salvar(p.server, true);
    }

    /** Linhas para o /desafios. */
    public static List<Component> linhas(ServerPlayer p) {
        List<Component> l = new ArrayList<>();
        if (!ligado()) { l.add(Component.literal("👥 Os desafios de grupo estão desligados.").withStyle(ChatFormatting.GRAY)); return l; }
        Prog g = de(p.server, p.getUUID());
        int nivel = Progressao.dados(p).nivel();
        long xp = Math.round(Progressao.xpParaProximo(nivel) * Engajamento.num("grupoXpPct", 100, 0, 500) / 100.0);
        long moedas = Math.round(Engajamento.num("grupoMoedasNivel", 40, 0, 10_000) * Math.max(1, nivel));
        l.add(Component.literal("👥 Desafios de grupo de hoje (cada um paga " + xp + " XP e " + Moedas.texto(moedas) + "):").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        l.add(Component.literal("   " + (g.cacaOk ? "✔" : "•") + " Caçada em grupo: mate " + metaCaca() + " monstros com outro jogador a até 48 blocos — " + Math.min(g.caca, metaCaca()) + "/" + metaCaca())
                .withStyle(g.cacaOk ? ChatFormatting.GREEN : ChatFormatting.WHITE));
        l.add(Component.literal("   " + (g.portalOk ? "✔" : "•") + " Portal em grupo: feche " + metaPortal() + " portal de rank com 2 ou mais pessoas — " + Math.min(g.portal, metaPortal()) + "/" + metaPortal())
                .withStyle(g.portalOk ? ChatFormatting.GREEN : ChatFormatting.WHITE));
        l.add(Component.literal("   Renovam à meia-noite.").withStyle(ChatFormatting.GRAY));
        return l;
    }
}
