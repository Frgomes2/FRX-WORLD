package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.rede.AcaoHabilidade;
import br.com.frxcode.frxworld.rede.Rede;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** Guerra dos Reinos: fundação do reino (nome e cor do estandarte). */
public class TelaFundarReino extends Screen {
    private static final int LARG = 280, ALT = 170;
    static final String[] COR_NOME = {"Branco", "Laranja", "Magenta", "Azul-claro", "Amarelo", "Verde-limão", "Rosa", "Cinza", "Cinza-claro", "Ciano", "Roxo", "Azul", "Marrom", "Verde", "Vermelho", "Preto"};
    static final int[] COR_RGB = {0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F, 0xFFF38BAA, 0xFF474F52, 0xFF9D9D97, 0xFF169C9C, 0xFF8932B8, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF1D1D21};

    private CompoundTag d;
    private EditBox nome;
    private String digitado = "";
    private int cor = 14;
    private int x0, y0;

    public TelaFundarReino(CompoundTag d) { super(Component.literal("Fundar o reino")); this.d = d; }

    public void atualizar(CompoundTag novo) { this.d = novo; rebuildWidgets(); }

    @Override
    protected void init() {
        x0 = (width - LARG) / 2;
        y0 = (height - ALT) / 2;
        nome = new EditBox(font, x0 + 20, y0 + 52, LARG - 40, 16, Component.literal("Nome do reino"));
        nome.setMaxLength(24);
        nome.setHint(Component.literal("Nome do reino"));
        nome.setValue(digitado);
        nome.setResponder(t -> digitado = t);
        addRenderableWidget(nome);
        addRenderableWidget(Button.builder(Component.literal("<"), b -> { cor = (cor + 15) % 16; }).bounds(x0 + 20, y0 + 92, 20, 18).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { cor = (cor + 1) % 16; }).bounds(x0 + LARG - 40, y0 + 92, 20, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Fundar o reino"), b -> Rede.CANAL.sendToServer(new AcaoHabilidade(AcaoHabilidade.FUNDAR_REINO, cor, digitado)))
                .bounds(x0 + 20, y0 + ALT - 30, 150, 20).build()).active = d.getInt("vagas") > 0;
        addRenderableWidget(Button.builder(Component.literal("Agora não"), b -> onClose()).bounds(x0 + 180, y0 + ALT - 30, 80, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(x0 - 3, y0 - 3, x0 + LARG + 3, y0 + ALT + 3, TelaReino.OURO_ESC);
        g.fill(x0 - 1, y0 - 1, x0 + LARG + 1, y0 + ALT + 1, TelaReino.MADEIRA_ESC);
        g.fill(x0, y0, x0 + LARG, y0 + ALT, TelaReino.MADEIRA);
        centro(g, "♛ Fundar o seu reino", x0 + LARG / 2, y0 + 10, TelaReino.OURO);
        centro(g, "Cada jogador tem um reino só. Escolha bem o nome.", x0 + LARG / 2, y0 + 26, TelaReino.CLARO);
        g.drawString(font, "Nome", x0 + 20, y0 + 42, TelaReino.OURO, false);
        g.drawString(font, "Cor do estandarte", x0 + 20, y0 + 80, TelaReino.OURO, false);
        g.fill(x0 + 46, y0 + 92, x0 + LARG - 46, y0 + 110, TelaReino.MADEIRA_ESC);
        g.fill(x0 + 50, y0 + 95, x0 + 62, y0 + 107, COR_RGB[cor]);
        g.drawString(font, COR_NOME[cor], x0 + 68, y0 + 97, TelaReino.CLARO, false);
        String msg = d.getString("msg");
        if (!msg.isEmpty()) centro(g, msg, x0 + LARG / 2, y0 + 120, 0xFFFF7A6B);
        else centro(g, "Lugares livres na Terra dos Reinos: " + d.getInt("vagas"), x0 + LARG / 2, y0 + 120, TelaReino.CINZA);
        super.render(g, mx, my, pt);
    }

    private void centro(GuiGraphics g, String t, int cx, int y, int cor) { g.drawString(font, t, cx - font.width(t) / 2, y, cor, false); }

    @Override
    public boolean isPauseScreen() { return false; }
}
