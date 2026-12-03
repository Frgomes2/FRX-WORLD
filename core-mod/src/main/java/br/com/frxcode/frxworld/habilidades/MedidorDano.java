package br.com.frxcode.frxworld.habilidades;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Medidor de dano: soma o dano que cada jogador causa em monstros, separado entre o dele e o das invocações dele
 * (sombras, lobos, golens). Uma luta começa no primeiro golpe e termina depois de 8 segundos sem dano; {@code /dano} mostra
 * a luta em andamento ou a última. Serve para comparar classes com número medido. Só conta o dano que entrou de verdade
 * (depois de armadura e resistências, e nunca mais do que a vida que o alvo tinha).
 */
public class MedidorDano {
    private static final long PAUSA_MS = 8_000L;

    private static final class Luta {
        long inicio, ultimo;
        double proprio, invocacoes, maiorGolpe;
        int golpes;
    }

    private static final Map<UUID, Luta> ATUAL = new HashMap<>(), ANTERIOR = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void aoFerir(LivingDamageEvent ev) {
        LivingEntity vitima = ev.getEntity();
        if (vitima.level().isClientSide() || vitima instanceof Player || ev.getAmount() <= 0) return;
        Entity quem = ev.getSource().getEntity();
        if (quem == null) return;
        UUID dono = null;
        boolean invocacao = false;
        if (quem instanceof ServerPlayer p) dono = p.getUUID();
        else if (quem.getTags().contains(Habilidades.TAG_INVOCADO) && quem.getPersistentData().hasUUID("frx_dono")) { dono = quem.getPersistentData().getUUID("frx_dono"); invocacao = true; }
        if (dono == null || vitima.getTags().contains(Habilidades.TAG_INVOCADO)) return;
        double dano = Math.min(ev.getAmount(), vitima.getHealth());
        long agora = System.currentTimeMillis();
        Luta l = ATUAL.get(dono);
        if (l == null || agora - l.ultimo > PAUSA_MS) {
            if (l != null) ANTERIOR.put(dono, l);
            l = new Luta();
            l.inicio = agora;
            ATUAL.put(dono, l);
        }
        l.ultimo = agora;
        l.golpes++;
        if (invocacao) l.invocacoes += dano; else l.proprio += dano;
        if (dano > l.maiorGolpe) l.maiorGolpe = dano;
    }

    @SubscribeEvent
    public void aoSair(PlayerEvent.PlayerLoggedOutEvent ev) { ATUAL.remove(ev.getEntity().getUUID()); ANTERIOR.remove(ev.getEntity().getUUID()); }

    private static String n(double v) { return String.format(Locale.ROOT, v >= 100 ? "%.0f" : "%.1f", v); }

    private static void mostrar(ServerPlayer p) {
        long agora = System.currentTimeMillis();
        Luta l = ATUAL.get(p.getUUID());
        boolean andando = l != null && agora - l.ultimo <= PAUSA_MS;
        if (l == null || (!andando && l.golpes < 3 && ANTERIOR.containsKey(p.getUUID()))) l = ANTERIOR.getOrDefault(p.getUUID(), l);
        if (l == null) { p.sendSystemMessage(Component.literal("Medidor de dano: bata em algum monstro primeiro. A luta fecha depois de 8 segundos sem dano.").withStyle(ChatFormatting.GRAY)); return; }
        double seg = Math.max(1.0, (l.ultimo - l.inicio) / 1000.0), total = l.proprio + l.invocacoes;
        p.sendSystemMessage(Component.literal("⚔ Medidor de dano — " + (andando ? "luta em andamento" : "última luta") + " (" + n(seg) + " s, " + l.golpes + " golpes)").withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Component.literal("  Total: " + n(total) + " de dano · " + n(total / seg) + " por segundo").withStyle(ChatFormatting.WHITE));
        p.sendSystemMessage(Component.literal("  Você: " + n(l.proprio) + " (" + n(l.proprio / seg) + "/s) · Invocações: " + n(l.invocacoes) + " (" + n(l.invocacoes / seg) + "/s)").withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(Component.literal("  Maior golpe: " + n(l.maiorGolpe) + ". Conta só o dano que entrou no monstro, depois da armadura dele.").withStyle(ChatFormatting.DARK_GRAY));
    }

    @SubscribeEvent
    public void comandos(RegisterCommandsEvent ev) {
        ev.getDispatcher().register(Commands.literal("dano")
                .executes(c -> { mostrar(c.getSource().getPlayerOrException()); return 1; })
                .then(Commands.literal("zerar").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    ATUAL.remove(p.getUUID()); ANTERIOR.remove(p.getUUID());
                    p.sendSystemMessage(Component.literal("Medidor de dano zerado.").withStyle(ChatFormatting.GRAY));
                    return 1;
                })));
    }
}
