package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.blocos.MesaTela;
import br.com.frxcode.frxworld.rede.AcaoCraft;
import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import br.com.frxcode.frxworld.blocos.MenuMesa;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.*;

import static br.com.frxcode.frxworld.cliente.ClienteMenus.*;

/**
 * Mesa de Triagem: painel de madeira com cabeçalho, abas com ícone e barra de guardar embaixo. Dois modos:
 *  - Baús: busca, abas de categoria (ícones), a grade com tudo que há nos baús (clique pega uma pilha, Shift+clique pega tudo)
 *    e a barra "Guardar nos baús" (inventário, mochila que está usando, mochila em cima da mesa);
 *  - Craftar: busca nas receitas de mesa de trabalho (do jogo e dos mods), a receita escolhida com o que tem e o que falta
 *    (ingrediente que falta e tem receita: clique para escolher ela), e craftar 1, 8 ou o máximo.
 * Embaixo, o inventário do jogador (menu MenuMesa): arrastar um item para o espaço de entrada (ou Shift+clique nele) guarda no baú certo.
 */
public class TelaMesa extends AbstractContainerScreen<MenuMesa> {
    private static final int LARG = 360, ALT = 306, COLS = 15, CEL = 20;
    /** Dados que chegaram antes de a tela existir (o servidor abre o menu e logo depois manda os dados). */
    public static CompoundTag pendente;
    private static final int MADEIRA = 0xFF6E4C2A, MADEIRA_ESC = 0xFF3E2A16, FUNDO_GRADE = 0xFF2A1D10, CELULA = 0xFF3B2A18, CELULA_EM = 0xFF5A4226;
    private static final int BORDA_CLARA = 0xFF9A7348, CABECALHO = 0xFF4A321B;
    /** Ícone de cada aba (mesma ordem de ABAS). */
    private static final ItemStack[] ICONES = {new ItemStack(Items.CHEST), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_PICKAXE),
            new ItemStack(Items.RAW_GOLD), new ItemStack(Items.BREAD), new ItemStack(Items.POTION), new ItemStack(Items.BRICKS), new ItemStack(Items.BONE)};
    private static final int ABA_L = 22, ABA_A = 20, ABA_Y = 52;
    private ItemStack iconeMesa = ItemStack.EMPTY;
    private static final int VERDE_OK = 0xFF7BD67B, VERMELHO_FALTA = 0xFFFF7A6A;

    /** Abas: rótulo e categorias de Triagem.categoria que entram nela. */
    private static final String[][] ABAS = {
            {"Tudo"}, {"Armas", "espadas", "machados", "arcos", "flechas", "escudos", "lancas", "armas_outras"}, {"Armaduras", "capacetes", "peitorais", "calcas", "botas", "aneis", "acessorios"},
            {"Ferramentas", "picaretas", "pas", "enxadas", "ferramentas"}, {"Minérios", "minerios", "lingotes", "gemas"}, {"Comida", "comida", "plantas"},
            {"Poções e livros", "pocoes", "livros"}, {"Blocos", "blocos", "madeira", "pedras"}, {"Outros", "drops", "montaria", "diversos"}};

    private record Linha(int indice, ItemStack s, long n, String cat, String onde) {}
    private record Rec(String id, ItemStack res) {}

    private CompoundTag d;
    private final List<Linha> todas = new ArrayList<>();
    private List<Linha> vistas = new ArrayList<>();
    private static List<Rec> receitas;   // receitas de mesa de trabalho (o cliente já recebe todas do servidor)
    private List<Rec> recVistas = new ArrayList<>();
    private static String filtro = "", filtroCraft = "";
    private static int aba = 0, quantas = 1;
    private static boolean craftando = false;
    private int rolagem, x0, y0;
    private EditBox busca;

    public TelaMesa(MenuMesa menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        imageWidth = LARG;
        imageHeight = ALT;
        ler(pendente != null ? pendente : new CompoundTag());
        pendente = null;
    }

    private void ler(CompoundTag novo) {
        d = novo;
        todas.clear();
        ListTag l = d.getList("itens", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag t = l.getCompound(i);
            todas.add(new Linha(i, ItemStack.of(t.getCompound("s")), t.getLong("n"), t.getString("c"), t.getString("o")));
        }
    }

    public void atualizar(CompoundTag novo) { ler(novo); rebuildWidgets(); }

    private int linhas() { return craftando ? 3 : 4; }

    private void carregarReceitas() {
        if (receitas != null || minecraft == null || minecraft.level == null) return;
        List<Rec> l = new ArrayList<>();
        for (CraftingRecipe r : minecraft.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (r.isSpecial()) continue;
            ItemStack res;
            try { res = r.getResultItem(minecraft.level.registryAccess()); } catch (Exception e) { continue; }
            if (res == null || res.isEmpty()) continue;
            l.add(new Rec(r.getId().toString(), res.copy()));
        }
        l.sort(Comparator.comparing(x -> x.res.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER));
        receitas = l;
    }

    private void filtrar() {
        if (craftando) {
            carregarReceitas();
            String f = filtroCraft.toLowerCase(Locale.ROOT).trim();
            recVistas = receitas == null ? List.of() : receitas.stream().filter(r -> f.isEmpty() || r.res.getHoverName().getString().toLowerCase(Locale.ROOT).contains(f)).limit(900).toList();
        } else {
            String f = filtro.toLowerCase(Locale.ROOT).trim();
            Set<String> cats = aba == 0 ? null : new HashSet<>(Arrays.asList(ABAS[aba]).subList(1, ABAS[aba].length));
            vistas = todas.stream().filter(x -> (cats == null || cats.contains(x.cat))
                    && (f.isEmpty() || x.s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(f))).toList();
        }
        int total = craftando ? recVistas.size() : vistas.size();
        int maxRol = Math.max(0, (total + COLS - 1) / COLS - linhas());
        rolagem = Math.max(0, Math.min(rolagem, maxRol));
    }

    private void enviar(int acao, long valor) { Rede.CANAL.sendToServer(new AcaoMenu("mesa", 0, acao, valor)); }
    private void ver(String id) { Rede.CANAL.sendToServer(new AcaoCraft(id, AcaoCraft.VER, 1)); }

    private int gx() { return x0 + (LARG - COLS * CEL) / 2 - 4; }
    private int abaX(int i) { return x0 + 12 + i * (ABA_L + 2); }
    private int gy() { return y0 + 78; }
    private CompoundTag receita() { return d.contains("receita") ? d.getCompound("receita") : null; }

    @Override
    protected void containerTick() { if (busca != null) busca.tick(); }

    @Override
    protected void init() {
        super.init();
        x0 = leftPos;
        y0 = topPos;
        addRenderableWidget(Button.builder(Component.literal("x"), b -> onClose()).bounds(x0 + LARG - 20, y0 + 6, 14, 14).build());
        if (iconeMesa.isEmpty()) iconeMesa = new ItemStack(br.com.frxcode.frxworld.blocos.Blocos.MESA_TRIAGEM_ITEM.get());
        int x = x0 + 12, y = y0 + 28;
        // modo
        addRenderableWidget(Button.builder(Component.literal("Baús"), b -> { craftando = false; rolagem = 0; rebuildWidgets(); }).bounds(x, y, 44, 18).build()).active = craftando;
        addRenderableWidget(Button.builder(Component.literal("Craftar"), b -> { craftando = true; rolagem = 0; rebuildWidgets(); }).bounds(x + 46, y, 48, 18).build()).active = !craftando;
        // busca e atualizar
        busca = new EditBox(font, x + 102, y + 1, LARG - 24 - 102 - 22, 16, Component.literal("Buscar"));
        busca.setHint(Component.literal(craftando ? "O que craftar..." : "Buscar item nos baús..."));
        busca.setValue(craftando ? filtroCraft : filtro);
        busca.setResponder(t -> { if (craftando) filtroCraft = t; else filtro = t; rolagem = 0; filtrar(); });
        addRenderableWidget(busca);
        addRenderableWidget(Button.builder(Component.empty(), b -> enviar(MesaTela.ATUALIZAR, 0)).bounds(x0 + LARG - 32, y, 20, 18).build())
                .setTooltip(Tooltip.create(Component.literal("Ler os baús de novo")));
        if (!craftando) {
            // abas com ícone
            for (int i = 0; i < ABAS.length; i++) {
                final int qual = i;
                addRenderableWidget(Button.builder(Component.empty(), z -> { aba = qual; rolagem = 0; rebuildWidgets(); })
                        .bounds(abaX(i), y0 + ABA_Y, ABA_L, ABA_A).build()).setTooltip(Tooltip.create(Component.literal(ABAS[i][0])));
            }
            // barra de guardar
            int gy2 = y0 + 178;
            addRenderableWidget(Button.builder(Component.literal("Inventário"), b -> enviar(MesaTela.GUARDAR, br.com.frxcode.frxworld.blocos.Triagem.INVENTARIO)).bounds(x0 + 112, gy2, 66, 18).build())
                    .setTooltip(Tooltip.create(Component.literal("Guarda o inventário nos baús, cada coisa no baú certo. A barra rápida fica com você.")));
            addRenderableWidget(Button.builder(Component.literal("Mochila"), b -> enviar(MesaTela.GUARDAR, br.com.frxcode.frxworld.blocos.Triagem.MOCHILA)).bounds(x0 + 180, gy2, 60, 18).build())
                    .setTooltip(Tooltip.create(Component.literal("Esvazia nos baús a mochila que você está usando (nas costas ou no peito).")));
            addRenderableWidget(Button.builder(Component.literal("Mochila da mesa"), b -> enviar(MesaTela.GUARDAR, br.com.frxcode.frxworld.blocos.Triagem.MOCHILA_MESA)).bounds(x0 + 242, gy2, 106, 18).build())
                    .setTooltip(Tooltip.create(Component.literal("Esvazia nos baús a mochila (ou baú) que está em cima da mesa. Ela também esvazia sozinha: o que você puser nela vai para os baús.")));
        } else {
            CompoundTag r = receita();
            int by = y0 + 144, max = r == null ? 0 : r.getInt("max");
            int[] opcoes = {1, 8, -1};
            int[] bx = {x0 + 174, x0 + 202, x0 + 230}, bl = {26, 26, 52};
            for (int k = 0; k < 3; k++) {
                final int q = opcoes[k];
                String rot = q == -1 ? "Máx " + max : "x" + q;
                boolean sel = q == quantas;
                addRenderableWidget(Button.builder(Component.literal(rot), z -> { quantas = q; rebuildWidgets(); }).bounds(bx[k], by, bl[k], 18).build()).active = !sel;
            }
            int n = quantas == -1 ? max : quantas;
            Button craftar = addRenderableWidget(Button.builder(Component.literal("Craftar" + (n > 0 ? " " + n : "")),
                    z -> { CompoundTag rr = receita(); if (rr != null) Rede.CANAL.sendToServer(new AcaoCraft(rr.getString("id"), AcaoCraft.CRAFTAR, quantas == -1 ? rr.getInt("max") : quantas)); })
                    .bounds(x0 + 284, by, 64, 18).build());
            craftar.active = r != null && n > 0 && max >= n;
        }
        filtrar();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        rolagem -= (int) Math.signum(delta);
        filtrar();
        return true;
    }

    private int indiceSob(double mx, double my) {
        if (mx < gx() || my < gy() || mx >= gx() + COLS * CEL || my >= gy() + linhas() * CEL) return -1;
        int i = (rolagem + (int) ((my - gy()) / CEL)) * COLS + (int) ((mx - gx()) / CEL);
        return i < (craftando ? recVistas.size() : vistas.size()) ? i : -1;
    }

    /** Ingredientes da receita na tela: posição de cada ícone. */
    private int ingX(int k) { return x0 + 14 + k * 34; }
    private int ingY() { return y0 + 166; }

    /** Receita que faz este item (a primeira), para o ingrediente que falta. */
    private Rec receitaDe(ItemStack s) {
        carregarReceitas();
        if (receitas == null || s.isEmpty()) return null;
        Item it = s.getItem();
        for (Rec r : receitas) if (r.res.getItem() == it) return r;
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int botao) {
        // a grade e os ingredientes vêm antes do clique nos espaços de inventário (que o AbstractContainerScreen trata)
        if (menu.getCarried().isEmpty() && cliqueProprio(mx, my)) return true;
        return super.mouseClicked(mx, my, botao);
    }

    private boolean cliqueProprio(double mx, double my) {
        for (var w : children()) if (w.isMouseOver(mx, my)) return false;   // botões e busca primeiro
        int i = indiceSob(mx, my);
        if (i >= 0) {
            if (craftando) { quantas = 1; ver(recVistas.get(i).id); }
            else enviar(hasShiftDown() ? MesaTela.PEGAR_TUDO : MesaTela.PEGAR, vistas.get(i).indice);
            return true;
        }
        CompoundTag r = craftando ? receita() : null;
        if (r != null) {
            ListTag ings = r.getList("ings", Tag.TAG_COMPOUND);
            int vezes = quantas == -1 ? Math.max(1, r.getInt("max")) : quantas;
            for (int k = 0; k < ings.size(); k++) {
                if (mx < ingX(k) || mx >= ingX(k) + 20 || my < ingY() || my >= ingY() + 20) continue;
                CompoundTag ing = ings.getCompound(k);
                Rec sub = ing.getInt("tem") < ing.getInt("prec") * vezes ? receitaDe(ItemStack.of(ing.getCompound("s"))) : null;
                if (sub != null) { quantas = 1; ver(sub.id); }
                return true;
            }
        }
        return false;
    }

    /** Digitando na busca, nenhuma tecla fecha a tela (a do inventário, "E", fecharia). */
    @Override
    public boolean keyPressed(int tecla, int cod, int mod) {
        if (busca != null && busca.isFocused() && tecla != 256) { busca.keyPressed(tecla, cod, mod); return true; }
        return super.keyPressed(tecla, cod, mod);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) { }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, "Inventário", MenuMesa.INV_X, MenuMesa.INV_Y - 11, PERGAMINHO, true);
    }

    private static void espaco(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF2A1D10);
        g.fill(x, y, x + 16, y + 16, CELULA);
    }

    private List<Component> dicaCap;

    /** Número com ponto de milhar (12.345). */
    private static String qtdLonga(long n) { return String.format(Locale.GERMANY, "%,d", n); }

    private static String qtd(long n) {
        if (n < 1000) return String.valueOf(n);
        if (n < 10000) return String.format(Locale.ROOT, "%.1fk", n / 1000.0).replace(".0k", "k");
        if (n < 1_000_000) return (n / 1000) + "k";
        return (n / 1_000_000) + "M";
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        dicaCap = null;
        // moldura: borda escura, filete claro, tampo de madeira com veios
        g.fill(x0 - 4, y0 - 4, x0 + LARG + 4, y0 + ALT + 4, 0xFF1E140A);
        g.fill(x0 - 3, y0 - 3, x0 + LARG + 3, y0 + ALT + 3, MADEIRA_ESC);
        g.fill(x0 - 1, y0 - 1, x0 + LARG + 1, y0 + ALT + 1, BORDA_CLARA);
        g.fill(x0, y0, x0 + LARG, y0 + ALT, MADEIRA);
        for (int y = y0 + 26; y < y0 + ALT; y += 7) g.fill(x0 + 2, y, x0 + LARG - 2, y + 1, 0x228A6238);   // veios da madeira
        // cabeçalho
        g.fill(x0, y0, x0 + LARG, y0 + 24, CABECALHO);
        g.fill(x0, y0 + 24, x0 + LARG, y0 + 25, BORDA_CLARA);
        if (!iconeMesa.isEmpty()) g.renderItem(iconeMesa, x0 + 6, y0 + 4);
        g.drawString(font, craftando ? "Craftar" : "Mesa de Triagem", x0 + 26, y0 + 8, 0xFFF3D27A, true);
        // capacidade: itens guardados e espaços livres nos baús do alcance, com barra de ocupação
        int esp = d.getInt("espacos"), liv = d.getInt("livres");
        double ocup = esp > 0 ? 1 - (double) liv / esp : 0;
        int corOcup = ocup < 0.7 ? 0xFF6FCF5F : ocup < 0.9 ? 0xFFE8C23A : 0xFFE0523A;
        String info = d.getInt("baus") + " baús · " + qtdLonga(d.getLong("totalItens")) + " itens · " + qtdLonga(liv) + " livres";
        int infoX = x0 + LARG - 26 - font.width(info);
        g.drawString(font, info, infoX, y0 + 5, PERGAMINHO_ESC, false);
        int bx0 = infoX, bx1 = x0 + LARG - 26;
        g.fill(bx0, y0 + 16, bx1, y0 + 19, 0xFF2A1D10);
        g.fill(bx0, y0 + 16, bx0 + (int) Math.round((bx1 - bx0) * ocup), y0 + 19, corOcup);
        if (mx >= bx0 && mx < bx1 && my >= y0 + 3 && my < y0 + 21) dicaCap = List.of(
                Component.literal("Baús ao alcance: " + d.getInt("baus")),
                Component.literal("Itens guardados: " + qtdLonga(d.getLong("totalItens")) + " (" + todas.size() + " tipos)"),
                Component.literal("Espaços livres: " + qtdLonga(liv) + " de " + qtdLonga(esp) + " (" + Math.round((1 - ocup) * 100) + "%)").withStyle(ocup < 0.9 ? ChatFormatting.GREEN : ChatFormatting.RED),
                Component.literal(ocup >= 0.9 ? "Está quase cheio: ponha mais baús." : "Cada espaço é uma casa de baú vazia.").withStyle(ChatFormatting.GRAY));
        if (craftando) g.drawString(font, "Receitas de mesa de trabalho, com o que há nos baús e na mochila:", x0 + 12, y0 + 58, PERGAMINHO_ESC, false);
        else {
            String nomeAba = ABAS[aba][0] + " · " + vistas.size() + (vistas.size() == 1 ? " tipo" : " tipos");
            g.drawString(font, nomeAba, abaX(ABAS.length - 1) + ABA_L + 8, y0 + ABA_Y + 6, 0xFFF3D27A, true);
            // barra de guardar
            int gy2 = y0 + 178;
            g.fill(x0 + 8, gy2 - 4, x0 + LARG - 8, gy2 + 22, 0x44000000);
            g.drawString(font, "Guardar nos baús:", x0 + 14, gy2 + 5, PERGAMINHO, true);
        }

        // grade (itens dos baús ou receitas)
        int gx = gx(), gy = gy(), lin = linhas();
        g.fill(gx - 3, gy - 3, gx + COLS * CEL + 3, gy + lin * CEL + 3, FUNDO_GRADE);
        int sob = indiceSob(mx, my);
        int total = craftando ? recVistas.size() : vistas.size();
        CompoundTag rsel = receita();
        for (int r = 0; r < lin; r++)
            for (int c = 0; c < COLS; c++) {
                int i = (rolagem + r) * COLS + c, x = gx + c * CEL, y = gy + r * CEL;
                boolean escolhida = craftando && rsel != null && i < total && recVistas.get(i).id.equals(rsel.getString("id"));
                g.fill(x + 1, y + 1, x + CEL - 1, y + CEL - 1, escolhida ? OURO : i == sob ? CELULA_EM : CELULA);
                if (i >= total) continue;
                if (craftando) {
                    g.renderItem(recVistas.get(i).res, x + 2, y + 2);
                    g.renderItemDecorations(font, recVistas.get(i).res, x + 2, y + 2);
                } else {
                    Linha l = vistas.get(i);
                    g.renderItem(l.s, x + 2, y + 2);
                    g.renderItemDecorations(font, l.s, x + 2, y + 2, l.n > 1 ? qtd(l.n) : "");
                }
            }
        if (total == 0) g.drawCenteredString(font, craftando ? "Nenhuma receita com esse nome." : todas.isEmpty() ? "Os baús em volta estão vazios." : "Nada encontrado.",
                gx + COLS * CEL / 2, gy + lin * CEL / 2 - 4, PERGAMINHO_ESC);
        int nLin = (total + COLS - 1) / COLS;
        if (nLin > lin) {
            int alt = lin * CEL, barra = Math.max(10, alt * lin / nLin), y = gy + (alt - barra) * rolagem / Math.max(1, nLin - lin);
            g.fill(gx + COLS * CEL + 4, gy, gx + COLS * CEL + 7, gy + alt, MADEIRA_ESC);
            g.fill(gx + COLS * CEL + 4, y, gx + COLS * CEL + 7, y + barra, OURO);
        }

        List<Component> dicaIng = null;
        if (craftando) {
            // a receita escolhida: resultado, ingredientes (verde tem, vermelho falta) e o que falta
            int py = y0 + 144;
            g.fill(x0 + 8, py - 2, x0 + LARG - 8, y0 + 206, 0x44000000);
            if (rsel == null) g.drawCenteredString(font, "Escolha na grade o que quer craftar.", x0 + LARG / 2, py + 30, PERGAMINHO_ESC);
            else {
                ItemStack res = ItemStack.of(rsel.getCompound("res"));
                g.renderItem(res, x0 + 14, py + 2);
                g.renderItemDecorations(font, res, x0 + 14, py + 2);
                String nomeRes = res.getHoverName().getString();
                if (font.width(nomeRes) > 132) nomeRes = font.plainSubstrByWidth(nomeRes, 126) + "…";
                g.drawString(font, nomeRes, x0 + 36, py + 2, PERGAMINHO, true);
                int max = rsel.getInt("max");
                String pode = max > 0 ? "dá para fazer " + max : "faltam ingredientes";
                g.drawString(font, pode, x0 + 36, py + 12, max > 0 ? VERDE_OK : VERMELHO_FALTA, false);
                ListTag ings = rsel.getList("ings", Tag.TAG_COMPOUND);
                int vezes = quantas == -1 ? Math.max(1, max) : quantas;
                List<String> faltas = new ArrayList<>();
                for (int k = 0; k < ings.size(); k++) {
                    CompoundTag ing = ings.getCompound(k);
                    ItemStack s = ItemStack.of(ing.getCompound("s"));
                    int tem = ing.getInt("tem"), prec = ing.getInt("prec") * vezes;
                    boolean ok = tem >= prec;
                    int ix = ingX(k), iy = ingY();
                    g.fill(ix - 1, iy - 1, ix + 21, iy + 21, ok ? 0xFF2E5E2E : 0xFF6E2A24);
                    g.fill(ix, iy, ix + 20, iy + 20, CELULA);
                    g.renderItem(s, ix + 2, iy + 2);
                    String txt = Math.min(tem, 9999) + "/" + prec;
                    g.drawString(font, txt, ix + 10 - font.width(txt) / 2, iy + 22, ok ? VERDE_OK : VERMELHO_FALTA, false);
                    if (!ok) faltas.add((prec - tem) + "× " + s.getHoverName().getString());
                    if (mx >= ix && mx < ix + 20 && my >= iy && my < iy + 20) {
                        dicaIng = new ArrayList<>(getTooltipFromItem(minecraft, s));
                        if (ing.getInt("alt") > 1) dicaIng.add(Component.literal("Serve qualquer uma das " + ing.getInt("alt") + " opções; usa a que você tem mais.").withStyle(ChatFormatting.GRAY));
                        dicaIng.add(Component.literal("Nos baús e na mochila: " + tem + " · precisa: " + prec).withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED));
                        if (!ok && receitaDe(s) != null) dicaIng.add(Component.literal("Clique para craftar este primeiro.").withStyle(ChatFormatting.GOLD));
                    }
                }
                if (!faltas.isEmpty()) {
                    String f = "Falta: " + String.join(", ", faltas);
                    if (font.width(f) > 200) f = font.plainSubstrByWidth(f, 194) + "…";
                    g.drawString(font, f, x0 + 14, y0 + 196, VERMELHO_FALTA, false);
                }
            }
        } else {
            String dica = "Clique: 1 pilha · Shift+clique: tudo";
            g.drawString(font, dica, gx() + COLS * CEL - font.width(dica), gy() + linhas() * CEL + 5, 0xFFBFA982, false);
        }
        // inventário (espaços) e a entrada "arraste para cá"
        for (int l = 0; l < 3; l++) for (int c = 0; c < 9; c++) espaco(g, x0 + MenuMesa.INV_X + c * 18, y0 + MenuMesa.INV_Y + l * 18);
        for (int c = 0; c < 9; c++) espaco(g, x0 + MenuMesa.INV_X + c * 18, y0 + MenuMesa.BARRA_Y);
        int ex = x0 + MenuMesa.ENTRADA_X, ey = y0 + MenuMesa.ENTRADA_Y;
        g.fill(x0 + 184, y0 + 212, x0 + LARG - 8, y0 + ALT - 8, 0x44000000);
        g.drawCenteredString(font, "Arraste para cá", ex + 8, ey - 26, 0xFFF3D27A);
        g.drawCenteredString(font, "▼", ex + 8, ey - 14, 0xFFF3D27A);
        g.fill(ex - 5, ey - 5, ex + 21, ey + 21, OURO);
        g.fill(ex - 4, ey - 4, ex + 20, ey + 20, 0xFF2A1D10);
        g.fill(ex - 1, ey - 1, ex + 17, ey + 17, CELULA_EM);
        g.drawCenteredString(font, "vai para o baú certo", ex + 8, ey + 26, 0xFFBFA982);
        g.drawCenteredString(font, "(ou Shift+clique no item)", ex + 8, ey + 37, 0xFF9C8763);
        String msg = d.getString("msg");
        if (!msg.isEmpty()) {
            if (font.width(msg) > LARG - 120) msg = font.plainSubstrByWidth(msg, LARG - 126) + "…";
            g.drawString(font, msg, x0 + LARG - 12 - font.width(msg), y0 + 203, 0xFFF0D890, false);
        }

        super.render(g, mx, my, pt);

        // ícones por cima dos botões: abas (a escolhida com moldura dourada) e o de atualizar
        if (!craftando) for (int i = 0; i < ABAS.length; i++) {
            int ax = abaX(i), ay = y0 + ABA_Y;
            if (i == aba) {
                g.fill(ax - 1, ay - 1, ax + ABA_L + 1, ay, OURO); g.fill(ax - 1, ay + ABA_A, ax + ABA_L + 1, ay + ABA_A + 1, OURO);
                g.fill(ax - 1, ay, ax, ay + ABA_A, OURO); g.fill(ax + ABA_L, ay, ax + ABA_L + 1, ay + ABA_A, OURO);
            }
            g.renderItem(ICONES[i], ax + 3, ay + 2);
        }
        g.renderItem(new ItemStack(Items.CLOCK), x0 + LARG - 30, y0 + 29);

        if (sob >= 0) {
            List<Component> dica;
            if (craftando) {
                Rec r = recVistas.get(sob);
                dica = new ArrayList<>(getTooltipFromItem(minecraft, r.res));
                dica.add(Component.literal("Clique para ver o que precisa.").withStyle(ChatFormatting.GOLD));
            } else {
                Linha l = vistas.get(sob);
                dica = new ArrayList<>(getTooltipFromItem(minecraft, l.s));
                dica.add(Component.literal("Nos baús: " + l.n).withStyle(ChatFormatting.GOLD));
                for (String o : l.onde.split("\n")) if (!o.isBlank()) dica.add(Component.literal("• " + o).withStyle(ChatFormatting.GRAY));
            }
            g.renderComponentTooltip(font, dica, mx, my);
        } else if (dicaIng != null) g.renderComponentTooltip(font, dicaIng, mx, my);
        else if (dicaCap != null) g.renderComponentTooltip(font, dicaCap, mx, my);
        else renderTooltip(g, mx, my);   // item do inventário
    }

    @Override
    public void removed() { Rede.CANAL.sendToServer(new AcaoMenu("mesa", 0, MesaTela.FECHOU, 0)); super.removed(); }


}
