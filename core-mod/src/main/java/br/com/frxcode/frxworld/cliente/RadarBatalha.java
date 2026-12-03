package br.com.frxcode.frxworld.cliente;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Guerra dos Reinos: radar da batalha, no canto esquerdo da tela. Mostra o reino visto de cima (terreno, muralha, portões e
 * Castelo), você (seta branca), os inimigos (vermelho) e as suas tropas (azul), com as posições que o servidor manda a cada
 * segundo. O JourneyMap só enxerga as criaturas perto de você; o radar mostra todas, o reino inteiro.
 *
 * A tecla "Reino: radar da batalha" (Controles → FRX-WORLD) troca o que aparece: tudo, só inimigos, só tropas, desligado.
 * A escolha fica guardada em config/frxworld-radar.txt.
 */
public class RadarBatalha implements IGuiOverlay {
    public static final String[] MODOS = {"tudo", "só inimigos", "só suas tropas", "desligado"};
    private static CompoundTag d = new CompoundTag();
    private static long recebido, avisoModo;
    private static int modo = -1;

    public static void receber(CompoundTag dados) { d = dados; recebido = System.currentTimeMillis(); }

    private static Path arquivo() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("frxworld-radar.txt"); }

    public static int modo() {
        if (modo < 0) {
            modo = 0;
            try { modo = Math.max(0, Math.min(MODOS.length - 1, Integer.parseInt(Files.readString(arquivo()).trim()))); } catch (Exception ignorado) { }
        }
        return modo;
    }

    /** Próximo modo (tecla). Avisa na tela qual ficou. */
    public static void trocar() {
        modo = (modo() + 1) % MODOS.length;
        try { Files.createDirectories(arquivo().getParent()); Files.writeString(arquivo(), String.valueOf(modo)); } catch (Exception ignorado) { }
        avisoModo = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("Radar da batalha: " + MODOS[modo]), true);
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int largura, int altura) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.level == null || mc.screen != null) return;
        if (!d.getBoolean("ativo") || System.currentTimeMillis() - recebido > 5_000 || modo() == 3) return;
        if (!mc.level.dimension().location().getPath().equals("terra_reinos")) return;
        Font f = mc.font;
        int lado = 112, x0 = 6, y0 = Math.max(52, altura / 2 - lado / 2);
        double meio = d.getInt("lote") / 2.0 + 56, escala = (lado / 2.0 - 3) / meio;
        int cx = x0 + lado / 2, cy = y0 + lado / 2;
        // fundo e moldura
        g.fill(x0 - 2, y0 - 2, x0 + lado + 2, y0 + lado + 12, 0xFF0C0D11);
        g.fill(x0 - 1, y0 - 1, x0 + lado + 1, y0 + lado + 11, 0xFF8A6A22);
        g.fill(x0, y0, x0 + lado, y0 + lado, 0xE016171E);
        // terreno e muralha
        int t = (int) Math.round(d.getInt("lote") / 2.0 * escala), m = (int) Math.round(d.getInt("raio") * escala);
        g.fill(cx - t, cy - t, cx + t, cy + t, 0x40507040);
        if (d.getBoolean("muralha")) {
            int cor = 0xFFB8BCCB;
            g.fill(cx - m, cy - m, cx + m + 1, cy - m + 1, cor); g.fill(cx - m, cy + m, cx + m + 1, cy + m + 1, cor);
            g.fill(cx - m, cy - m, cx - m + 1, cy + m + 1, cor); g.fill(cx + m, cy - m, cx + m + 1, cy + m + 1, cor);
            // portões: sul, norte, leste, oeste; vermelho se caído, dourado se o atacado
            int[][] pos = {{0, m}, {0, -m}, {m, 0}, {-m, 0}};
            int caidos = d.getInt("caidos"), atacado = d.getInt("lado");
            for (int i = 0; i < 4; i++) {
                int px = cx + pos[i][0], py = cy + pos[i][1];
                int c = (caidos & (1 << i)) != 0 ? 0xFFFF4A3A : i == atacado ? 0xFFFFD877 : 0xFF6B6F80;
                g.fill(px - 2, py - 2, px + 3, py + 3, c);
            }
        }
        // Castelo
        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFE9B84A);
        // tropas e inimigos (posições a partir do centro do reino)
        if (modo() != 1) pontos(g, d.getIntArray("tropas"), cx, cy, escala, 0xFF5AA9F0, lado, x0, y0);
        if (modo() != 2) pontos(g, d.getIntArray("inimigos"), cx, cy, escala, 0xFFFF4A3A, lado, x0, y0);
        // você: seta branca que gira com a câmera
        double px = (mc.player.getX() - d.getInt("cx")) * escala, pz = (mc.player.getZ() - d.getInt("cz")) * escala;
        int ux = (int) Math.round(Math.max(-lado / 2.0 + 2, Math.min(lado / 2.0 - 2, px))) + cx, uy = (int) Math.round(Math.max(-lado / 2.0 + 2, Math.min(lado / 2.0 - 2, pz))) + cy;
        double ang = Math.toRadians(mc.player.getYRot());
        for (int k = 0; k <= 4; k++) {   // uma linha curta na direção do olhar, mais a cabeça
            int sx = ux + (int) Math.round(-Math.sin(ang) * k), sy = uy + (int) Math.round(Math.cos(ang) * k);
            g.fill(sx, sy, sx + 1, sy + 1, 0xFFFFFFFF);
        }
        g.fill(ux - 1, uy - 1, ux + 2, uy + 2, 0xFFFFFFFF);
        // legenda
        String leg = "§c● " + d.getIntArray("inimigos").length / 2 + "  §9● " + d.getIntArray("tropas").length / 2 + "  §7" + MODOS[modo()];
        g.drawString(f, leg, x0 + 2, y0 + lado + 2, 0xFFFFFFFF, false);
        g.drawString(f, "N", cx - f.width("N") / 2, y0 + 2, 0xFF9AA0B4, false);
    }

    private static void pontos(GuiGraphics g, int[] xz, int cx, int cy, double escala, int cor, int lado, int x0, int y0) {
        for (int i = 0; i + 1 < xz.length; i += 2) {
            int x = cx + (int) Math.round(xz[i] * escala), y = cy + (int) Math.round(xz[i + 1] * escala);
            x = Math.max(x0 + 1, Math.min(x0 + lado - 3, x));
            y = Math.max(y0 + 1, Math.min(y0 + lado - 3, y));
            g.fill(x, y, x + 2, y + 2, cor);
        }
    }
}
