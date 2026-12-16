package br.com.frxcode.frxworld.eventos;

import br.com.frxcode.frxworld.progressao.Sistema;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.commands.Commands;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Evento da semana: em horário fixo (painel: Volta e eventos; padrão sábado 20:00, por 2 horas) o servidor inteiro ganha um bônus.
 * O tema gira a cada semana, na ordem do painel: "xp" (XP em dobro), "saque" (itens dos monstros em dobro) e
 * "portais" (portais de rank abrindo três vezes mais e sempre que tentam). Aviso 1 hora e 10 minutos antes, no começo e no fim.
 */
public class EventoSemanal {
    private static final String[] DIAS = {"SEG", "TER", "QUA", "QUI", "SEX", "SAB", "DOM"};
    private static final String[] DIAS_NOME = {"segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo"};

    public record Sessao(LocalDateTime inicio, LocalDateTime fim, String tema) { }

    private static volatile String temaAtivo = "";
    private static final Set<String> avisados = new HashSet<>();
    private static int ticks;

    // ------------------------------------------------------------------ config

    private static boolean ligado() { return Engajamento.sim("eventoAtivo", true); }
    private static long duracaoMin() { return (long) Engajamento.num("eventoDuracaoMin", 120, 30, 360); }

    private static List<String> temas() {
        List<String> l = new ArrayList<>();
        for (String t : Engajamento.texto("eventoTemas", "xp,saque,portais").toLowerCase().split("[,;\\s]+"))
            if (t.equals("xp") || t.equals("saque") || t.equals("portais")) l.add(t);
        if (l.isEmpty()) l.add("xp");
        return l;
    }

    /** "SEX 20:00, SAB 15:30" → lista de [dia 0..6, hora, minuto]. */
    private static List<int[]> horarios() {
        List<int[]> l = new ArrayList<>();
        for (String h : Engajamento.texto("eventoHorarios", "SAB 20:00").toUpperCase().split("[,;]")) {
            try {
                String[] p = h.trim().split("\\s+");
                String[] hm = p[1].split(":");
                int dia = -1;
                for (int i = 0; i < DIAS.length; i++) if (DIAS[i].equals(p[0])) dia = i;
                if (dia < 0) continue;
                l.add(new int[]{dia, Integer.parseInt(hm[0]), Integer.parseInt(hm[1])});
            } catch (Exception ignorado) { }
        }
        return l;
    }

    public static String nomeTema(String tema) {
        return switch (tema) {
            case "saque" -> "Saque em dobro";
            case "portais" -> "Noite dos Portais";
            default -> "XP em dobro";
        };
    }

    public static String descricaoTema(String tema) {
        return switch (tema) {
            case "saque" -> "os monstros derrubam o dobro de itens (equipamento não duplica)";
            case "portais" -> "os portais de rank abrem três vezes mais e não falham";
            default -> "toda XP ganha vale o dobro";
        };
    }

    private static String temaDe(LocalDateTime inicio) {
        List<String> t = temas();
        long semana = Math.floorDiv(inicio.toLocalDate().toEpochDay() + 3, 7);   // semanas de segunda a domingo
        return t.get((int) Math.floorMod(semana, t.size()));
    }

    // ------------------------------------------------------------------ agenda

    /** A sessão no ar agora, ou null. */
    public static Sessao atual() {
        if (!ligado()) return null;
        LocalDateTime agora = LocalDateTime.now(Engajamento.FUSO);
        for (int[] h : horarios())
            for (int d = -1; d <= 0; d++) {
                LocalDateTime ini = agora.toLocalDate().plusDays(d).atTime(h[1], h[2]);
                if (ini.getDayOfWeek() != DayOfWeek.of(h[0] + 1)) continue;
                LocalDateTime fim = ini.plusMinutes(duracaoMin());
                if (!agora.isBefore(ini) && agora.isBefore(fim)) return new Sessao(ini, fim, temaDe(ini));
            }
        return null;
    }

    /** A próxima sessão que ainda não começou, ou null. */
    public static Sessao proxima() {
        if (!ligado()) return null;
        LocalDateTime agora = LocalDateTime.now(Engajamento.FUSO), melhor = null;
        for (int[] h : horarios())
            for (int d = 0; d <= 7; d++) {
                LocalDateTime ini = agora.toLocalDate().plusDays(d).atTime(h[1], h[2]);
                if (ini.getDayOfWeek() != DayOfWeek.of(h[0] + 1) || !ini.isAfter(agora)) continue;
                if (melhor == null || ini.isBefore(melhor)) melhor = ini;
                break;
            }
        return melhor == null ? null : new Sessao(melhor, melhor.plusMinutes(duracaoMin()), temaDe(melhor));
    }

    public static String quando(LocalDateTime t) {
        return DIAS_NOME[t.getDayOfWeek().getValue() - 1] + " " + String.format("%02d/%02d às %02d:%02d", t.getDayOfMonth(), t.getMonthValue(), t.getHour(), t.getMinute());
    }

    private static String falta(LocalDateTime t) {
        long min = Math.max(1, Duration.between(LocalDateTime.now(Engajamento.FUSO), t).toMinutes());
        return min >= 120 ? (min / 60) + " h" : min >= 60 ? "1 h " + (min % 60) + " min" : min + " min";
    }

    private static String duracaoTexto() {
        long m = duracaoMin();
        return m % 60 == 0 ? (m / 60) + (m == 60 ? " hora" : " horas") : m + " minutos";
    }

    // ------------------------------------------------------------------ efeitos

    public static boolean tema(String t) { return t.equals(temaAtivo); }

    /** Multiplicador de toda XP ganha (2 no tema "xp"). */
    public static double multXp() { return tema("xp") ? 2.0 : 1.0; }

    @SubscribeEvent
    public void saqueEmDobro(LivingDropsEvent ev) {
        if (!tema("saque") || !(ev.getEntity() instanceof Enemy) || !(ev.getSource().getEntity() instanceof ServerPlayer)) return;
        // a Lua de Sangue já dobra no mundo normal: não empilha
        if (ev.getEntity().level().dimension() == Level.OVERWORLD && br.com.frxcode.frxworld.aventura.Ceu.luaDeSangue()) return;
        List<ItemEntity> copia = new ArrayList<>();
        for (ItemEntity i : ev.getDrops()) {
            if (i.getItem().getMaxStackSize() == 1) continue;   // equipamento não duplica
            copia.add(new ItemEntity(i.level(), i.getX(), i.getY(), i.getZ(), i.getItem().copy()));
        }
        ev.getDrops().addAll(copia);
    }

    // ------------------------------------------------------------------ ciclo

    private static void todos(MinecraftServer s, String titulo, String texto, ChatFormatting cor, boolean som) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Sistema.avisar(p, titulo, texto, Sistema.OURO);
            if (som) p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1f);
        }
        s.getPlayerList().broadcastSystemMessage(Component.literal("🎉 " + titulo + " — " + texto).withStyle(cor), false);
    }

    @SubscribeEvent
    public void aCadaTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ++ticks % 20 != 0) return;
        MinecraftServer s = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (s == null) return;
        Sessao a = atual();
        String antes = temaAtivo;
        temaAtivo = a == null ? "" : a.tema();
        if (a != null && antes.isEmpty() && avisados.add("ini " + a.inicio()))
            todos(s, "Evento da semana: " + nomeTema(a.tema()), "Começou! Até as " + String.format("%02d:%02d", a.fim().getHour(), a.fim().getMinute()) + ", " + descricaoTema(a.tema()) + ".", ChatFormatting.GOLD, true);
        if (a == null && !antes.isEmpty())
            s.getPlayerList().broadcastSystemMessage(Component.literal("🎉 O evento da semana (" + nomeTema(antes) + ") terminou. Até a próxima!").withStyle(ChatFormatting.GRAY), false);
        Sessao p = a == null ? proxima() : null;
        if (p != null) {
            long min = Duration.between(LocalDateTime.now(Engajamento.FUSO), p.inicio()).toMinutes();
            for (long marca : new long[]{60, 10})
                if (min < marca && min >= marca - 2 && avisados.add(marca + " " + p.inicio()))
                    todos(s, "Evento da semana em " + marca + " min", nomeTema(p.tema()) + ": " + descricaoTema(p.tema()) + ", por " + duracaoTexto() + ".", ChatFormatting.YELLOW, false);
        }
    }

    @SubscribeEvent
    public void aoEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        for (Component c : linhas(true)) p.sendSystemMessage(c);
    }

    /** Linhas de status para o /evento e para a entrada (soLogo: só se estiver no ar ou começar em até 24 h). */
    public static List<Component> linhas(boolean soLogo) {
        List<Component> l = new ArrayList<>();
        Sessao a = atual();
        if (a != null) {
            l.add(Component.literal("🎉 Evento da semana no ar: " + nomeTema(a.tema()) + " — " + descricaoTema(a.tema()) + ". Termina em " + falta(a.fim()) + ".").withStyle(ChatFormatting.GOLD));
            return l;
        }
        Sessao p = proxima();
        if (p == null) { if (!soLogo) l.add(Component.literal("🎉 Nenhum evento da semana marcado.").withStyle(ChatFormatting.GRAY)); return l; }
        if (soLogo && Duration.between(LocalDateTime.now(Engajamento.FUSO), p.inicio()).toHours() >= 24) return l;
        l.add(Component.literal("🎉 Próximo evento da semana: " + nomeTema(p.tema()) + ", " + quando(p.inicio()) + " (faltam " + falta(p.inicio()) + ").").withStyle(ChatFormatting.YELLOW));
        return l;
    }

    /** /evento: o evento da semana, a abertura da Guerra dos Reinos, a Bênção do Retorno e os desafios de grupo. */
    @SubscribeEvent
    public void comandos(RegisterCommandsEvent ev) {
        ev.getDispatcher().register(Commands.literal("evento").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Component l : linhas(false)) p.sendSystemMessage(l);
            Component r = br.com.frxcode.frxworld.guerra.AberturaReinos.linha(p.server);
            if (r != null) p.sendSystemMessage(r);
            Component v = Volta.linha(p);
            if (v != null) p.sendSystemMessage(v);
            p.sendSystemMessage(Component.literal("👥 Desafios de grupo do dia: /desafios").withStyle(ChatFormatting.AQUA));
            return 1;
        }));
        ev.getDispatcher().register(Commands.literal("desafios").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Component l : br.com.frxcode.frxworld.missoes.DesafiosGrupo.linhas(p)) p.sendSystemMessage(l);
            return 1;
        }));
    }
}
