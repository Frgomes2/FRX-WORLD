package br.com.frxcode.frxworld.cliente;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Botão do menu do reino: madeira com moldura dourada, no lugar do botão cinza do jogo.
 * Pode levar um ícone, ficar "marcado" (a aba aberta) ou em "destaque" (a ação principal do quadro).
 */
public class BotaoReino extends AbstractButton {
    public interface Clique { void aoClicar(BotaoReino b); }

    private final Clique clique;
    private final ItemStack icone;
    private final boolean marcado;
    /** 0 comum, 1 destaque (dourado), 2 verde (ação de começar), 3 vermelho (sair), 4 aba (sem moldura enquanto não é a aberta). */
    private final int estilo;

    private BotaoReino(int x, int y, int w, int h, Component texto, Clique clique, ItemStack icone, boolean marcado, int estilo) {
        super(x, y, w, h, texto);
        this.clique = clique;
        this.icone = icone;
        this.marcado = marcado;
        this.estilo = estilo;
    }

    public static Construtor builder(Component texto, Clique clique) { return new Construtor(texto, clique); }

    public static class Construtor {
        private final Component texto;
        private final Clique clique;
        private int x, y, w = 100, h = 20;
        private ItemStack icone = ItemStack.EMPTY;
        private boolean marcado;
        private int estilo;

        private Construtor(Component texto, Clique clique) { this.texto = texto; this.clique = clique; }
        public Construtor bounds(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; return this; }
        public Construtor icone(ItemStack i) { this.icone = i; return this; }
        public Construtor marcado(boolean m) { this.marcado = m; return this; }
        public Construtor destaque() { this.estilo = 1; return this; }
        public Construtor verde() { this.estilo = 2; return this; }
        public Construtor vermelho() { this.estilo = 3; return this; }
        public Construtor aba() { this.estilo = 4; return this; }
        public BotaoReino build() { return new BotaoReino(x, y, w, h, texto, clique, icone, marcado, estilo); }
    }

    @Override
    public void onPress() { clique.aoClicar(this); }

    @Override
    public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        int x = getX(), y = getY(), w = width, h = height;
        boolean sobre = isHovered && active;
        int cima, baixo, letra;
        boolean moldura = true, sombraLetra = true;
        if (estilo == 4) {   // aba: só a aberta tem corpo; as outras são ícone e nome, com um fundo leve ao passar o mouse
            if (marcado) { cima = 0xFFE9B84A; baixo = 0xFFB07F22; letra = 0xFF2A1A08; sombraLetra = false; }
            else { cima = baixo = sobre ? 0x30FFFFFF : 0x00000000; letra = sobre ? 0xFFFFFFFF : 0xFFB8BCCB; moldura = false; }
        }
        else if (marcado && active) { cima = sobre ? 0xFFF0C25A : 0xFFE9B84A; baixo = 0xFFB07F22; letra = 0xFF1E1508; sombraLetra = false; }   // item escolhido de uma lista
        else if (!active) { cima = 0xFF25262F; baixo = 0xFF1F2028; letra = 0xFF6B6F80; sombraLetra = false; }
        else if (estilo == 1) { cima = sobre ? 0xFFF0B344 : 0xFFD9982E; baixo = sobre ? 0xFFB6741E : 0xFF9A5C16; letra = 0xFFFFFFFF; }
        else if (estilo == 2) { cima = sobre ? 0xFF6FCB52 : 0xFF57B040; baixo = sobre ? 0xFF3C8A2B : 0xFF2F7322; letra = 0xFFFFFFFF; }
        else if (estilo == 3) { cima = sobre ? 0xFFD9584A : 0xFFB8443A; baixo = sobre ? 0xFF8F2E27 : 0xFF75241F; letra = 0xFFFFFFFF; }
        else { cima = sobre ? 0xFF565A72 : 0xFF444759; baixo = sobre ? 0xFF3E4154 : 0xFF303240; letra = 0xFFFFFFFF; }
        if (moldura) {
            g.fill(x, y, x + w, y + h, 0xFF0C0D11);                       // um contorno escuro só
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, cima, baixo);
            g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x38FFFFFF);           // brilho em cima
            g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x40000000);   // sombra embaixo
            if (estilo == 4 && marcado) { int mx0 = x + w / 2; g.fill(mx0 - 3, y + h, mx0 + 3, y + h + 1, 0xFFE9B84A); g.fill(mx0 - 2, y + h + 1, mx0 + 2, y + h + 2, 0xFFE9B84A); g.fill(mx0 - 1, y + h + 2, mx0 + 1, y + h + 3, 0xFFE9B84A); }
        } else if (sobre) g.fill(x, y, x + w, y + h, cima);
        Font f = Minecraft.getInstance().font;
        String t = getMessage().getString();
        boolean comIcone = !icone.isEmpty();
        boolean grande = estilo == 4 || estilo == 1 || estilo == 2;   // abas e ações principais levam o ícone inteiro
        int larguraIcone = comIcone ? (grande ? 19 : 14) : 0;
        if (f.width(t) > w - 6 - larguraIcone) t = f.plainSubstrByWidth(t, Math.max(4, w - 10 - larguraIcone)) + "…";
        int total = larguraIcone + f.width(t), tx = x + (w - total) / 2;
        if (comIcone) {
            g.pose().pushPose();
            g.pose().translate(tx, y + (h - (grande ? 16 : 12)) / 2.0f, 0);
            if (!grande) g.pose().scale(0.75f, 0.75f, 1f);
            g.renderItem(icone, 0, 0);
            g.pose().popPose();
        }
        g.drawString(f, t, tx + larguraIcone, y + (h - 8) / 2, letra, sombraLetra);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput saida) {
        defaultButtonNarrationText(saida);
    }
}
