package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.guerra.GuerraReinos;
import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Guerra dos Reinos: o menu do reino (madeira escura com dourado).
 * Abas: Reino, Estruturas, Loja, Economia e Decoração. Os números vêm prontos do servidor; a tela pede de novo a cada 10 segundos.
 */
public class TelaReino extends Screen {
    public static final int MADEIRA = 0xFF3B2A1A, MADEIRA_ESC = 0xFF24180E, MADEIRA_CLARA = 0xFF54391F, OURO = 0xFFE2B04A, OURO_ESC = 0xFF8A6A22,
            CLARO = 0xFFE6E8F0, CINZA = 0xFFA4A9BC, VERDE = 0xFF8FD46B, VERMELHO = 0xFFFF7A6B;
    private static final int LARG = 430, ALT = 260, POR_PAGINA = 7, RAIO_HEX = 11;
    private static final String[] ABAS = {"Reino", "Estruturas", "Loja", "Economia", "Decoração", "Mapa", "Exército"};
    private static final String[] RECURSO = {"Madeira", "Pedra", "Comida", "FRX-Coin"};
    private static final String[] MINERIO = {"Carvão", "Ferro", "Ouro", "Diamante"};
    private static final ItemStack[] ICONE = {new ItemStack(Items.OAK_LOG), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.BREAD), new ItemStack(Items.GOLD_NUGGET)};
    private static final ItemStack[] ICONE_ABA = {new ItemStack(Items.GOLDEN_HELMET), new ItemStack(Items.BRICKS), new ItemStack(Items.EMERALD), new ItemStack(Items.GOLD_INGOT),
            ItemStack.EMPTY, new ItemStack(Items.FILLED_MAP), new ItemStack(Items.IRON_SWORD)};
    private static final int[] COR_RECURSO = {0xFFC98A3A, 0xFFA9A9A9, 0xFF8FD46B, 0xFFE2B04A};
    private static final int TOPO = 28;   // a faixa do nome fica acima de y0; o miolo das abas continua nas mesmas contas
    /** Ícone de cada estrutura, na ordem de Balanco.Tipo. */
    private static final ItemStack[] ICONE_ESTRUTURA = {new ItemStack(Items.GOLDEN_HELMET), new ItemStack(Items.CHEST), new ItemStack(Items.RED_BED), new ItemStack(Items.OAK_LOG),
            new ItemStack(Items.COBBLESTONE), new ItemStack(Items.WHEAT), new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.EMERALD), new ItemStack(Items.IRON_AXE),
            new ItemStack(Items.IRON_SWORD), new ItemStack(Items.CAMPFIRE), new ItemStack(Items.BOW), new ItemStack(Items.STONE_BRICKS)};
    private static final String[] TIPO_ESTRUTURA = {"CASTELO", "ARMAZEM", "CASA", "SERRARIA", "PEDREIRA", "FAZENDA", "MINA", "POSTO", "CABANA", "QUARTEL", "ACAMPAMENTO", "TORRE", "MURALHA"};
    /** Ícone de cada tropa, na ordem de Balanco.Tropa. */
    private static final ItemStack[] ICONE_TROPA = {new ItemStack(Items.IRON_SWORD), new ItemStack(Items.BOW), new ItemStack(Items.SADDLE), new ItemStack(Items.OAK_SAPLING),
            new ItemStack(Items.BLAZE_ROD), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.TNT)};
    private static final int[] COR_TROPA = {0xFFB8BCCB, 0xFF57B040, 0xFFE2B04A, 0xFF8FD46B, 0xFF9B6BE0, 0xFF5A5F78, 0xFFD9584A};

    private static ItemStack iconeEstrutura(String tipo) {
        for (int i = 0; i < TIPO_ESTRUTURA.length; i++) if (TIPO_ESTRUTURA[i].equals(tipo)) return ICONE_ESTRUTURA[i];
        return ItemStack.EMPTY;
    }

    private static ItemStack iconeEstrutura(int ordem) { return ordem >= 0 && ordem < ICONE_ESTRUTURA.length ? ICONE_ESTRUTURA[ordem] : ItemStack.EMPTY; }

    private static final ItemStack[] ICONE_MIN = {new ItemStack(Items.COAL), new ItemStack(Items.RAW_IRON), new ItemStack(Items.RAW_GOLD), new ItemStack(Items.DIAMOND)};

    private CompoundTag d;
    private int aba, pagina, paginaLoja, selecionada, lojaSel = -1, mapaSel = -1;
    private String confirmar = "";
    private long recebido;
    private int x0, y0, relogio;

    public TelaReino(CompoundTag d) {
        super(Component.literal("Reino"));
        receber(d);
    }

    private void receber(CompoundTag novo) {
        this.d = novo;
        this.recebido = System.currentTimeMillis();
        this.aba = Math.max(0, Math.min(ABAS.length - 1, novo.getInt("aba")));
        if (novo.getInt("foco") > 0) selecionada = novo.getInt("foco");
    }

    public void atualizar(CompoundTag novo) { receber(novo); rebuildWidgets(); }

    private ListTag lista(String chave) { return d.getList(chave, Tag.TAG_COMPOUND); }

    private void enviar(int acao, int alvo, int arg) {
        Rede.CANAL.sendToServer(new AcaoMenu("reino", alvo, acao, ((long) aba << 32) | (arg & 0xFFFFFFFFL)));
    }

    private CompoundTag estrutura() {
        ListTag l = lista("estruturas");
        for (int i = 0; i < l.size(); i++) if (l.getCompound(i).getInt("id") == selecionada) return l.getCompound(i);
        return l.isEmpty() ? null : l.getCompound(0);
    }

    private long resta(CompoundTag e) { return Math.max(0, e.getLong("resta") - (System.currentTimeMillis() - recebido)); }

    private static String num(double v) {
        long n = (long) Math.floor(v);
        if (n >= 1_000_000) return String.format(java.util.Locale.ROOT, "%.1fM", n / 1_000_000.0);
        if (n >= 10_000) return String.format(java.util.Locale.ROOT, "%.1fk", n / 1000.0);
        return String.valueOf(n);
    }

    private static String tempo(long ms) {
        long s = Math.max(0, ms / 1000), dia = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60;
        if (dia > 0) return dia + "d " + h + "h";
        if (h > 0) return h + "h " + m + "min";
        if (m > 0) return m + "min " + (s % 60) + "s";
        return s + "s";
    }

    private static String custo(long[] c) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 4 && i < c.length; i++) if (c[i] > 0) b.append(b.length() > 0 ? " · " : "").append(num(c[i])).append(' ').append(RECURSO[i]);
        return b.length() == 0 ? "Grátis" : b.toString();
    }

    private void paginas(int quantos, int x, int y) {
        int total = Math.max(1, (quantos + POR_PAGINA - 1) / POR_PAGINA);
        pagina = Math.max(0, Math.min(total - 1, pagina));
        if (total <= 1) return;
        addRenderableWidget(BotaoReino.builder(Component.literal("<"), b -> { pagina--; rebuildWidgets(); }).bounds(x, y, 18, 16).build()).active = pagina > 0;
        addRenderableWidget(BotaoReino.builder(Component.literal(">"), b -> { pagina++; rebuildWidgets(); }).bounds(x + 110, y, 18, 16).build()).active = pagina < total - 1;
    }

    @Override
    protected void init() {
        x0 = (width - LARG) / 2;
        y0 = (height - ALT) / 2 + TOPO / 2;
        TelaStatus.criarAbas(this::addRenderableWidget, () -> x0 + 4, () -> y0 - TOPO - 2, "MEUREINO", true);   // as mesmas abas do inventário
        addRenderableWidget(BotaoReino.builder(Component.literal("x"), b -> onClose()).bounds(x0 + LARG - 22, y0 - TOPO + 7, 16, 16).build());
        // abas com ícone: a largura acompanha o nome, e a aba aberta fica dourada
        int soma = 0, quantas = 0;
        for (int i = 0; i < ABAS.length; i++) if (i != 4) { soma += font.width(ABAS[i]) + 19; quantas++; }
        int folga = Math.max(4, (LARG - 16 - (quantas - 1) * 2 - soma) / quantas), xa = x0 + 8;
        for (int i = 0; i < ABAS.length; i++) {
            if (i == 4) continue;   // a loja de decoração saiu: os blocos vêm do mundo principal
            final int idx = i;
            int la = font.width(ABAS[i]) + 19 + folga;
            addRenderableWidget(BotaoReino.builder(Component.literal(ABAS[i]), b -> { aba = idx; pagina = 0; confirmar = ""; enviar(GuerraReinos.ABRIR, 0, idx); rebuildWidgets(); })
                    .bounds(xa, y0 + 43, la, 22).icone(ICONE_ABA[i]).marcado(aba == i).aba().build()).active = aba != i;
            xa += la + 2;
        }
        boolean dentro = d.getBoolean("dentro");
        int y = y0 + 74;
        if (aba == 0) {
            int yb = y0 + ALT - 46;
            addRenderableWidget(BotaoReino.builder(Component.literal(d.getBoolean("invAtiva") ? "Invasão em andamento" : "Iniciar treino"), b -> enviar(GuerraReinos.INVASAO, 0, 0))
                    .bounds(x0 + LARG - 12 - 132, y0 + 178, 132, 22).icone(new ItemStack(Items.IRON_SWORD)).verde().build()).active = dentro && d.getBoolean("emCasa") && !d.getBoolean("invAtiva");
            if (!temObra())
                addRenderableWidget(BotaoReino.builder(Component.literal("Ir para a Loja"), b -> { aba = 2; pagina = 0; confirmar = ""; enviar(GuerraReinos.ABRIR, 0, 2); rebuildWidgets(); })
                        .bounds(x0 + LARG - 12 - 132, y0 + 146, 132, 22).icone(new ItemStack(Items.EMERALD)).destaque().build());
            addRenderableWidget(BotaoReino.builder(Component.literal("Coletar tudo"), b -> enviar(GuerraReinos.COLETAR, 0, 0)).bounds(x0 + 12, yb, 84, 22).icone(new ItemStack(Items.CHEST)).build());
            addRenderableWidget(BotaoReino.builder(Component.literal("Distribuir aldeões"), b -> enviar(GuerraReinos.DISTRIBUIR, 0, 0)).bounds(x0 + 98, yb, 118, 22).icone(new ItemStack(Items.PLAYER_HEAD)).build())
                    .active = d.getInt("alocados") < d.getInt("pop");
            if (!dentro) addRenderableWidget(BotaoReino.builder(Component.literal("Entrar no reino"), b -> enviar(GuerraReinos.ENTRAR, 0, 0)).bounds(x0 + 218, yb, 200, 22).icone(new ItemStack(Items.OAK_DOOR)).verde().build());
            else {
                addRenderableWidget(BotaoReino.builder(Component.literal("Castelo"), b -> enviar(GuerraReinos.CASA, 0, 0)).bounds(x0 + 218, yb, 60, 22).icone(new ItemStack(Items.GOLDEN_HELMET)).build()).active = !d.getBoolean("comandante");
                addRenderableWidget(BotaoReino.builder(Component.literal(d.getBoolean("comandante") ? "Voltar ao chão" : "Comandante"), b -> enviar(GuerraReinos.COMANDANTE, 0, 0)).bounds(x0 + 280, yb, 86, 22).icone(d.getBoolean("comandante") ? ItemStack.EMPTY : new ItemStack(Items.SPYGLASS)).build())
                        .active = d.getBoolean("comandante") || (d.getBoolean("emCasa") && !d.getBoolean("invAtiva"));
                addRenderableWidget(BotaoReino.builder(Component.literal("Sair"), b -> enviar(GuerraReinos.SAIR, 0, 0)).bounds(x0 + 368, yb, 50, 22).icone(new ItemStack(Items.OAK_DOOR)).vermelho().build());
            }
        } else if (aba == 1) {
            ListTag l = lista("estruturas");
            paginas(l.size(), x0 + 12, y0 + ALT - 44);
            for (int i = pagina * POR_PAGINA; i < Math.min(l.size(), (pagina + 1) * POR_PAGINA); i++) {
                CompoundTag e = l.getCompound(i);
                final int id = e.getInt("id");
                String rot = e.getString("nome") + (e.getBoolean("principal") && e.getInt("nivel") > 0 ? " " + e.getInt("nivel") : "") + (e.getLong("resta") > 0 ? " ⚒" : "");
                addRenderableWidget(BotaoReino.builder(Component.literal(rot), b -> { selecionada = id; confirmar = ""; rebuildWidgets(); })
                        .bounds(x0 + 12, y + (i - pagina * POR_PAGINA) * 17, 128, 16).icone(iconeEstrutura(e.getString("tipo")))
                        .marcado(estrutura() != null && estrutura().getInt("id") == id).build());
            }
            CompoundTag e = estrutura();
            if (e != null) {
                final int id = e.getInt("id");
                int xd = x0 + 150;
                if (e.getBoolean("produz") && e.getInt("nivel") > 0) {
                    addRenderableWidget(BotaoReino.builder(Component.literal("-"), b -> enviar(GuerraReinos.ALDEAO, id, 0)).bounds(xd + 100, y + 30, 18, 16).build()).active = e.getInt("aldeoes") > 0;
                    addRenderableWidget(BotaoReino.builder(Component.literal("+"), b -> enviar(GuerraReinos.ALDEAO, id, 1)).bounds(xd + 122, y + 30, 18, 16).build())
                            .active = e.getInt("aldeoes") < e.getInt("vagas") && d.getInt("alocados") < d.getInt("pop");
                    addRenderableWidget(BotaoReino.builder(Component.literal("Coletar"), b -> enviar(GuerraReinos.COLETAR, id, 0)).bounds(xd + 148, y + 30, 70, 16).verde().build())
                            .active = e.getDouble("acumulado") >= 1;
                }
                if (!e.getString("tipo").equals("CASTELO")) {
                    addRenderableWidget(BotaoReino.builder(Component.literal("Mudar de lugar"), b -> enviar(GuerraReinos.MOVER, id, 0)).bounds(xd, y + 84, 106, 16).build())
                            .active = e.getLong("resta") <= 0 && d.getBoolean("dentro");
                    boolean armado = confirmar.equals("demolir" + id);
                    addRenderableWidget(BotaoReino.builder(Component.literal(armado ? "Confirmar?" : "Demolir"), b -> {
                        if (armado) { confirmar = ""; enviar(GuerraReinos.DEMOLIR, id, 0); } else { confirmar = "demolir" + id; rebuildWidgets(); }
                    }).bounds(xd + 112, y + 84, 106, 16).vermelho().build());
                }
                if (e.contains("conserto"))
                    addRenderableWidget(BotaoReino.builder(Component.literal(e.getString("conserto")), b -> enviar(GuerraReinos.CONSERTAR, id, 0))
                            .bounds(xd, y + 62, 218, 16).destaque().build()).active = e.getBoolean("consertoOk");
                if (e.contains("custo") && e.getLong("resta") <= 0)
                    addRenderableWidget(BotaoReino.builder(Component.literal("Melhorar para o nível " + (e.getInt("nivel") + 1)), b -> enviar(GuerraReinos.MELHORAR, id, 0))
                            .bounds(xd, y0 + ALT - 48, 218, 20).destaque().build()).active = e.getString("trava").isEmpty();
            }
        } else if (aba == 2) {
            ListTag l = lista("loja");
            int porPagina = 8, totalLoja = Math.max(1, (l.size() + porPagina - 1) / porPagina);
            paginaLoja = Math.max(0, Math.min(totalLoja - 1, paginaLoja));
            for (int i = paginaLoja * porPagina; i < Math.min(l.size(), (paginaLoja + 1) * porPagina); i++) {
                CompoundTag c = l.getCompound(i);
                final int idx = i;
                addRenderableWidget(BotaoReino.builder(Component.literal(c.getString("nome") + " " + c.getInt("tem") + "/" + c.getInt("limite")), b -> { lojaSel = idx; rebuildWidgets(); })
                        .bounds(x0 + 12, y + (i - paginaLoja * porPagina) * 17, 148, 16).icone(iconeEstrutura(c.getInt("tipo"))).marcado(lojaSel == i).build());
            }
            if (totalLoja > 1) {
                addRenderableWidget(BotaoReino.builder(Component.literal("<"), b -> { paginaLoja--; rebuildWidgets(); }).bounds(x0 + 12, y0 + ALT - 44, 18, 16).build()).active = paginaLoja > 0;
                addRenderableWidget(BotaoReino.builder(Component.literal(">"), b -> { paginaLoja++; rebuildWidgets(); }).bounds(x0 + 142, y0 + ALT - 44, 18, 16).build()).active = paginaLoja < totalLoja - 1;
            }
            if (lojaSel >= 0 && lojaSel < l.size()) {
                CompoundTag c = l.getCompound(lojaSel);
                final int tipo = c.getInt("tipo");
                addRenderableWidget(BotaoReino.builder(Component.literal(c.getInt("lado") <= 1 ? "Construir em volta do reino" : "Comprar a planta"), b -> enviar(GuerraReinos.COMPRAR, tipo, 0)).bounds(x0 + 170, y0 + ALT - 44, 198, 20).icone(iconeEstrutura(tipo)).verde().build())
                        .active = c.getString("trava").isEmpty() && dentro;
            }
        } else if (aba == 3) {
            addRenderableWidget(BotaoReino.builder(Component.literal("Vender todos os minérios"), b -> enviar(GuerraReinos.VENDER, 0, 0)).bounds(x0 + 12, y + 74, 170, 20).icone(new ItemStack(Items.EMERALD)).destaque().build())
                    .active = d.getInt("posto") > 0 && d.getLong("valorMinerios") > 0;
            boolean podeTrocar = !dentro && d.getInt("conv") > 0 && d.getLong("bolsa") >= 100;
            addRenderableWidget(BotaoReino.builder(Component.literal("Trocar 1 ouro"), b -> enviar(GuerraReinos.CONVERTER, 0, 1)).bounds(x0 + 196, y + 74, 84, 20).build()).active = podeTrocar;
            addRenderableWidget(BotaoReino.builder(Component.literal("Trocar 5"), b -> enviar(GuerraReinos.CONVERTER, 0, 5)).bounds(x0 + 284, y + 74, 84, 20).build()).active = podeTrocar;
        } else if (aba == 6) {
            ListTag l = lista("tropas");
            int paginasTropa = Math.max(1, (l.size() + 2) / 3);
            pagina = Math.max(0, Math.min(paginasTropa - 1, pagina));
            if (paginasTropa > 1) {
                addRenderableWidget(BotaoReino.builder(Component.literal("<"), b -> { pagina--; rebuildWidgets(); }).bounds(x0 + 150, y - 4, 18, 16).build()).active = pagina > 0;
                addRenderableWidget(BotaoReino.builder(Component.literal(">"), b -> { pagina++; rebuildWidgets(); }).bounds(x0 + 172, y - 4, 18, 16).build()).active = pagina < paginasTropa - 1;
            }
            for (int i = pagina * 3; i < Math.min(l.size(), pagina * 3 + 3); i++) {
                CompoundTag c = l.getCompound(i);
                final int idx = i;
                int by = y + 16 + (i - pagina * 3) * 38;
                addRenderableWidget(BotaoReino.builder(Component.literal("Treinar 1"), b -> enviar(GuerraReinos.TREINAR, idx, 1)).bounds(x0 + 262, by, 62, 16).verde().build()).active = c.getString("trava").isEmpty();
                addRenderableWidget(BotaoReino.builder(Component.literal("Treinar 5"), b -> enviar(GuerraReinos.TREINAR, idx, 5)).bounds(x0 + 328, by, 62, 16).build()).active = c.getBoolean("pode5");
                boolean armado = confirmar.equals("dispensar" + i);
                addRenderableWidget(BotaoReino.builder(Component.literal(armado ? "ok?" : "-1"), b -> {
                    if (armado) { confirmar = ""; enviar(GuerraReinos.DISPENSAR, idx, 0); } else { confirmar = "dispensar" + idx; rebuildWidgets(); }
                }).bounds(x0 + 394, by, 26, 16).vermelho().build()).active = c.getInt("qtd") > 0;
            }
            addRenderableWidget(BotaoReino.builder(Component.literal("Cancelar a fila"), b -> enviar(GuerraReinos.CANCELAR_FILA, 0, 0)).bounds(x0 + 300, y0 + ALT - 48, 120, 20).vermelho().build())
                    .active = d.getInt("filaTam") > 0;
        } else if (aba == 5) {
            ListTag l = lista("mapa");
            if (mapaSel >= 0 && mapaSel < l.size() && l.getCompound(mapaSel).contains("nome")) {
                CompoundTag h = l.getCompound(mapaSel);
                final int casa = h.getInt("casa");
                addRenderableWidget(BotaoReino.builder(Component.literal(h.getBoolean("meu") ? "Ir para o meu reino" : "Visitar este reino"), b -> enviar(GuerraReinos.VISITAR, casa, 0))
                        .bounds(x0 + 236, y0 + ALT - 48, 132, 20).build());
                if (!h.getBoolean("meu"))
                    addRenderableWidget(BotaoReino.builder(Component.literal("⚔ Atacar este reino"), b -> enviar(GuerraReinos.ATACAR, casa, 0))
                            .bounds(x0 + 236, y0 + ALT - 72, 132, 20).vermelho().build()).active = h.getBoolean("podeAtacar");
            }
            if (mapaSel >= 0 && mapaSel < l.size() && l.getCompound(mapaSel).contains("ponto") && !l.getCompound(mapaSel).getBoolean("pontoMeu")) {
                final int ponto = l.getCompound(mapaSel).getInt("ponto");
                addRenderableWidget(BotaoReino.builder(Component.literal("⚑ Conquistar o ponto"), b -> enviar(GuerraReinos.PONTO, ponto, 0))
                        .bounds(x0 + 236, y0 + ALT - 48, 132, 20).destaque().build()).active = l.getCompound(mapaSel).getString("travaPonto").isEmpty();
            }
        } else if (aba == 4) {
            ListTag l = lista("deco");
            for (int i = 0; i < l.size(); i++) {
                CompoundTag c = l.getCompound(i);
                final int idx = i;
                int bx = x0 + 30 + (i % 2) * 180, by = y + (i / 2) * 17;
                String rot = c.getInt("qtd") + "× " + c.getString("nome") + " · " + c.getInt("preco") + " " + RECURSO[c.getInt("recurso")].toLowerCase(java.util.Locale.ROOT);
                if (font.width(rot) > 150) rot = font.plainSubstrByWidth(rot, 146) + "…";
                addRenderableWidget(BotaoReino.builder(Component.literal(rot), b -> enviar(GuerraReinos.DECO, idx, 0)).bounds(bx, by, 156, 16).build())
                        .active = dentro && d.getDouble("rec" + c.getInt("recurso")) >= c.getInt("preco");
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (++relogio % (aba == 6 ? 60 : 200) == 0) enviar(GuerraReinos.ABRIR, 0, aba);   // números novos a cada 10 segundos
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int yt = y0 - TOPO;
        g.fill(x0 - 3, yt - 3, x0 + LARG + 3, y0 + ALT + 3, 0xFF120C06);
        g.fill(x0 - 2, yt - 2, x0 + LARG + 2, y0 + ALT + 2, OURO_ESC);
        g.fill(x0 - 1, yt - 1, x0 + LARG + 1, y0 + ALT + 1, 0xFF120C06);
        g.fillGradient(x0, yt, x0 + LARG, y0 + ALT, 0xFF22242E, 0xFF16171E);   // fundo cinza-azulado escuro: o dourado e as cores dos botões se destacam
        // faixa de cima: céu do entardecer, estrelas, a silhueta do castelo, o escudo do reino, nome e situação
        g.fillGradient(x0, yt, x0 + LARG, y0 + 14, 0xFF241B3A, 0xFFB5592A);
        int[][] estrelas = {{60, 4}, {118, 9}, {171, 3}, {214, 7}, {262, 2}, {301, 10}, {338, 5}, {372, 12}, {142, 15}, {96, 13}};
        for (int[] e : estrelas) g.fill(x0 + e[0], yt + e[1], x0 + e[0] + 1, yt + e[1] + 1, 0xCCFFF3C4);
        int corReino = TelaFundarReino.COR_RGB[Math.floorMod(d.getInt("cor"), 16)] | 0xFF000000;
        int[] alturas = {10, 20, 14, 14, 26, 16, 16, 34, 16, 16, 24, 14, 14, 19, 9};
        int chao = y0 + 14;
        int fimTexto = x0 + 46 + Math.max(Math.round(font.width(d.getString("nome")) * 1.8f), font.width("Castelo nível " + d.getInt("castelo") + " · Território " + d.getInt("lote")));
        int inicioCastelo = Math.max(x0 + 178, fimTexto + 10);
        for (int i = 0; i < alturas.length; i++) {
            int sx = inicioCastelo + i * 13, sh = alturas[i];
            if (sx + 13 > x0 + LARG) break;
            g.fill(sx, chao - sh, sx + 13, chao, 0xFF17100A);
            if (sh >= 19) {   // torre: ameias, janelas acesas e bandeira
                g.fill(sx, chao - sh - 3, sx + 3, chao - sh, 0xFF17100A);
                g.fill(sx + 5, chao - sh - 3, sx + 8, chao - sh, 0xFF17100A);
                g.fill(sx + 10, chao - sh - 3, sx + 13, chao - sh, 0xFF17100A);
                g.fill(sx + 5, chao - sh + 5, sx + 8, chao - sh + 9, 0xFFFFC95A);
                if (sh >= 24) {
                    g.fill(sx + 5, chao - sh + 14, sx + 8, chao - sh + 18, 0xFFE8A53C);
                    g.fill(sx + 6, chao - sh - 12, sx + 7, chao - sh - 3, 0xFF17100A);
                    g.fill(sx + 7, chao - sh - 12, sx + 13, chao - sh - 8, corReino);
                }
            } else if (i % 3 == 2) g.fill(sx + 5, chao - sh + 4, sx + 7, chao - sh + 7, 0xFFE8A53C);
        }
        g.fill(x0, y0 + 14, x0 + LARG, y0 + 15, 0xFFE9B84A);
        // escudo com a cor do reino: corpo e ponta
        int ex = x0 + 9, ey = yt + 5;
        g.fill(ex - 2, ey - 2, ex + 28, ey + 21, 0xFF120C06);
        g.fill(ex - 1, ey - 1, ex + 27, ey + 21, 0xFFE9B84A);
        g.fill(ex + 1, ey + 1, ex + 25, ey + 21, corReino);
        for (int r = 0; r < 12; r++) {
            g.fill(ex - 2 + r, ey + 21 + r, ex + 28 - r, ey + 22 + r, 0xFF120C06);
            g.fill(ex - 1 + r, ey + 21 + r, ex + 27 - r, ey + 22 + r, 0xFFE9B84A);
            if (r < 10) g.fill(ex + 1 + r, ey + 21 + r, ex + 25 - r, ey + 22 + r, corReino);
        }
        g.fill(ex + 1, ey + 1, ex + 25, ey + 3, 0x40FFFFFF);
        grande(g, "♛", ex + 13 - Math.round(font.width("♛") * 0.9f), ey + 6, 0xFFFFE9A8, 1.8f);
        grande(g, d.getString("nome"), x0 + 46, yt + 7, 0xFFFFD877, 1.8f);
        g.drawString(font, "Castelo nível " + d.getInt("castelo") + " · Território " + d.getInt("lote"), x0 + 46, yt + 26, CLARO, true);
        String sit = d.getBoolean("invAtiva") ? "Sob ataque" : d.getLong("escudo") > 0 ? "Escudo " + tempo(d.getLong("escudo")) : d.getBoolean("dentro") ? "No reino" : "Fora do reino";
        int corSit = d.getBoolean("invAtiva") ? VERMELHO : d.getBoolean("dentro") || d.getLong("escudo") > 0 ? VERDE : CINZA;
        int ls = font.width(sit) + 20, xs = x0 + LARG - 28 - ls;
        g.fill(xs, yt + 7, xs + ls, yt + 23, 0xFF120C06);
        g.fill(xs + 1, yt + 8, xs + ls - 1, yt + 22, 0xE016171E);
        g.fill(xs + 6, yt + 13, xs + 10, yt + 17, corSit);
        g.drawString(font, sit, xs + 14, yt + 11, corSit, false);
        // recursos: uma faixa só, ícone e número; um fio embaixo mostra o quanto do armazém está cheio
        long cap = d.getLong("cap");
        g.fill(x0, y0 + 16, x0 + LARG, y0 + 38, 0xFF111218);
        for (int i = 0; i < 4; i++) {
            int larguraCelula = LARG / 4, rx = x0 + i * larguraCelula;
            double tem = d.getDouble("rec" + i);
            boolean cheio = i < 3 && tem >= cap - 0.5;
            String v = num(tem);
            int total = 20 + font.width(v), tx = rx + (larguraCelula - total) / 2;
            g.renderItem(ICONE[i], tx, y0 + 18);
            g.drawString(font, v, tx + 20, y0 + 23, cheio ? VERMELHO : i == 3 ? 0xFFFFD877 : 0xFFFFFFFF, true);
            if (i < 3 && cap > 0) {
                int lb = 44, bx = rx + (larguraCelula - lb) / 2;
                g.fill(bx, y0 + 35, bx + lb, y0 + 36, 0x50FFFFFF);
                g.fill(bx, y0 + 35, bx + (int) Math.round(lb * Math.max(0, Math.min(1, tem / cap))), y0 + 36, cheio ? VERMELHO : COR_RECURSO[i]);
            }
            if (i > 0) g.fill(rx, y0 + 21, rx + 1, y0 + 33, 0x30FFFFFF);
        }
        g.fill(x0 + 8, y0 + 67, x0 + LARG - 8, y0 + 68, 0x30FFFFFF);   // fio sob as abas
        int y = y0 + 76;
        if (aba == 0) {
            // população: um número grande, o resto em cinza
            int ax = x0 + 12, ay = y0 + 73;
            cartao(g, ax, ay, 200, 54, 0xFF57B040);
            icone(g, new ItemStack(Items.PLAYER_HEAD), ax + 6, ay + 11, 2f);
            int pop = d.getInt("pop"), aloc = d.getInt("alocados"), cons = d.getInt("construtores"), livres = d.getInt("livres");
            g.drawString(font, "População", ax + 46, ay + 5, OURO, false);
            int lg = grande(g, String.valueOf(aloc), ax + 46, ay + 16, 0xFFFFFFFF, 2f);
            lg += grande(g, " / ", ax + 46 + lg, ay + 16, 0xFF9AA0B4, 2f);
            grande(g, String.valueOf(pop), ax + 46 + lg, ay + 16, 0xFFFFD877, 2f);
            barra(g, ax + 46, ay + 35, 146, pop <= 0 ? 0 : aloc / (double) pop, VERDE);
            g.drawString(font, "trabalhando", ax + 46, ay + 42, 0xFF9AA0B4, false);
            String tl = "⚒ " + livres + "/" + cons + " livres";
            g.drawString(font, tl, ax + 192 - font.width(tl), ay + 42, livres > 0 ? 0xFF9AA0B4 : VERMELHO, false);
            // situação militar
            int mx0 = x0 + 218;
            cartao(g, mx0, ay, 200, 54, 0xFFD9584A);
            icone(g, new ItemStack(Items.IRON_SWORD), mx0 + 6, ay + 11, 2f);
            g.drawString(font, "Situação militar", mx0 + 46, ay + 5, OURO, false);
            int lp = grande(g, "✦ " + d.getInt("prestigio"), mx0 + 46, ay + 16, 0xFFFFD877, 2f);
            g.drawString(font, "prestígio", mx0 + 52 + lp, ay + 23, 0xFF9AA0B4, false);
            g.drawString(font, "Invasões " + d.getInt("defesas") + " venc. · " + d.getInt("quedas") + " perd.", mx0 + 46, ay + 34, 0xFF9AA0B4, false);
            g.drawString(font, "Guerras " + d.getInt("vitorias") + " vit. · " + d.getInt("resistiu") + " def.", mx0 + 46, ay + 43, 0xFF9AA0B4, false);
            // uma linha: o que falta ou o próximo passo
            String aviso = d.getBoolean("semComida") ? "Sem comida: a produção caiu pela metade!" : d.getBoolean("semSoldo") ? "Sem FRX-Coin para o soldo: tropas fracas!" : d.getString("heroi");
            boolean ruim = d.getBoolean("semComida") || d.getBoolean("semSoldo");
            if (font.width(aviso) > LARG - 30) aviso = font.plainSubstrByWidth(aviso, LARG - 36) + "…";
            int xav = x0 + LARG / 2 - font.width(aviso) / 2, ir = ruim ? -1 : aviso.indexOf("rank ");
            g.fill(xav - 14, y0 + 128, xav + font.width(aviso) + 14, y0 + 141, 0xFF111218);   // faixa atrás do aviso
            g.fill(xav - 15, y0 + 130, xav - 14, y0 + 139, 0xFF111218); g.fill(xav + font.width(aviso) + 14, y0 + 130, xav + font.width(aviso) + 15, y0 + 139, 0xFF111218);
            if (ir >= 0 && ir + 6 <= aviso.length()) {   // o rank pedido em dourado
                g.drawString(font, aviso.substring(0, ir), xav, y0 + 131, 0xFFB8BCCB, false);
                g.drawString(font, aviso.substring(ir, ir + 6), xav + font.width(aviso.substring(0, ir)), y0 + 131, 0xFFFFD877, false);
                g.drawString(font, aviso.substring(ir + 6), xav + font.width(aviso.substring(0, ir + 6)), y0 + 131, 0xFFB8BCCB, false);
            } else g.drawString(font, aviso, xav, y0 + 131, ruim ? VERMELHO : 0xFFB8BCCB, false);
            // construções: sem quadro, só um fio separando
            g.fill(x0 + 12, y0 + 142, x0 + LARG - 12, y0 + 143, 0x30FFFFFF);
            int oy = y0 + 146;
            icone(g, new ItemStack(Items.IRON_AXE), ax + 2, oy - 1, 1.5f);
            ListTag l = lista("estruturas");
            int linha = 0, obras = 0;
            for (int i = 0; i < l.size(); i++) if (l.getCompound(i).getLong("resta") > 0) obras++;
            g.drawString(font, "Construções" + (obras > 2 ? " (" + obras + ")" : ""), ax + 34, oy + 2, OURO, false);
            for (int i = 0; i < l.size() && linha < 2; i++) {
                CompoundTag e = l.getCompound(i);
                if (e.getLong("resta") <= 0) continue;
                long resta = resta(e), total = Math.max(1, e.getLong("total"));
                int ly = oy + 1 + linha * 12;
                String nomeObra = e.getString("nome") + (e.getInt("nivel") == 0 ? " (nova)" : " → nv " + (e.getInt("nivel") + 1));
                if (font.width(nomeObra) > 112) nomeObra = font.plainSubstrByWidth(nomeObra, 108) + "…";
                g.drawString(font, nomeObra, ax + 112, ly, CLARO, false);
                barra(g, ax + 230, ly + 2, 110, 1.0 - resta / (double) total, OURO);
                g.drawString(font, resta <= 0 ? "pronto" : tempo(resta), ax + 346, ly, resta <= 0 ? VERDE : CLARO, false);
                linha++;
            }
            if (linha == 0) g.drawString(font, "Nenhuma obra em andamento.", ax + 34, oy + 13, 0xFF9AA0B4, false);
            // treino de defesa
            g.fill(x0 + 12, y0 + 173, x0 + LARG - 12, y0 + 174, 0x30FFFFFF);
            int ty = y0 + 178;
            icone(g, new ItemStack(Items.SHIELD), ax + 2, ty - 1, 1.5f);
            g.drawString(font, "Treino de defesa", ax + 34, ty + 2, OURO, false);
            String treino = d.getInt("invPremio") > 0 ? "Vença e ganhe " + d.getLong("invValor") + " FRX-Coin (" + d.getInt("invPremio") + " hoje)" : "Prêmios de hoje esgotados: treino livre";
            g.drawString(font, treino, ax + 34, ty + 13, 0xFF9AA0B4, false);
            g.fill(x0 + 12, y0 + 206, x0 + LARG - 12, y0 + 207, 0x30FFFFFF);
        } else if (aba == 1) {
            cartao(g, x0 + 145, y0 + 72, LARG - 155, ALT - 92);   // quadro dos detalhes, ao lado da lista
            CompoundTag e = estrutura();
            int xd = x0 + 150;
            if (e != null) {
                icone(g, iconeEstrutura(e.getString("tipo")), xd, y - 2, 0.75f);
                g.drawString(font, e.getString("nome"), xd + 15, y, OURO, false);
                if (e.getBoolean("principal")) { String nv = "nível " + e.getInt("nivel"); g.drawString(font, nv, x0 + LARG - 16 - font.width(nv), y, 0xFFFFD877, false); }
                g.drawString(font, e.getString("info"), xd, y + 12, CLARO, false);
                long resta = resta(e);
                if (e.getLong("resta") > 0) g.drawString(font, "⚒ Em obra: " + (resta <= 0 ? "terminando..." : tempo(resta)), xd, y + 22, OURO, false);
                if (e.getBoolean("produz") && e.getInt("nivel") > 0) {
                    g.drawString(font, "Aldeões: " + e.getInt("aldeoes") + "/" + e.getInt("vagas"), xd, y + 34, CLARO, false);
                    double ac = e.getDouble("acumulado"), teto = Math.max(1, e.getDouble("teto"));
                    g.drawString(font, "Produzindo " + num(e.getDouble("taxa")) + " por hora", xd, y + 50, CLARO, false);
                    g.fill(xd, y + 61, xd + 218, y + 67, 0xFF111218);
                    g.fill(xd, y + 61, xd + (int) (218 * Math.min(1.0, ac / teto)), y + 67, ac >= teto - 0.5 ? VERMELHO : 0xFF57B040);
                    g.drawString(font, ac >= teto - 0.5 ? "Cheio! Colete para voltar a produzir." : "Guardado: " + num(ac) + " de " + num(teto), xd, y + 70, ac >= teto - 0.5 ? VERMELHO : CINZA, false);
                }
                if (e.contains("custo")) {
                    int yc = y0 + ALT - 74;
                    g.drawString(font, "Custo: " + custo(e.getLongArray("custo")), xd, yc, CLARO, false);
                    String trava = e.getString("trava");
                    if (!trava.isEmpty() && e.getLong("resta") <= 0) {
                        if (font.width(trava) > 222) trava = font.plainSubstrByWidth(trava, 216) + "…";
                        g.drawString(font, trava, xd, yc + 11, VERMELHO, false);
                    } else g.drawString(font, "Tempo: " + tempo(e.getLong("tempo")), xd, yc + 11, CLARO, false);
                }
            }
        } else if (aba == 2) {
            ListTag l = lista("loja");
            cartao(g, x0 + 165, y0 + 72, LARG - 175, ALT - 92);
            int xd = x0 + 170;
            if (lojaSel >= 0 && lojaSel < l.size()) {
                CompoundTag c = l.getCompound(lojaSel);
                icone(g, iconeEstrutura(c.getInt("tipo")), xd, y - 2, 0.75f);
                g.drawString(font, c.getString("nome"), xd + 15, y, OURO, false);
                int ly = y + 13;
                for (net.minecraft.util.FormattedCharSequence parte : font.split(Component.literal(c.getString("desc")), 198)) { g.drawString(font, parte, xd, ly, CLARO, false); ly += 10; }
                g.drawString(font, "Você tem " + c.getInt("tem") + " de " + c.getInt("limite"), xd, ly + 6, CINZA, false);
                g.drawString(font, c.getInt("lado") <= 1 ? "Cerca o reino inteiro, com 4 portões" : "Área: " + c.getInt("lado") + "×" + c.getInt("lado") + " blocos", xd, ly + 17, CINZA, false);
                g.drawString(font, "Custo: " + custo(c.getLongArray("custo")), xd, ly + 32, CLARO, false);
                g.drawString(font, "Tempo: " + tempo(c.getLong("tempo")), xd, ly + 43, CLARO, false);
                String trava = c.getString("trava");
                if (trava.isEmpty() && !d.getBoolean("dentro")) trava = "Entre no seu reino para construir.";
                if (!trava.isEmpty()) g.drawString(font, trava, xd, y0 + ALT - 56, VERMELHO, false);
            } else g.drawString(font, "Escolha uma estrutura na lista.", xd, y, CINZA, false);
        } else if (aba == 3) {
            cartao(g, x0 + 10, y0 + 72, LARG - 20, 100, OURO);
            cartao(g, x0 + 10, y0 + 175, LARG - 20, 40, 0xFFFFD877);
            g.drawString(font, "Minérios guardados", x0 + 16, y, OURO, false);
            for (int i = 0; i < 4; i++) {
                int rx = x0 + 16 + i * 88;
                g.renderItem(ICONE_MIN[i], rx, y + 12);
                grande(g, num(d.getDouble("min" + i)), rx + 20, y + 14, 0xFFFFFFFF, 1.4f);
                g.drawString(font, MINERIO[i], rx, y + 32, CINZA, false);
            }
            String venda = d.getInt("posto") <= 0 ? "Construa um Posto de Venda para vender." : "Valem " + d.getLong("valorMinerios") + " FRX-Coin no seu Posto.";
            g.drawString(font, venda, x0 + 16, y + 48, d.getInt("posto") <= 0 ? VERMELHO : CLARO, false);
            g.drawString(font, "Ouro do mundo principal", x0 + 196, y + 48, OURO, false);
            g.drawString(font, "1 ouro = 100 FRX-Coin. A troca é só de ida.", x0 + 16, y + 104, CLARO, false);
            g.drawString(font, "Hoje você ainda pode trocar " + d.getInt("conv") + " ouro(s). Na bolsa: " + (d.getLong("bolsa") / 100) + " ouro(s).", x0 + 16, y + 115, CINZA, false);
            if (d.getBoolean("dentro")) g.drawString(font, "A troca de ouro é feita no mundo principal, com /reino.", x0 + 16, y + 126, CINZA, false);
        } else if (aba == 6) {
            ListTag l = lista("tropas");
            int usado = d.getInt("usadoTropa"), vagas = d.getInt("vagasTropa");
            g.drawString(font, "Tropas: " + usado + " de " + vagas + " vagas", x0 + 16, y, usado >= vagas && vagas > 0 ? VERMELHO : OURO, false);
            String forca = d.getInt("quartel") > 0 ? "Quartel nível " + d.getInt("quartel") + " (força das tropas)" : "Sem Quartel";
            g.drawString(font, forca, x0 + LARG - 16 - font.width(forca), y, CINZA, false);
            for (int i = pagina * 3; i < Math.min(l.size(), pagina * 3 + 3); i++) {
                CompoundTag c = l.getCompound(i);
                int ly = y + 16 + (i - pagina * 3) * 38;
                cartao(g, x0 + 11, ly - 4, LARG - 22, 37, i < COR_TROPA.length ? COR_TROPA[i] : OURO);
                if (i < ICONE_TROPA.length) icone(g, ICONE_TROPA[i], x0 + 17, ly + 6, 1f);
                int tx = x0 + 38;
                g.drawString(font, c.getString("nome"), tx, ly, 0xFFFFFFFF, false);
                String qtd = "× " + c.getInt("qtd") + (c.getInt("fila") > 0 ? "  (+" + c.getInt("fila") + " na fila)" : "");
                g.drawString(font, qtd, tx + font.width(c.getString("nome")) + 6, ly, 0xFFFFD877, false);
                String desc = c.getString("desc");
                if (font.width(desc) > 216) desc = font.plainSubstrByWidth(desc, 210) + "…";
                g.drawString(font, desc, tx, ly + 11, CINZA, false);
                String trava = c.getString("trava");
                boolean bloqueada = d.getInt("quartel") < c.getInt("quartel");
                String linha = bloqueada ? trava : custo(c.getLongArray("custo")) + " · " + tempo(c.getLong("tempo")) + " · " + c.getInt("espaco") + (c.getInt("espaco") == 1 ? " vaga" : " vagas");
                if (font.width(linha) > 216) linha = font.plainSubstrByWidth(linha, 210) + "…";
                g.drawString(font, linha, tx, ly + 22, bloqueada ? VERMELHO : OURO, false);
            }
            int yf = y0 + ALT - 44;
            if (d.getInt("filaTam") > 0) {
                long resta = Math.max(0, d.getLong("treinoResta") - (System.currentTimeMillis() - recebido));
                g.drawString(font, "⚒ Treinando " + d.getString("treinoNome") + ": " + (resta <= 0 ? "terminando..." : tempo(resta)) + (d.getInt("filaTam") > 1 ? " · mais " + (d.getInt("filaTam") - 1) + " na fila" : ""), x0 + 16, yf, OURO, false);
            } else g.drawString(font, d.getInt("quartel") <= 0 ? "Construa um Quartel e um Acampamento na Loja." : "Ninguém em treino.", x0 + 16, yf, CINZA, false);
            if (d.getBoolean("semComida")) g.drawString(font, "Sem comida: as tropas ficam fracas.", x0 + 16, yf + 11, VERMELHO, false);
            else g.drawString(font, "Cada vaga ocupada come 2 de comida por hora.", x0 + 16, yf + 11, CINZA, false);
        } else if (aba == 5) {
            ListTag l = lista("mapa");
            cartao(g, x0 + 10, y0 + 72, 218, ALT - 92);
            cartao(g, x0 + 231, y0 + 72, LARG - 241, ALT - 92);
            for (int i = 0; i < l.size(); i++) {
                CompoundTag h = l.getCompound(i);
                int hx = hexX(h), hy = hexY(h);
                if (i == mapaSel) hexagono(g, hx, hy, RAIO_HEX + 2, OURO);
                int cor = h.contains("nome") ? TelaFundarReino.COR_RGB[Math.floorMod(h.getInt("cor"), 16)] : h.getBoolean("reino") ? 0xFF4C6B2F : 0xFF7A6540;
                hexagono(g, hx, hy, RAIO_HEX - 1, cor);
                if (h.contains("ponto") && h.getInt("pontoCor") >= 0) hexagono(g, hx, hy, RAIO_HEX - 5, TelaFundarReino.COR_RGB[Math.floorMod(h.getInt("pontoCor"), 16)]);
                if (h.getBoolean("meu")) g.drawString(font, "♛", hx - font.width("♛") / 2, hy - 4, 0xFF000000, false);
                else if (h.contains("nome")) { String nvh = String.valueOf(h.getInt("nivel")); g.drawString(font, nvh, hx - font.width(nvh) / 2, hy - 4, 0xFF000000, false); }
            }
            int xi = x0 + 236;
            if (mapaSel >= 0 && mapaSel < l.size()) {
                CompoundTag h = l.getCompound(mapaSel);
                if (h.contains("nome")) {
                    g.drawString(font, "♛ " + h.getString("nome"), xi, y, OURO, false);
                    g.drawString(font, "Dono: " + h.getString("nick"), xi, y + 13, CLARO, false);
                    g.drawString(font, "Castelo nível " + h.getInt("nivel"), xi, y + 24, CLARO, false);
                    g.drawString(font, "✦ Prestígio " + h.getInt("prestigio"), xi, y + 35, OURO, false);
                    if (h.getLong("escudo") > 0) g.drawString(font, "🛡 Escudo: " + tempo(h.getLong("escudo")), xi, y + 46, VERDE, false);
                    if (h.getBoolean("meu")) g.drawString(font, "Este é o seu reino.", xi, y + 60, VERDE, false);
                    else {
                        String tg = h.getString("travaAtaque");
                        if (!tg.isEmpty()) { int ly = y + 60; for (net.minecraft.util.FormattedCharSequence linha : font.split(Component.literal(tg), 180)) { g.drawString(font, linha, xi, ly, h.getBoolean("podeAtacar") ? CINZA : VERMELHO, false); ly += 10; } }
                    }
                } else if (h.getBoolean("reino")) {
                    g.drawString(font, "Terreno livre", xi, y, OURO, false);
                    g.drawString(font, "Esperando um reino novo.", xi, y + 13, CINZA, false);
                } else {
                    g.drawString(font, "⚑ " + h.getString("pontoNome"), xi, y, OURO, false);
                    g.drawString(font, h.getString("pontoTaxa"), xi, y + 13, CLARO, false);
                    int ly = y + 26;
                    for (net.minecraft.util.FormattedCharSequence linha : font.split(Component.literal(h.getString("pontoDono")), 184)) { g.drawString(font, linha, xi, ly, h.getBoolean("pontoMeu") ? VERDE : CLARO, false); ly += 10; }
                    g.drawString(font, h.getString("pontoForca"), xi, ly + 2, CINZA, false);
                    ly += 16;
                    for (net.minecraft.util.FormattedCharSequence linha : font.split(Component.literal(h.getString("travaPonto")), 184)) { g.drawString(font, linha, xi, ly, VERMELHO, false); ly += 10; }
                }
            } else {
                g.drawString(font, "Terra dos Reinos", xi, y, OURO, false);
                g.drawString(font, "Clique num hexágono.", xi, y + 13, CINZA, false);
            }
            if (mapaSel < 0 || mapaSel >= l.size()) {
                g.fill(xi, y + 60, xi + 8, y + 68, 0xFF4C6B2F); g.drawString(font, "terreno livre", xi + 12, y + 60, CINZA, false);
                g.fill(xi, y + 72, xi + 8, y + 80, 0xFF7A6540); g.drawString(font, "ponto de recurso", xi + 12, y + 72, CINZA, false);
                g.drawString(font, "O número é o nível do Castelo.", xi, y + 86, CINZA, false);
                g.drawString(font, "Ponto com cor: já tem dono.", xi, y + 98, CINZA, false);
            }
        } else if (aba == 4) {
            ListTag l = lista("deco");
            for (int i = 0; i < l.size(); i++) {
                Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(l.getCompound(i).getString("item")));
                if (item != null) g.renderItem(new ItemStack(item), x0 + 12 + (i % 2) * 180, y - 2 + (i / 2) * 17);
            }
            if (!d.getBoolean("dentro")) g.drawString(font, "Entre no seu reino para comprar decoração.", x0 + 16, y0 + ALT - 32, VERMELHO, false);
        }
        String msg = d.getString("msg");
        if (!msg.isEmpty()) {
            if (font.width(msg) > LARG - 20) msg = font.plainSubstrByWidth(msg, LARG - 26) + "…";
            g.drawString(font, msg, x0 + LARG / 2 - font.width(msg) / 2, y0 + ALT - 14, d.getBoolean("ok") ? VERDE : VERMELHO, false);
        } else if (aba == 0) {   // rodapé da aba Reino: a janela de guerra
            String guerra = d.getString("guerra");
            if (font.width(guerra) > LARG - 30) guerra = font.plainSubstrByWidth(guerra, LARG - 36) + "…";
            g.drawString(font, "⚔ " + guerra, x0 + 12, y0 + ALT - 14, guerra.startsWith("Guerra aberta") ? VERDE : CINZA, false);
        } else g.drawString(font, "Decoração é livre no seu terreno. Estruturas vêm da Loja.", x0 + 12, y0 + ALT - 14, CINZA, false);
        super.render(g, mx, my, pt);
    }

    private boolean temObra() {
        ListTag l = lista("estruturas");
        for (int i = 0; i < l.size(); i++) if (l.getCompound(i).getLong("resta") > 0) return true;
        return false;
    }

    /** Quadro leve: só um fundo mais escuro, sem moldura. */
    private static void cartao(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF3A3D4F);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF2A2C39);
    }

    /** Quadro com uma faixa de cor à esquerda, para separar os assuntos pela cor. */
    private static void cartao(GuiGraphics g, int x, int y, int w, int h, int cor) {
        cartao(g, x, y, w, h);
        g.fill(x, y, x + 3, y + h, cor);
    }

    private static void barra(GuiGraphics g, int x, int y, int w, double parte, int cor) {
        g.fill(x, y, x + w, y + 3, 0xFF120C06);
        int cheio = (int) Math.round(w * Math.max(0, Math.min(1, parte)));
        if (cheio > 0) g.fill(x, y, x + cheio, y + 3, cor);
    }

    /** Texto ampliado; devolve a largura que ocupou. */
    private int grande(GuiGraphics g, String t, int x, int y, int cor, float escala) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(escala, escala, 1f);
        g.drawString(font, t, 0, 0, cor, true);
        g.pose().popPose();
        return Math.round(font.width(t) * escala);
    }

    private static void icone(GuiGraphics g, ItemStack st, int x, int y, float escala) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(escala, escala, 1f);
        g.renderItem(st, 0, 0);
        g.pose().popPose();
    }

    private int hexX(CompoundTag h) { return x0 + 120 + (int) Math.round(RAIO_HEX * 1.7320508 * (h.getInt("q") + h.getInt("r") / 2.0)); }
    private int hexY(CompoundTag h) { return y0 + 156 + (int) Math.round(RAIO_HEX * 1.5 * h.getInt("r")); }

    /** Hexágono de ponta para cima, pintado linha a linha. */
    private static void hexagono(GuiGraphics g, int cx, int cy, int r, int cor) {
        double meia = r * 0.8660254;
        for (int dy = -r; dy <= r; dy++) {
            double a = Math.abs(dy) <= r / 2.0 ? meia : meia * (r - Math.abs(dy)) / (r / 2.0);
            int l = (int) Math.round(a);
            if (l > 0) g.fill(cx - l, cy + dy, cx + l, cy + dy + 1, cor);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int botao) {
        if (aba == 5 && botao == 0) {
            ListTag l = lista("mapa");
            for (int i = 0; i < l.size(); i++) {
                double dx = mx - hexX(l.getCompound(i)), dy = my - hexY(l.getCompound(i));
                if (dx * dx + dy * dy <= (RAIO_HEX - 1) * (RAIO_HEX - 1)) { mapaSel = i; rebuildWidgets(); return true; }
            }
        }
        return super.mouseClicked(mx, my, botao);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
