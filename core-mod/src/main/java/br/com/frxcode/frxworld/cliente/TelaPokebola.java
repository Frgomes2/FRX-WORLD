package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.criaturas.Pokebola;
import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Balcão do Treinador de Criaturas: quantas pokébolas o jogador já comprou, o preço da próxima, o botão de comprar
 * e a lista das pokébolas dele (o que cada uma guarda) com "Pegar de volta" nas que não estão com ele.
 */
public class TelaPokebola extends Screen {
    private static final int LARG = 340, ALT = 250, LINHA = 18, COL = 164, TOPO_LISTA = 80;
    private static final int FUNDO = 0xF01C2A22, MOLDURA = 0xFF6FBF73, TITULO = 0xFFFFD866, TEXTO = 0xFFEAF3EA, CINZA = 0xFF9FB3A2,
            VERDE = 0xFF7EE07E, VERMELHO = 0xFFFF7A7A, AZUL = 0xFF8FD3FF;

    private CompoundTag d;
    private int x0, y0;

    public TelaPokebola(CompoundTag d) { super(Component.literal("Treinador de Criaturas")); this.d = d; }

    public void atualizar(CompoundTag novo) { this.d = novo; rebuildWidgets(); }

    private ListTag bolas() { return d.getList("bolas", Tag.TAG_COMPOUND); }

    private int xLinha(int i) { return x0 + 6 + (i / 5) * COL; }
    private int yLinha(int i) { return y0 + TOPO_LISTA + (i % 5) * LINHA; }

    @Override
    protected void init() {
        x0 = (width - LARG) / 2;
        y0 = (height - ALT) / 2;
        int n = d.getInt("compradas"), max = d.getInt("maximo");
        long preco = d.getLong("preco");
        ListTag l = bolas();
        for (int i = 0; i < l.size() && i < 10; i++) {
            CompoundTag b = l.getCompound(i);
            if (b.getBoolean("comigo")) continue;
            int num = b.getInt("n");
            Button pegar = Button.builder(Component.literal("Pegar de volta"),
                    bt -> Rede.CANAL.sendToServer(new AcaoMenu("pokebola", d.getInt("npc"), Pokebola.RECUPERAR, num)))
                    .bounds(xLinha(i) + COL - 82, yLinha(i) - 3, 74, 14).build();
            pegar.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                    "Grátis. Você recebe a nº " + num + " de novo, com o que ela guardava, e a antiga se desfaz onde estiver.")));
            addRenderableWidget(pegar);
        }
        Button b = Button.builder(Component.literal(n >= max ? "Limite atingido" : "Comprar a " + (n + 1) + "ª · " + ouro(preco)),
                bt -> Rede.CANAL.sendToServer(new AcaoMenu("pokebola", d.getInt("npc"), Pokebola.COMPRAR, 0))).bounds(x0 + LARG / 2 - 90, y0 + ALT - 52, 180, 20).build();
        b.active = n < max && d.getLong("dinheiro") >= preco;
        addRenderableWidget(b);
        addRenderableWidget(Button.builder(Component.literal("Fechar"), bt -> onClose()).bounds(x0 + LARG / 2 - 40, y0 + ALT - 26, 80, 16).build());
    }

    private static String ouro(long cobre) { return (cobre / 100) + " ouro"; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(x0 - 2, y0 - 2, x0 + LARG + 2, y0 + ALT + 2, MOLDURA);
        g.fill(x0, y0, x0 + LARG, y0 + ALT, FUNDO);
        g.drawCenteredString(font, "Treinador de Criaturas", x0 + LARG / 2, y0 + 8, TITULO);
        g.renderItem(new ItemStack(Pokebola.POKEBOLA.get()), x0 + LARG / 2 - 8, y0 + 20);
        int n = d.getInt("compradas"), max = d.getInt("maximo");
        g.drawCenteredString(font, "Suas pokébolas: " + n + " de " + max + "  ·  Moedas (bolsa + banco): " + ouro(d.getLong("dinheiro")), x0 + LARG / 2, y0 + 42, TEXTO);
        g.drawCenteredString(font, "Perdeu uma? Peça de volta aqui, de graça.", x0 + LARG / 2, y0 + 56, CINZA);
        g.fill(x0 + 6, y0 + TOPO_LISTA - 8, x0 + LARG - 6, y0 + TOPO_LISTA - 7, 0x556FBF73);
        ListTag l = bolas();
        if (l.isEmpty()) g.drawCenteredString(font, "Você ainda não tem pokébolas.", x0 + LARG / 2, y0 + TOPO_LISTA + 30, CINZA);
        for (int i = 0; i < l.size() && i < 10; i++) {
            CompoundTag b = l.getCompound(i);
            String est = b.getString("estado"), nome = b.getString("nome");
            String txt = "Nº" + b.getInt("n") + " · " + switch (est) {
                case "cheia" -> nome;
                case "fora" -> nome + " (solto)";
                case "vazia" -> "vazia";
                default -> "sem registro";
            };
            int cor = switch (est) { case "cheia" -> VERDE; case "fora" -> AZUL; default -> CINZA; };
            boolean comigo = b.getBoolean("comigo");
            int larg = COL - (comigo ? 60 : 90);
            g.drawString(font, font.plainSubstrByWidth(txt, larg), xLinha(i), yLinha(i), cor, false);
            if (comigo) g.drawString(font, "com você", xLinha(i) + COL - 58, yLinha(i), CINZA, false);
        }
        String msg = d.getString("msg");
        if (!msg.isEmpty()) g.drawCenteredString(font, font.plainSubstrByWidth(msg, LARG - 12), x0 + LARG / 2, y0 + ALT - 66, d.getBoolean("ok") ? VERDE : VERMELHO);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
