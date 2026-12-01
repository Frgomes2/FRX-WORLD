package br.com.frxcode.frxworld.cliente;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Guerra dos Reinos: faixa no topo da tela, só dentro da Terra dos Reinos, com os recursos do reino do jogador. */
public class HudReino implements IGuiOverlay {
    private static final ItemStack[] ICONE = {new ItemStack(Items.OAK_LOG), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.BREAD), new ItemStack(Items.GOLD_NUGGET)};
    private static CompoundTag d = new CompoundTag();
    private static long recebido;

    /** Chega do servidor a cada 2 segundos enquanto o jogador está no reino. */
    public static void receber(CompoundTag dados) { d = dados; recebido = System.currentTimeMillis(); }

    private static String num(double v) {
        long n = (long) Math.floor(v);
        if (n >= 1_000_000) return String.format(java.util.Locale.ROOT, "%.1fM", n / 1_000_000.0);
        if (n >= 10_000) return String.format(java.util.Locale.ROOT, "%.1fk", n / 1000.0);
        return String.valueOf(n);
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int largura, int altura) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.level == null || mc.screen != null) return;
        if (!d.getBoolean("ativo") || System.currentTimeMillis() - recebido > 15_000) return;
        if (!mc.level.dimension().location().getPath().equals("terra_reinos")) return;
        Font f = mc.font;
        long cap = d.getLong("cap");
        String[] valores = new String[4];
        int total = 0;
        for (int i = 0; i < 4; i++) { valores[i] = num(d.getDouble("rec" + i)) + (i < 3 ? "/" + num(cap) : ""); total += 20 + f.width(valores[i]) + 8; }
        String titulo = "♛ " + d.getString("nome") + " · Castelo " + d.getInt("castelo");
        String gente = "Aldeões " + d.getInt("alocados") + "/" + d.getInt("pop") + "  ·  Construtores livres " + d.getInt("livres") + "/" + d.getInt("construtores")
                + (d.getInt("vagasTropa") > 0 ? "  ·  Tropas " + d.getInt("usadoTropa") + "/" + d.getInt("vagasTropa") : "");
        int larg = Math.max(total, Math.max(f.width(titulo) + 16, f.width(gente))) + 12;
        int x = (largura - larg) / 2, y = 4;
        g.fill(x - 1, y - 1, x + larg + 1, y + 43, 0xFF8A6A22);
        g.fill(x, y, x + larg, y + 42, 0xE624180E);
        g.fill(x + 5, y + 3, x + 11, y + 12, TelaFundarReino.COR_RGB[Math.floorMod(d.getInt("cor"), 16)]);
        g.drawString(f, titulo, x + 15, y + 4, 0xFFE2B04A, false);
        int rx = x + 6;
        for (int i = 0; i < 4; i++) {
            g.renderItem(ICONE[i], rx, y + 13);
            boolean cheio = i < 3 && d.getDouble("rec" + i) >= cap - 0.5;
            g.drawString(f, valores[i], rx + 18, y + 18, cheio ? 0xFFFF7A6B : i == 3 ? 0xFFE2B04A : 0xFFF1E3C0, false);
            rx += 20 + f.width(valores[i]) + 8;
        }
        g.drawString(f, gente, x + 6, y + 31, d.getBoolean("semComida") ? 0xFFFF7A6B : 0xFFB3A27F, false);
    }
}
