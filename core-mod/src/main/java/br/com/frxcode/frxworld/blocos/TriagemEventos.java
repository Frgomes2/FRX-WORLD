package br.com.frxcode.frxworld.blocos;

import br.com.frxcode.frxworld.protecao.Terrenos;
import br.com.frxcode.frxworld.rede.AbrirMenu;
import br.com.frxcode.frxworld.rede.Rede;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Botão "Triagem" dentro dos baús e barris: o jogador marca quais baús a Mesa de Triagem pode usar.
 * O servidor guarda qual baú o jogador abriu por último e manda ao cliente se ele está marcado; o botão alterna a marca.
 */
public class TriagemEventos {
    private static final Map<UUID, BlockPos> ABERTO = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void aoAbrir(PlayerInteractEvent.RightClickBlock ev) {
        if (ev.isCanceled() || !(ev.getEntity() instanceof ServerPlayer p) || p.isShiftKeyDown()) return;
        BlockEntity be = p.serverLevel().getBlockEntity(ev.getPos());
        if (be == null || !armazem(be)) { ABERTO.remove(p.getUUID()); return; }
        ABERTO.put(p.getUUID(), ev.getPos().immutable());
        enviar(p, Triagem.marcado(p.serverLevel(), ev.getPos()), false);
    }

    /** Baú de guardar, contando as duas metades do baú duplo (a mesa só usa uma, mas o botão aparece clicando em qualquer uma). */
    private static boolean armazem(BlockEntity be) {
        net.minecraft.world.level.block.state.BlockState st = be.getBlockState();
        if (Triagem.ehArmazem(be, st)) return true;
        return st.getBlock() instanceof net.minecraft.world.level.block.ChestBlock && st.hasProperty(net.minecraft.world.level.block.ChestBlock.TYPE)
                && st.getValue(net.minecraft.world.level.block.ChestBlock.TYPE) == net.minecraft.world.level.block.state.properties.ChestType.RIGHT
                && Triagem.ehArmazem(be, st.setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.SINGLE));
    }

    private static void enviar(ServerPlayer p, boolean marcado, boolean resposta) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("marcado", marcado);
        t.putBoolean("resposta", resposta);
        Rede.CANAL.send(PacketDistributor.PLAYER.with(() -> p), new AbrirMenu("triagem", t));
    }

    @SubscribeEvent
    public void tick(net.minecraftforge.event.TickEvent.ServerTickEvent ev) {
        if (ev.phase == net.minecraftforge.event.TickEvent.Phase.END) MesaTela.tick(ev.getServer());
    }

    /** Clique no botão (cliente → servidor). */
    public static void alternar(ServerPlayer p) {
        BlockPos b = ABERTO.get(p.getUUID());
        if (b == null || !(p.containerMenu instanceof ChestMenu) || p.distanceToSqr(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5) > 64) return;
        if (!Terrenos.podeUsar(p, b)) { p.displayClientMessage(Component.literal("Este baú não é seu.").withStyle(ChatFormatting.RED), true); return; }
        boolean novo = Triagem.alternar(p.serverLevel(), b);
        enviar(p, novo, true);
        p.displayClientMessage(Component.literal(novo ? "▦ Este baú agora entra na Mesa de Triagem." : "Este baú saiu da Mesa de Triagem.").withStyle(novo ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
    }

    /** A mesa só pode ser posta dentro de um terreno (de qualquer pessoa, desde que o jogador possa construir ali). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void aoColocar(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent ev) {
        if (ev.isCanceled() || !ev.getPlacedBlock().is(Blocos.MESA_TRIAGEM.get()) || !(ev.getLevel() instanceof net.minecraft.server.level.ServerLevel nv)) return;
        if (Triagem.noTerreno(nv, ev.getPos())) return;
        ev.setCanceled(true);
        if (ev.getEntity() instanceof ServerPlayer p) {
            p.displayClientMessage(Component.literal("A Mesa de Triagem só pode ser posta dentro de um terreno.").withStyle(ChatFormatting.RED), true);
            p.inventoryMenu.broadcastChanges();
        }
    }

    @SubscribeEvent
    public void aoSair(PlayerEvent.PlayerLoggedOutEvent ev) { ABERTO.remove(ev.getEntity().getUUID()); MesaTela.fechar(ev.getEntity().getUUID()); }
}
