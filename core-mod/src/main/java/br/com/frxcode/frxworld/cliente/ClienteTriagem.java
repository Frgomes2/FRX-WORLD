package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Botão "Triagem" no alto dos baús e barris: marca se a Mesa de Triagem pode usar este baú. */
@Mod.EventBusSubscriber(modid = FrxWorld.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClienteTriagem {
    private static boolean marcado;
    private static long recebidoEm;
    private static Button botao;

    private ClienteTriagem() {}

    public static void receber(CompoundTag t) {
        marcado = t.getBoolean("marcado");
        recebidoEm = System.currentTimeMillis();
        if (t.getBoolean("resposta") && botao != null) { botao.setMessage(rotulo()); botao.setTooltip(dica()); return; }
        // com o servidor lento, o aviso pode chegar depois de a tela abrir: monta a tela de novo para o botão aparecer
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (!t.getBoolean("resposta") && botao == null && mc.screen instanceof ContainerScreen tela)
            tela.init(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    private static Component rotulo() { return Component.literal(marcado ? "▦ Triagem: sim" : "▦ Triagem: não"); }

    private static Tooltip dica() {
        return Tooltip.create(Component.literal(marcado
                ? "Este baú recebe itens da Mesa de Triagem. Clique para tirar."
                : "Clique para este baú receber itens da Mesa de Triagem. Com pelo menos um baú marcado, a mesa usa só os marcados."));
    }

    @SubscribeEvent
    public static void aoAbrirTela(ScreenEvent.Init.Post ev) {
        botao = null;
        if (!(ev.getScreen() instanceof ContainerScreen tela)) return;
        if (System.currentTimeMillis() - recebidoEm > 5000) return;   // não é um baú ou barril (baú do Ender, carrinho...)
        Button b = Button.builder(rotulo(), x -> Rede.CANAL.sendToServer(new AcaoMenu("triagem", 0, 0, 0)))
                .bounds(tela.getGuiLeft() + tela.getXSize() - 92, tela.getGuiTop() - 15, 92, 14).build();
        b.setTooltip(dica());
        botao = b;
        ev.addListener(b);
    }
}
