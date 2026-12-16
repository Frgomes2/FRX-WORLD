package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import br.com.frxcode.frxworld.reinos.Feiticeiro;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static br.com.frxcode.frxworld.cliente.ClienteMenus.moedas;

/**
 * Feiticeiro: biblioteca arcana. Fundo índigo com estrelas que piscam e um círculo de runas girando atrás do grimório.
 * À esquerda, o índice dos encantamentos por aba (cor pela raridade, ★ nos de tesouro), com rolagem; à direita, a página
 * aberta: nome, raridade, descrição, os níveis em selos (I a V...) e o custo como na mesa de encantamentos
 * (moedas de ouro no lugar do lápis-lazúli, níveis de experiência e um livro comum). Embaixo, quantos livros restam hoje.
 */
public class TelaFeiticeiro extends Screen {
    private static final int LARG = 404, ALT = 246, LISTA_L = 158, LINHA = 14, LINHAS = 12;
    private static final int FUNDO = 0xFF120E26, FUNDO_CLARO = 0xFF1D1838, BORDA = 0xFF4B3C8C, OURO = 0xFFE8C468, CLARO = 0xFFEDE6FF,
            APAGADO = 0xFF8A80B0, PAGINA = 0xFFE9DFC4, PAGINA_ESC = 0xFFC9BC98, TINTA = 0xFF2B2140, RUIM = 0xFFE06A6A, BOM = 0xFF7BC67E;
    private static final int[] COR_RARIDADE = {0xFFE8E8F0, 0xFF7FE0A0, 0xFF6FC8FF, 0xFFD58CFF};
    private static final int[] COR_PAGINA = {0xFF6A5A40, 0xFF2F7A3A, 0xFF2A5E9A, 0xFF7A3AA0};
    private static final String[] NOME_RARIDADE = {"Comum", "Incomum", "Raro", "Muito raro"};
    private static final String[] ROMANOS = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private record Entrada(int indice, CompoundTag dados, Enchantment enc, String nome) {}

    private CompoundTag d;
    private final List<Entrada> todas = new ArrayList<>();
    private List<Entrada> vistas = new ArrayList<>();
    private int x0, y0, aba = -1, rolagem, sel = -1, nivel = 1, tempo, brilho;
    private Button comprar;

    public TelaFeiticeiro(CompoundTag d) {
        super(Component.literal("Feiticeiro"));
        ler(d);
    }

    private void ler(CompoundTag novo) {
        this.d = novo;
        int selAntes = sel;
        todas.clear();
        ListTag l = d.getList("encs", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag o = l.getCompound(i);
            Enchantment e = ForgeRegistries.ENCHANTMENTS.getValue(ResourceLocation.tryParse(o.getString("id")));
            if (e == null) continue;
            todas.add(new Entrada(i, o, e, Component.translatable(e.getDescriptionId()).getString()));
        }
        todas.sort(Comparator.comparing(Entrada::nome, String.CASE_INSENSITIVE_ORDER));
        filtrar();
        sel = selAntes;
        if (d.getInt("comprado") >= 0) brilho = 30;
    }

    public void atualizar(CompoundTag novo) { ler(novo); rebuildWidgets(); }

    private void filtrar() {
        vistas = new ArrayList<>();
        for (Entrada e : todas) if (aba < 0 || e.dados().getInt("aba") == aba) vistas.add(e);
        rolagem = Math.max(0, Math.min(rolagem, Math.max(0, vistas.size() - LINHAS)));
    }

    private Entrada escolhida() {
        for (Entrada e : todas) if (e.indice() == sel) return e;
        return null;
    }

    private long preco(Entrada e, int n) { long[] m = e.dados().getLongArray("moedas"); return n >= 1 && n <= m.length ? m[n - 1] : 0; }
    private int niveisXp(Entrada e, int n) { int[] x = e.dados().getIntArray("niveis"); return n >= 1 && n <= x.length ? x[n - 1] : 0; }
    private boolean temMoedas(long v) { return d.getLong("bolsa") + d.getLong("banco") >= v; }
    private boolean temXp(int n) { return d.getBoolean("criativo") || d.getInt("xp") >= n; }
    private boolean temLivro() { return d.getInt("livros") > 0; }
    private int restantes() { return Math.max(0, d.getInt("limite") - d.getInt("usados")); }
    private boolean dentro(double mx, double my, int x, int y, int l, int a) { return mx >= x && mx < x + l && my >= y && my < y + a; }
    private String corta(String t, int larg) { return font.width(t) <= larg ? t : font.plainSubstrByWidth(t, Math.max(0, larg - 6)) + "…"; }
    private String romano(int n) { return n >= 0 && n < ROMANOS.length ? ROMANOS[n] : String.valueOf(n); }

    // posições
    private int abaX(int i) { return x0 + 10 + i * 56; }
    private int listaX() { return x0 + 10; }
    private int listaY() { return y0 + 52; }
    private int paginaX() { return x0 + LISTA_L + 20; }
    private int paginaY() { return y0 + 52; }
    private int paginaL() { return LARG - LISTA_L - 30; }
    private int seloX(int n, int max) { int l = Math.min(24, (paginaL() - 20) / Math.max(1, max)); return paginaX() + 10 + (n - 1) * (l + 2); }
    private int seloL(int max) { return Math.min(24, (paginaL() - 20) / Math.max(1, max)); }

    @Override
    public void tick() { tempo++; if (brilho > 0) brilho--; }

    @Override
    protected void init() {
        x0 = (width - LARG) / 2;
        y0 = (height - ALT) / 2;
        addRenderableWidget(Button.builder(Component.literal("x"), b -> onClose()).bounds(x0 + LARG - 22, y0 + 4, 16, 16).build());
        Entrada e = escolhida();
        if (e != null) {
            nivel = Math.max(1, Math.min(e.dados().getInt("max"), nivel));
            final int i = e.indice(), n = nivel;
            comprar = addRenderableWidget(Button.builder(Component.literal("✦ Escrever o livro"),
                    b -> Rede.CANAL.sendToServer(new AcaoMenu("feiticeiro", d.getInt("npc"), Feiticeiro.COMPRAR, i * 100L + n)))
                    .bounds(paginaX() + paginaL() - 118, y0 + ALT - 30, 110, 20).build());
            comprar.active = d.getBoolean("ativo") && restantes() > 0 && temLivro() && temXp(niveisXp(e, n)) && temMoedas(preco(e, n));
        } else comprar = null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int botao) {
        if (super.mouseClicked(mx, my, botao)) return true;
        for (int i = -1; i < Feiticeiro.ABAS.length; i++) {
            int x = i < 0 ? x0 + LARG - 70 : abaX(i);
            if (i < 0 ? dentro(mx, my, x, y0 + 34, 60, 14) : dentro(mx, my, x, y0 + 34, 54, 14)) {
                aba = (aba == i) ? -1 : i; rolagem = 0; filtrar(); return true;
            }
        }
        for (int k = 0; k < LINHAS && rolagem + k < vistas.size(); k++) {
            if (dentro(mx, my, listaX(), listaY() + k * LINHA, LISTA_L, LINHA)) {
                Entrada e = vistas.get(rolagem + k);
                if (sel != e.indice()) { sel = e.indice(); nivel = e.dados().getInt("max"); }
                rebuildWidgets();
                return true;
            }
        }
        Entrada e = escolhida();
        if (e != null) {
            int max = e.dados().getInt("max");
            for (int n = 1; n <= max; n++) {
                if (dentro(mx, my, seloX(n, max), paginaY() + 74, seloL(max), 20)) { nivel = n; rebuildWidgets(); return true; }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (dentro(mx, my, listaX(), listaY(), LISTA_L, LINHAS * LINHA)) {
            rolagem = Math.max(0, Math.min(Math.max(0, vistas.size() - LINHAS), rolagem - (int) Math.signum(delta)));
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        float t = tempo + pt;
        g.fill(x0 - 3, y0 - 3, x0 + LARG + 3, y0 + ALT + 3, 0xFF07050F);
        g.fill(x0 - 1, y0 - 1, x0 + LARG + 1, y0 + ALT + 1, BORDA);
        g.fill(x0, y0, x0 + LARG, y0 + ALT, FUNDO);
        // estrelas que piscam (posições fixas)
        java.util.Random r = new java.util.Random(7);
        for (int k = 0; k < 60; k++) {
            int sx = x0 + 4 + r.nextInt(LARG - 8), sy = y0 + 4 + r.nextInt(ALT - 8);
            float f = 0.5f + 0.5f * (float) Math.sin(t / (6 + r.nextInt(10)) + k);
            int a = (int) (40 + 140 * f);
            g.fill(sx, sy, sx + 1, sy + 1, (a << 24) | 0xCFC4FF);
        }
        // círculo de runas girando atrás da página
        int cx = paginaX() + paginaL() / 2, cy = paginaY() + 90;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(t * 0.6f));
        String runas = "ᚠᚢᚦᚨᚱᚲᚷᚹᚺᚾᛁᛃᛇᛈᛉᛊᛏᛒᛖᛗᛚᛜᛞᛟ";
        int brilhoCor = brilho > 0 ? 0xFFE8C468 : 0x664B3C8C;
        for (int k = 0; k < runas.length(); k++) {
            g.pose().pushPose();
            g.pose().mulPose(Axis.ZP.rotationDegrees(360f * k / runas.length()));
            g.drawString(font, String.valueOf(runas.charAt(k)), -3, -86, brilhoCor, false);
            g.pose().popPose();
        }
        g.pose().popPose();

        // cabeçalho
        g.drawString(font, "✦ " + d.getString("nome"), x0 + 10, y0 + 8, OURO, false);
        int hx = x0 + 10;
        g.drawString(font, "Ouro:", hx, y0 + 21, APAGADO, false);
        hx += font.width("Ouro: ");
        hx += moedas(g, font, hx, y0 + 21, d.getLong("bolsa") + d.getLong("banco"), CLARO) + 8;
        String xp = "XP: " + (d.getBoolean("criativo") ? "∞" : d.getInt("xp") + " níveis");
        g.drawString(font, xp, hx, y0 + 21, 0xFF9BE36B, false);
        hx += font.width(xp) + 10;
        g.renderItem(new ItemStack(Items.BOOK), hx, y0 + 17);
        g.drawString(font, "× " + d.getInt("livros"), hx + 18, y0 + 21, temLivro() ? CLARO : RUIM, false);
        String hoje = "Hoje: " + restantes() + " de " + d.getInt("limite");
        g.drawString(font, hoje, x0 + LARG - 30 - font.width(hoje), y0 + 8, restantes() > 0 ? CLARO : RUIM, false);

        // abas
        for (int i = 0; i < Feiticeiro.ABAS.length; i++) {
            int x = abaX(i);
            boolean on = aba == i, em = dentro(mx, my, x, y0 + 34, 54, 14);
            g.fill(x, y0 + 34, x + 54, y0 + 48, on ? BORDA : em ? 0xFF2A2350 : FUNDO_CLARO);
            String n = Feiticeiro.ABAS[i];
            g.drawString(font, n, x + 27 - font.width(n) / 2, y0 + 37, on ? OURO : APAGADO, false);
        }
        int tx = x0 + LARG - 70;
        g.fill(tx, y0 + 34, tx + 60, y0 + 48, aba < 0 ? BORDA : FUNDO_CLARO);
        g.drawString(font, "Todas", tx + 30 - font.width("Todas") / 2, y0 + 37, aba < 0 ? OURO : APAGADO, false);

        // índice
        g.fill(listaX() - 1, listaY() - 1, listaX() + LISTA_L + 1, listaY() + LINHAS * LINHA + 1, BORDA);
        g.fill(listaX(), listaY(), listaX() + LISTA_L, listaY() + LINHAS * LINHA, FUNDO_CLARO);
        for (int k = 0; k < LINHAS && rolagem + k < vistas.size(); k++) {
            Entrada e = vistas.get(rolagem + k);
            int y = listaY() + k * LINHA;
            boolean s = e.indice() == sel, em = dentro(mx, my, listaX(), y, LISTA_L, LINHA);
            if (s || em) g.fill(listaX(), y, listaX() + LISTA_L, y + LINHA, s ? 0xFF3A2F70 : 0xFF28214A);
            int cor = COR_RARIDADE[Math.max(0, Math.min(3, e.dados().getInt("raridade")))];
            String nome = (e.dados().getBoolean("tesouro") ? "★ " : "") + e.nome();
            String mx2 = romano(e.dados().getInt("max"));
            g.drawString(font, corta(nome, LISTA_L - 14 - font.width(mx2)), listaX() + 4, y + 3, cor, false);
            g.drawString(font, mx2, listaX() + LISTA_L - 4 - font.width(mx2), y + 3, APAGADO, false);
        }
        if (vistas.size() > LINHAS) {   // barra de rolagem
            int h = LINHAS * LINHA, bh = Math.max(10, h * LINHAS / vistas.size());
            int by = listaY() + (h - bh) * rolagem / Math.max(1, vistas.size() - LINHAS);
            g.fill(listaX() + LISTA_L - 2, by, listaX() + LISTA_L, by + bh, BORDA);
        }
        g.drawString(font, vistas.size() + " encantamentos", listaX(), listaY() + LINHAS * LINHA + 4, APAGADO, false);

        // página aberta
        int px = paginaX(), py = paginaY(), pl = paginaL(), pa = ALT - 52 - 36;
        g.fill(px - 1, py - 1, px + pl + 1, py + pa + 1, 0xFF5C4A2A);
        g.fill(px, py, px + pl, py + pa, 0xE0E9DFC4);
        Entrada e = escolhida();
        if (e == null) {
            g.drawCenteredString(font, "Escolha um encantamento no índice.", px + pl / 2, py + pa / 2 - 10, TINTA);
            g.drawCenteredString(font, "Cada livro pede ouro, experiência e um livro comum.", px + pl / 2, py + pa / 2 + 4, 0xFF6A5A40);
        } else {
            int max = e.dados().getInt("max"), rar = Math.max(0, Math.min(3, e.dados().getInt("raridade")));
            g.drawString(font, e.enc().getFullname(nivel).getString(), px + 10, py + 8, TINTA, false);
            String tag = NOME_RARIDADE[rar] + (e.dados().getBoolean("tesouro") ? " · Tesouro" : "") + " · máx. " + romano(max);
            g.drawString(font, tag, px + 10, py + 20, COR_PAGINA[rar], false);
            String chave = e.enc().getDescriptionId() + ".desc";
            String desc = I18n.exists(chave) ? I18n.get(chave) : "Um encantamento de " + Feiticeiro.ABAS[e.dados().getInt("aba")].toLowerCase() + ".";
            List<FormattedCharSequence> linhas = font.split(Component.literal(desc), pl - 20);
            for (int k = 0; k < Math.min(3, linhas.size()); k++) g.drawString(font, linhas.get(k), px + 10, py + 34 + k * 10, 0xFF4A3B2A, false);
            // selos de nível
            g.drawString(font, "Nível", px + 10, py + 64, 0xFF6A5A40, false);
            for (int n = 1; n <= max; n++) {
                int sx = seloX(n, max), sl = seloL(max);
                boolean on = n == nivel, em = dentro(mx, my, sx, py + 74, sl, 20);
                g.fill(sx, py + 74, sx + sl, py + 94, on ? 0xFF5A3A8A : em ? 0xFFB9A878 : PAGINA_ESC);
                String rn = romano(n);
                g.drawString(font, rn, sx + sl / 2 - font.width(rn) / 2, py + 80, on ? OURO : TINTA, false);
            }
            // custo, como na mesa de encantamentos
            long preco = preco(e, nivel);
            int xpN = niveisXp(e, nivel);
            int cy2 = py + 104;
            g.drawString(font, "Custo do livro", px + 10, cy2, 0xFF6A5A40, false);
            cy2 += 12;
            int w = moedas(g, font, px + 14, cy2, preco, temMoedas(preco) ? TINTA : 0xFFB0302A);
            g.drawString(font, "·", px + 18 + w, cy2, 0xFF6A5A40, false);
            String xs = xpN + " níveis de XP";
            g.drawString(font, xs, px + 28 + w, cy2, temXp(xpN) ? 0xFF2F7A2A : 0xFFB0302A, false);
            g.drawString(font, "· 1 livro", px + 32 + w + font.width(xs), cy2, temLivro() ? TINTA : 0xFFB0302A, false);
            if (brilho > 0 && d.getInt("comprado") == e.indice()) {
                for (int k = 0; k < 10; k++) {
                    int fx = px + 20 + (k * 37) % (pl - 40), fy = py + pa - 10 - (30 - brilho) * 2 - (k % 3) * 6;
                    g.drawString(font, "✦", fx, fy, ((brilho * 8) << 24) | 0xE8C468, false);
                }
            }
        }

        // mensagem e rodapé
        String msg = d.getString("msg");
        int fy = y0 + ALT - 25;
        if (!msg.isEmpty()) g.drawString(font, corta(msg, LARG - 140), x0 + 10, fy, d.getBoolean("ok") ? BOM : RUIM, false);
        else if (!d.getBoolean("ativo")) g.drawString(font, "O feiticeiro está meditando agora.", x0 + 10, fy, RUIM, false);
        else g.drawString(font, restantes() > 0 ? "As estrelas permitem mais " + restantes() + (restantes() == 1 ? " livro hoje." : " livros hoje.")
                : "Por hoje chega. As estrelas se realinham à meia-noite.", x0 + 10, fy, APAGADO, false);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
