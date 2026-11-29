package br.com.frxcode.frxworld.protecao;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lugares onde não se anda montado (Templo Karin, Floresta Sombria): em vez de derrubar o jogador (um dragão ficava
 * parado no ar e ninguém conseguia pegar de volta), a montaria é empurrada de volta para onde estava uns 3 segundos
 * antes, parada, com o jogador ainda em cima, e aparece o aviso. Só derruba se não houver lugar anterior conhecido
 * (entrou montado por teleporte, por exemplo), e aí a montaria desce até o chão junto.
 */
public class BarreiraMontaria {
    /** Últimas posições da montaria de cada jogador (uma a cada 5 ticks, 4 segundos): {x, y, z, tick, dimensão}. */
    private static final Map<UUID, ArrayDeque<double[]>> RASTRO = new HashMap<>();
    private static final Map<UUID, Long> AVISADO = new HashMap<>();

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p.tickCount % 5 != 0) return;
        if (!p.isPassenger()) { RASTRO.remove(p.getUUID()); return; }
        Entity m = p.getRootVehicle();
        ArrayDeque<double[]> r = RASTRO.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        r.addLast(new double[]{m.getX(), m.getY(), m.getZ(), p.server.getTickCount(), p.level().dimension().location().hashCode()});
        while (r.size() > 16) r.removeFirst();
    }

    /** Chame quando o jogador montado está onde montaria não entra. */
    public static void segurar(ServerPlayer p, String aviso) {
        Entity m = p.getRootVehicle();
        if (m == null || m == p) return;
        long agora = p.server.getTickCount();
        int dim = p.level().dimension().location().hashCode();
        double[] volta = null;
        ArrayDeque<double[]> r = RASTRO.get(p.getUUID());
        if (r != null)
            for (double[] q : r) if (q[4] == dim && agora - q[3] >= 50) volta = q;   // o mais recente de pelo menos 2,5 s atrás
        if (volta == null && r != null && !r.isEmpty() && r.peekFirst()[4] == dim) volta = r.peekFirst();
        if (volta != null) {
            m.teleportTo(volta[0], volta[1], volta[2]);
            m.setDeltaMovement(Vec3.ZERO);
            m.hurtMarked = true;
            m.fallDistance = 0;
            p.fallDistance = 0;
            // depois de voltar, o rastro recomeça daqui (não volta de novo para dentro)
            r.clear();
            r.addLast(new double[]{volta[0], volta[1], volta[2], agora - 60, dim});
        } else {
            // sem lugar anterior: desce junto com a montaria, em vez de deixá-la no ar
            p.stopRiding();
            int chao = p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, m.getBlockX(), m.getBlockZ());
            if (m.getY() > chao + 2) m.teleportTo(m.getX(), chao, m.getZ());
        }
        Long ultimo = AVISADO.get(p.getUUID());
        if (ultimo == null || agora - ultimo > 40) {
            AVISADO.put(p.getUUID(), agora);
            p.displayClientMessage(Component.literal(aviso + " Desça da montaria fora daqui e siga a pé.").withStyle(ChatFormatting.RED), true);
        }
    }
}
