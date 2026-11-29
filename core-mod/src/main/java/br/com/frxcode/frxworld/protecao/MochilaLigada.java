package br.com.frxcode.frxworld.protecao;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Armazenamento ligado pelo Ender Linker (Sophisticated Core): a mochila ligada a um baú abre o baú de qualquer lugar.
 * Nas atividades de desafio (Fenda, Torre, Terras Inexploradas e X1) a tela de uma mochila ou baú ligado fecha na
 * hora, antes de o jogador conseguir mexer, com um aviso. Fora delas funciona normal. Mochila comum abre sempre.
 */
public class MochilaLigada {
    private static String ondeBloqueia(ServerPlayer p) {
        if (br.com.frxcode.frxworld.aventura.Fenda.dentro(p)) return "na Fenda";
        if (br.com.frxcode.frxworld.aventura.Torre.dentro(p)) return "na Torre";
        if (br.com.frxcode.frxworld.aventura.Expedicao.naExpedicao(p.level())) return "nas Terras Inexploradas";
        if (br.com.frxcode.frxworld.aventura.X1.emDuelo(p)) return "no X1";
        return null;
    }

    /** O menu aberto é de um armazenamento ligado? Pergunta ao próprio menu e, se não der, procura mochila ligada com o jogador. */
    private static boolean ligado(ServerPlayer p, AbstractContainerMenu menu) {
        for (Object alvo : new Object[]{menu, chamar(menu, "getStorageWrapper")}) {
            Object r = chamar(alvo, "getLinkedStorageGroupId");
            if (r instanceof Optional<?> o) return o.isPresent();
        }
        if (!menu.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("backpack")) return false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (temLigacao(p.getInventory().getItem(i))) return true;
        return false;
    }

    private static boolean temLigacao(ItemStack st) {
        CompoundTag t = st.isEmpty() ? null : st.getTag();
        return t != null && t.contains("linked_storage") && t.getCompound("linked_storage").contains("endpoint");
    }

    private static Object chamar(Object o, String metodo) {
        if (o == null) return null;
        try {
            Method m = o.getClass().getMethod(metodo);
            return m.invoke(o);
        } catch (Throwable t) { return null; }
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p)) return;
        AbstractContainerMenu menu = p.containerMenu;
        if (menu == null || menu == p.inventoryMenu || !menu.getClass().getName().startsWith("net.p3pp3rf1y.")) return;
        String onde = ondeBloqueia(p);
        if (onde == null || !ligado(p, menu)) return;
        p.closeContainer();
        p.displayClientMessage(Component.literal("A ligação da mochila com o baú não funciona " + onde + ". Use o que trouxe consigo.").withStyle(ChatFormatting.RED), true);
    }
}
