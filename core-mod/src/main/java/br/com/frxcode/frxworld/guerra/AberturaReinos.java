package br.com.frxcode.frxworld.guerra;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.eventos.Engajamento;
import br.com.frxcode.frxworld.eventos.EventoSemanal;
import br.com.frxcode.frxworld.progressao.Sistema;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

/**
 * Abertura marcada da Guerra dos Reinos (painel: Volta e eventos → "Abertura da Guerra dos Reinos", formato AAAA-MM-DD HH:MM).
 * Antes da hora: contagem no chat ao entrar e avisos a 24 h, 6 h, 1 h, 10 min e 1 min. Na hora, se "abrir sozinho" estiver ligado,
 * abre para todos (o mesmo que /frx reinos abrir) com anúncio na tela de todo mundo; desligado, só avisa os admins.
 * Abre uma vez por data marcada (fica anotado em frx_reinos/abertura-feita.txt) e só nas 12 h seguintes à hora marcada.
 */
public class AberturaReinos {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final long[] MARCAS = {1440, 360, 60, 10, 1};
    private static final Set<String> avisados = new HashSet<>();
    private static int ticks;

    /** A data marcada, ou null (vazia ou inválida). */
    public static LocalDateTime marcada() {
        String t = Engajamento.texto("reinosAbertura", "");
        if (t.isEmpty()) return null;
        try { return LocalDateTime.parse(t.replace('T', ' '), FORMATO); } catch (Exception e) { return null; }
    }

    private static String falta(long min) {
        if (min >= 2880) return (min / 1440) + " dias";
        if (min >= 120) return (min / 60) + " horas";
        if (min >= 60) return "1 hora e " + (min % 60) + " min";
        return min + " min";
    }

    private static Path marcador(MinecraftServer s) { return Terra.pasta(s).resolve("abertura-feita.txt"); }

    private static boolean jaFeita(MinecraftServer s, LocalDateTime d) {
        try { Path a = marcador(s); return Files.exists(a) && Files.readString(a, StandardCharsets.UTF_8).trim().equals(d.format(FORMATO)); } catch (Exception e) { return false; }
    }

    @SubscribeEvent
    public void aCadaTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ++ticks % 20 != 0) return;
        LocalDateTime d = marcada();
        if (d == null) return;
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        if (s == null || GuerraReinos.abertaATodos(s)) return;
        LocalDateTime agora = LocalDateTime.now(Engajamento.FUSO);
        long seg = Duration.between(agora, d).getSeconds();
        if (seg > 0) {
            long min = (seg + 59) / 60;
            for (long m : MARCAS)
                if (min <= m && min > m - 3 && avisados.add(d + " " + m))
                    s.getPlayerList().broadcastSystemMessage(Component.literal("⚔ A Guerra dos Reinos abre em " + falta(min) + " (" + EventoSemanal.quando(d) + ").").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            return;
        }
        if (seg < -12 * 3600 || jaFeita(s, d) || !avisados.add(d + " abriu")) return;
        if (!Engajamento.sim("reinosAbrirSozinho", true)) {
            for (ServerPlayer p : s.getPlayerList().getPlayers())
                if (p.hasPermissions(2)) p.sendSystemMessage(Component.literal("⚔ [Admin] Chegou a hora marcada da Guerra dos Reinos. Abra com /frx reinos abrir.").withStyle(ChatFormatting.GOLD));
            return;
        }
        GuerraReinos.abrirParaTodos(s, true);
        try { Files.createDirectories(marcador(s).getParent()); Files.writeString(marcador(s), d.format(FORMATO), StandardCharsets.UTF_8); } catch (Exception ex) { FrxWorld.LOG.warn("Abertura dos reinos: não gravei o marcador: {}", ex.toString()); }
        FrxWorld.LOG.info("Guerra dos Reinos aberta a todos na hora marcada ({})", d.format(FORMATO));
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("⚔ Guerra dos Reinos").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Está aberta! Use /reino ou fale com o Arauto.").withStyle(ChatFormatting.YELLOW)));
            p.level().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 1f, 1f);
            Sistema.avisar(p, "Guerra dos Reinos aberta!", "Cada um agora pode fundar o próprio reino: use /reino ou fale com o Arauto dos Reinos numa capital. O manual está na Biblioteca do site.", Sistema.OURO);
        }
        s.getPlayerList().broadcastSystemMessage(Component.literal("⚔ A GUERRA DOS REINOS ESTÁ ABERTA! Funde o seu reino com /reino ou falando com o Arauto dos Reinos numa capital.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
    }

    @SubscribeEvent
    public void aoEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        Component c = linha(p.server);
        if (c != null) p.sendSystemMessage(c);
    }

    /** Contagem para o /evento e para a entrada, ou null se não há abertura marcada no futuro. */
    public static Component linha(MinecraftServer s) {
        LocalDateTime d = marcada();
        if (d == null || GuerraReinos.abertaATodos(s)) return null;
        long seg = Duration.between(LocalDateTime.now(Engajamento.FUSO), d).getSeconds();
        if (seg <= 0) return null;
        return Component.literal("⚔ A Guerra dos Reinos abre " + EventoSemanal.quando(d) + " (faltam " + falta((seg + 59) / 60) + "). Cada jogador vai ter o próprio reino.").withStyle(ChatFormatting.GOLD);
    }
}
