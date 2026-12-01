package br.com.frxcode.frxworld.protecao;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/**
 * Túmulo (mod GraveStone): nos primeiros 5 minutos depois da morte só o dono quebra o túmulo dele (e admin).
 * Passado esse tempo, qualquer jogador pode saquear. Regra do Flavio de 30/11/2026, depois que um túmulo junto ao
 * portal da fenda foi quebrado por outro jogador antes de o dono chegar.
 * Se o túmulo não tiver dono ou hora gravados (versão diferente do mod), nada é bloqueado.
 */
public class TumuloDoDono {
    private static final long ESPERA_MS = 5 * 60_000L;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoQuebrar(BlockEvent.BreakEvent ev) {
        if (!(ev.getLevel() instanceof ServerLevel n)) return;
        Player p = ev.getPlayer();
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(ev.getState().getBlock());
        if (p == null || id == null || !id.getNamespace().equals("gravestone") || p.hasPermissions(2)) return;
        BlockEntity be = n.getBlockEntity(ev.getPos());
        if (be == null) return;
        CompoundTag t = be.saveWithoutMetadata();
        CompoundTag morte = t.contains("Death", Tag.TAG_COMPOUND) ? t.getCompound("Death") : t;
        if (!morte.hasUUID("PlayerUuid")) return;
        UUID dono = morte.getUUID("PlayerUuid");
        long quando = morte.getLong("Timestamp");
        if (dono.equals(p.getUUID()) || quando <= 0) return;
        long falta = quando + ESPERA_MS - System.currentTimeMillis();
        if (falta <= 0) return;
        ev.setCanceled(true);
        long seg = (falta + 999) / 1000;
        p.displayClientMessage(Component.literal("✝ Este túmulo é de " + morte.getString("PlayerName") + ". Só o dono mexe nele nos primeiros 5 minutos (faltam "
                + (seg >= 60 ? (seg / 60) + " min " : "") + (seg % 60) + " s).").withStyle(ChatFormatting.RED), true);
    }
}
