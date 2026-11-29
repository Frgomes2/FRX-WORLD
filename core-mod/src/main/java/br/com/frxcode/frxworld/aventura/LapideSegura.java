package br.com.frxcode.frxworld.aventura;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Lápide em lugar seguro nas arenas dos chefes fortes: quem cai lá é levado, um instante antes de morrer, para um ponto
 * logo antes da arena, e a lápide (com os itens) fica ali, onde dá para pegar de volta sem enfrentar o chefe de novo.
 *  - Topo do Templo Karin (arena do Príncipe Vegeta): a lápide fica na entrada sul do santuário, ao lado da waystone.
 * Fenda e Torre já tratam as mortes delas (lápide junto ao portal ou à entrada).
 */
public class LapideSegura {
    /** Ponto seguro da lápide para quem morreu aqui, ou null. */
    private static Vec3 pontoSeguro(ServerPlayer p) {
        if (Karin.naArea(p.level(), p.getX(), p.getZ()) && p.getY() >= Karin.TOPO - 20)
            return new Vec3(Karin.CX + 2.5, Karin.TOPO + 1, Karin.CZ + 23.5);
        return null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void aoMorrer(LivingDeathEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || ev.isCanceled()) return;
        Vec3 seguro = pontoSeguro(p);
        if (seguro == null) return;
        p.stopRiding();
        p.teleportTo(p.serverLevel(), seguro.x, seguro.y, seguro.z, p.getYRot(), 0);
        p.fallDistance = 0;
        p.sendSystemMessage(Component.literal("✝ Sua lápide ficou na entrada do santuário, ao lado da waystone do Templo Karin.").withStyle(ChatFormatting.GRAY));
    }
}
