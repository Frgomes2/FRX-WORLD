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
            CLARO = 0xFFF1E3C0, CINZA = 0xFFB3A27F, VERDE = 0xFF8FD46B, VERMELHO = 0xFFFF7A6B;
    private static final int LARG = 430, ALT = 260, POR_PAGINA = 7, RAIO_HEX = 11;
    private static final String[] ABAS = {"Reino", "Estruturas", "Loja", "Economia", "Decoração", "Mapa", "Exército"};
    private static final String[] RECURSO = {"Madeira", "Pedra", "Comida", "FRX-Coin"};
    private static final String[] MINERIO = {"Carvão", "Ferro", "Ouro", "Diamante"};
    private static final ItemStack[] ICONE = {new ItemStack(Items.OAK_LOG), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.BREAD), new ItemStack(Items.GOLD_NUGGET)};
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
        addRenderableWidget(Button.builder(Component.literal("<"), b -> { pagina--; rebuildWidgets(); }).bounds(x, y, 18, 16).build()).active = pagina > 0;
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { pagina++; rebuildWidgets(); }).bounds(x + 110, y, 18, 16).build()).active = pagina < total - 1;
    }

    @Override
    protected void init() {
        x0 = (width - LARG) / 2;
        y0 = (height - ALT) / 2;
        TelaStatus.criarAbas(this::addRenderableWidget, () -> x0 + 4, () -> y0 - 2, "MEUREINO", true);   // as mesmas abas do inventário
        addRenderableWidget(Button.builder(Component.literal("x"), b -> onClose()).bounds(x0 + LARG - 20, y0 + 4, 16, 16).build());
        int coluna = 0;
        for (int i = 0; i < ABAS.length; i++) {
            if (i == 4) continue;   // a loja de decoração saiu: os blocos vêm do mundo principal
            final int idx = i;
            addRenderableWidget(Button.builder(Component.literal(ABAS[i]), b -> { aba = idx; pagina = 0; confirmar = ""; enviar(GuerraReinos.ABRIR, 0, idx); rebuildWidgets(); })
                    .bounds(x0 + 8 + coluna * 69, y0 + 48, 68, 18).build()).active = aba != i;
            coluna++;
        }
        boolean dentro = d.getBoolean("dentro");
        int y = y0 + 74;
        if (aba == 0) {
            addRenderableWidget(Button.builder(Component.literal("Coletar tudo"), b -> enviar(GuerraReinos.COLETAR, 0, 0)).bounds(x0 + 12, y0 + ALT - 50, 116, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Distribuir aldeões"), b -> enviar(GuerraReinos.DISTRIBUIR, 0, 0)).bounds(x0 + 132, y0 + ALT - 50, 116, 20).build())
                    .active = d.getInt("alocados") < d.getInt("pop");
            addRenderableWidget(Button.builder(Component.literal(d.getBoolean("invAtiva") ? "Invasão em andamento" : "⚔ Treino de defesa: chamar saqueadores"), b -> enviar(GuerraReinos.INVASAO, 0, 0))
                    .bounds(x0 + 12, y0 + ALT - 72, 236, 20).build()).active = dentro && d.getBoolean("emCasa") && !d.getBoolean("invAtiva");
            if (!dentro) addRenderableWidget(Button.builder(Component.literal("Entrar no reino"), b -> enviar(GuerraReinos.ENTRAR, 0, 0)).bounds(x0 + 252, y0 + ALT - 50, 116, 20).build());
            else {
                addRenderableWidget(Button.builder(Component.literal("Castelo"), b -> enviar(GuerraReinos.CASA, 0, 0)).bounds(x0 + 252, y0 + ALT - 72, 56, 20).build()).active = !d.getBoolean("comandante");
                addRenderableWidget(Button.builder(Component.literal(d.getBoolean("comandante") ? "Voltar ao chão" : "👁 Comandante"), b -> enviar(GuerraReinos.COMANDANTE, 0, 0)).bounds(x0 + 312, y0 + ALT - 72, 106, 20).build())
                        .active = d.getBoolean("comandante") || (d.getBoolean("emCasa") && !d.getBoolean("invAtiva"));
                addRenderableWidget(Button.builder(Component.literal("Sair para o mundo"), b -> enviar(GuerraReinos.SAIR, 0, 0)).bounds(x0 + 252, y0 + ALT - 50, 116, 20).build());
            }
        } else if (aba == 1) {
            ListTag l = lista("estruturas");
            paginas(l.size(), x0 + 12, y0 + ALT - 44);
            for (int i = pagina * POR_PAGINA; i < Math.min(l.size(), (pagina + 1) * POR_PAGINA); i++) {
                CompoundTag e = l.getCompound(i);
                final int id = e.getInt("id");
                String rot = e.getString("nome") + (e.getBoolean("principal") && e.getInt("nivel") > 0 ? " " + e.getInt("nivel") : "") + (e.getLong("resta") > 0 ? " ⚒" : "");
                addRenderableWidget(Button.builder(Component.literal(rot), b -> { selecionada = id; confirmar = ""; rebuildWidgets(); })
                        .bounds(x0 + 12, y + (i - pagina * POR_PAGINA) * 17, 128, 16).build()).active = estrutura() == null || estrutura().getInt("id") != id;
            }
            CompoundTag e = estrutura();
            if (e != null) {
                final int id = e.getInt("id");
                int xd = x0 + 150;
                if (e.getBoolean("produz") && e.getInt("nivel") > 0) {
                    addRenderableWidget(Button.builder(Component.literal("-"), b -> enviar(GuerraReinos.ALDEAO, id, 0)).bounds(xd + 100, y + 30, 18, 16).build()).active = e.getInt("aldeoes") > 0;
                    addRenderableWidget(Button.builder(Component.literal("+"), b -> enviar(GuerraReinos.ALDEAO, id, 1)).bounds(xd + 122, y + 30, 18, 16).build())
                            .active = e.getInt("aldeoes") < e.getInt("vagas") && d.getInt("alocados") < d.getInt("pop");
                    addRenderableWidget(Button.builder(Component.literal("Coletar"), b -> enviar(GuerraReinos.COLETAR, id, 0)).bounds(xd + 148, y + 30, 70, 16).build())
                            .active = e.getDouble("acumulado") >= 1;
                }
                if (!e.getString("tipo").equals("CASTELO")) {
                    addRenderableWidget(Button.builder(Component.literal("Mudar de lugar"), b -> enviar(GuerraReinos.MOVER, id, 0)).bounds(xd, y + 84, 106, 16).build())
                            .active = e.getLong("resta") <= 0 && d.getBoolean("dentro");
                    boolean armado = confirmar.equals("demolir" + id);
                    addRenderableWidget(Button.builder(Component.literal(armado ? "Confirmar?" : "Demolir"), b -> {
                        if (armado) { confirmar = ""; enviar(GuerraReinos.DEMOLIR, id, 0); } else { confirmar = "demolir" + id; rebuildWidgets(); }
                    }).bounds(xd + 112, y + 84, 106, 16).build());
                }
                if (e.contains("conserto"))
                    addRenderableWidget(Button.builder(Component.literal(e.getString("conserto")), b -> enviar(GuerraReinos.CONSERTAR, id, 0))
                            .bounds(xd, y + 62, 218, 16).build()).active = e.getBoolean("consertoOk");
                if (e.contains("custo") && e.getLong("resta") <= 0)
                    addRenderableWidget(Button.builder(Component.literal("Melhorar para o nível " + (e.getInt("nivel") + 1)), b -> enviar(GuerraReinos.MELHORAR, id, 0))
                            .bounds(xd, y0 + ALT - 48, 218, 20).build()).active = e.getString("trava").isEmpty();
            }
        } else if (aba == 2) {
            ListTag l = lista("loja");
            int porPagina = 8, totalLoja = Math.max(1, (l.size() + porPagina - 1) / porPagina);
            paginaLoja = Math.max(0, Math.min(totalLoja - 1, paginaLoja));
            for (int i = paginaLoja * porPagina; i < Math.min(l.size(), (paginaLoja + 1) * porPagina); i++) {
                CompoundTag c = l.getCompound(i);
                final int idx = i;
                addRenderableWidget(Button.builder(Component.literal(c.getString("nome") + " " + c.getInt("tem") + "/" + c.getInt("limite")), b -> { lojaSel = idx; rebuildWidgets(); })
                        .bounds(x0 + 12, y + (i - paginaLoja * porPagina) * 17, 148, 16).build()).active = lojaSel != i;
            }
            if (totalLoja > 1) {
                addRenderableWidget(Button.builder(Component.literal("<"), b -> { paginaLoja--; rebuildWidgets(); }).bounds(x0 + 12, y0 + ALT - 44, 18, 16).build()).active = paginaLoja > 0;
                addRenderableWidget(Button.builder(Component.literal(">"), b -> { paginaLoja++; rebuildWidgets(); }).bounds(x0 + 142, y0 + ALT - 44, 18, 16).build()).active = paginaLoja < totalLoja - 1;
            }
            if (lojaSel >= 0 && lojaSel < l.size()) {
                CompoundTag c = l.getCompound(lojaSel);
                final int tipo = c.getInt("tipo");
                addRenderableWidget(Button.builder(Component.literal(c.getInt("lado") <= 1 ? "Construir em volta do reino" : "Comprar a planta"), b -> enviar(GuerraReinos.COMPRAR, tipo, 0)).bounds(x0 + 170, y0 + ALT - 44, 198, 20).build())
                        .active = c.getString("trava").isEmpty() && dentro;
            }
        } else if (aba == 3) {
            addRenderableWidget(Button.builder(Component.literal("Vender todos os minérios"), b -> enviar(GuerraReinos.VENDER, 0, 0)).bounds(x0 + 12, y + 74, 170, 20).build())
                    .active = d.getInt("posto") > 0 && d.getLong("valorMinerios") > 0;
            boolean podeTrocar = !dentro && d.getInt("conv") > 0 && d.getLong("bolsa") >= 100;
            addRenderableWidget(Button.builder(Component.literal("Trocar 1 ouro"), b -> enviar(GuerraReinos.CONVERTER, 0, 1)).bounds(x0 + 196, y + 74, 84, 20).build()).active = podeTrocar;
            addRenderableWidget(Button.builder(Component.literal("Trocar 5"), b -> enviar(GuerraReinos.CONVERTER, 0, 5)).bounds(x0 + 284, y + 74, 84, 20).build()).active = podeTrocar;
        } else if (aba == 6) {
            ListTag l = lista("tropas");
            int paginasTropa = Math.max(1, (l.size() + 2) / 3);
            pagina = Math.max(0, Math.min(paginasTropa - 1, pagina));
            if (paginasTropa > 1) {
                addRenderableWidget(Button.builder(Component.literal("<"), b -> { pagina--; rebuildWidgets(); }).bounds(x0 + 150, y - 4, 18, 16).build()).active = pagina > 0;
                addRenderableWidget(Button.builder(Component.literal(">"), b -> { pagina++; rebuildWidgets(); }).bounds(x0 + 172, y - 4, 18, 16).build()).active = pagina < paginasTropa - 1;
            }
            for (int i = pagina * 3; i < Math.min(l.size(), pagina * 3 + 3); i++) {
                CompoundTag c = l.getCompound(i);
                final int idx = i;
                int by = y + 16 + (i - pagina * 3) * 38;
                addRenderableWidget(Button.builder(Component.literal("Treinar 1"), b -> enviar(GuerraReinos.TREINAR, idx, 1)).bounds(x0 + 262, by, 62, 16).build()).active = c.getString("trava").isEmpty();
                addRenderableWidget(Button.builder(Component.literal("Treinar 5"), b -> enviar(GuerraReinos.TREINAR, idx, 5)).bounds(x0 + 328, by, 62, 16).build()).active = c.getBoolean("pode5");
                boolean armado = confirmar.equals("dispensar" + i);
                addRenderableWidget(Button.builder(Component.literal(armado ? "ok?" : "-1"), b -> {
                    if (armado) { confirmar = ""; enviar(GuerraReinos.DISPENSAR, idx, 0); } else { confirmar = "dispensar" + idx; rebuildWidgets(); }
                }).bounds(x0 + 394, by, 26, 16).build()).active = c.getInt("qtd") > 0;
            }
            addRenderableWidget(Button.builder(Component.literal("Cancelar a fila"), b -> enviar(GuerraReinos.CANCELAR_FILA, 0, 0)).bounds(x0 + 300, y0 + ALT - 48, 120, 20).build())
                    .active = d.getInt("filaTam") > 0;
        } else if (aba == 5) {
            ListTag l = lista("mapa");
            if (mapaSel >= 0 && mapaSel < l.size() && l.getCompound(mapaSel).contains("nome")) {
                CompoundTag h = l.getCompound(mapaSel);
                final int casa = h.getInt("casa");
                addRenderableWidget(Button.builder(Component.literal(h.getBoolean("meu") ? "Ir para o meu reino" : "Visitar este reino"), b -> enviar(GuerraReinos.VISITAR, casa, 0))
                        .bounds(x0 + 236, y0 + ALT - 48, 132, 20).build());
                if (!h.getBoolean("meu"))
                    addRenderableWidget(Button.builder(Component.literal("⚔ Atacar este reino"), b -> enviar(GuerraReinos.ATACAR, casa, 0))
                            .bounds(x0 + 236, y0 + ALT - 72, 132, 20).build()).active = h.getBoolean("podeAtacar");
            }
            if (mapaSel >= 0 && mapaSel < l.size() && l.getCompound(mapaSel).contains("ponto") && !l.getCompound(mapaSel).getBoolean("pontoMeu")) {
                final int ponto = l.getCompound(mapaSel).getInt("ponto");
                addRenderableWidget(Button.builder(Component.literal("⚑ Conquistar o ponto"), b -> enviar(GuerraReinos.PONTO, ponto, 0))
                        .bounds(x0 + 236, y0 + ALT - 48, 132, 20).build()).active = l.getCompound(mapaSel).getString("travaPonto").isEmpty();
            }
        } else if (aba == 4) {
            ListTag l = lista("deco");
            for (int i = 0; i < l.size(); i++) {
                CompoundTag c = l.getCompound(i);
                final int idx = i;
                int bx = x0 + 30 + (i % 2) * 180, by = y + (i / 2) * 17;
                String rot = c.getInt("qtd") + "× " + c.getString("nome") + " · " + c.getInt("preco") + " " + RECURSO[c.getInt("recurso")].toLowerCase(java.util.Locale.ROOT);
                if (font.width(rot) > 150) rot = font.plainSubstrByWidth(rot, 146) + "…";
                addRenderableWidget(Button.builder(Component.literal(rot), b -> enviar(GuerraReinos.DECO, idx, 0)).bounds(bx, by, 156, 16).build())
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
        g.fill(x0 - 3, y0 - 3, x0 + LARG + 3, y0 + ALT + 3, OURO_ESC);
        g.fill(x0 - 1, y0 - 1, x0 + LARG + 1, y0 + ALT + 1, MADEIRA_ESC);
        g.fill(x0, y0, x0 + LARG, y0 + ALT, MADEIRA);
        // faixa de cima: estandarte, nome e nível
        g.fill(x0, y0, x0 + LARG, y0 + 22, MADEIRA_ESC);
        g.fill(x0 + 6, y0 + 4, x0 + 16, y0 + 18, TelaFundarReino.COR_RGB[Math.floorMod(d.getInt("cor"), 16)]);
        g.drawString(font, "♛ " + d.getString("nome"), x0 + 22, y0 + 7, OURO, false);
        String nv = "Castelo nível " + d.getInt("castelo") + " · terreno " + d.getInt("lote");
        g.drawString(font, nv, x0 + LARG - 26 - font.width(nv), y0 + 7, CLARO, false);
        // recursos
        long cap = d.getLong("cap");
        for (int i = 0; i < 4; i++) {
            int rx = x0 + 8 + i * 104;
            g.fill(rx, y0 + 25, rx + 100, y0 + 45, MADEIRA_CLARA);
            g.renderItem(ICONE[i], rx + 2, y0 + 27);
            String v = num(d.getDouble("rec" + i)) + (i < 3 ? "/" + num(cap) : "");
            boolean cheio = i < 3 && d.getDouble("rec" + i) >= cap - 0.5;
            g.drawString(font, v, rx + 21, y0 + 31, cheio ? VERMELHO : i == 3 ? OURO : CLARO, false);
        }
        g.fill(x0 + 8, y0 + 70, x0 + LARG - 8, y0 + ALT - 20, MADEIRA_ESC);
        int y = y0 + 76;
        if (aba == 0) {
            g.drawString(font, "Aldeões trabalhando: " + d.getInt("alocados") + " de " + d.getInt("pop"), x0 + 16, y, CLARO, false);
            g.drawString(font, "Construtores livres: " + d.getInt("livres") + " de " + d.getInt("construtores"), x0 + 16, y + 12, CLARO, false);
            if (d.getBoolean("semComida")) g.drawString(font, "Sem comida: a produção caiu pela metade!", x0 + 16, y + 24, VERMELHO, false);
            int xp = x0 + 236;
            g.drawString(font, "✦ Prestígio: " + d.getInt("prestigio"), xp, y, OURO, false);
            g.drawString(font, "Invasões: " + d.getInt("defesas") + " vencidas, " + d.getInt("quedas") + " perdidas", xp, y + 12, CLARO, false);
            if (!d.getBoolean("semComida") && !d.getBoolean("semSoldo")) g.drawString(font, d.getString("heroi"), x0 + 16, y + 24, CINZA, false);
            g.drawString(font, "Guerras: " + d.getInt("vitorias") + " vitórias, " + d.getInt("resistiu") + " defesas", xp, y + 24, CLARO, false);
            if (d.getBoolean("semSoldo") && !d.getBoolean("semComida")) g.drawString(font, "Sem FRX-Coin para o soldo: tropas fracas!", x0 + 16, y + 24, VERMELHO, false);
            g.drawString(font, d.getLong("escudo") > 0 ? "🛡 Escudo: " + tempo(d.getLong("escudo")) : d.getString("guerra"), xp, y + 36, d.getLong("escudo") > 0 ? VERDE : CINZA, false);
            g.drawString(font, "Obras em andamento", x0 + 16, y + 40, OURO, false);
            ListTag l = lista("estruturas");
            int linha = 0;
            for (int i = 0; i < l.size() && linha < 3; i++) {
                CompoundTag e = l.getCompound(i);
                if (e.getLong("resta") <= 0) continue;
                long resta = resta(e), total = Math.max(1, e.getLong("total"));
                int ly = y + 53 + linha * 14;
                g.drawString(font, e.getString("nome") + (e.getInt("nivel") == 0 ? " (nova)" : " → nível " + (e.getInt("nivel") + 1)), x0 + 16, ly, CLARO, false);
                g.fill(x0 + 170, ly, x0 + 290, ly + 8, MADEIRA_CLARA);
                g.fill(x0 + 170, ly, x0 + 170 + (int) (120 * (1.0 - resta / (double) total)), ly + 8, OURO);
                g.drawString(font, resta <= 0 ? "pronto" : tempo(resta), x0 + 296, ly, resta <= 0 ? VERDE : CLARO, false);
                linha++;
            }
            if (linha == 0) g.drawString(font, "Nenhuma. Use a Loja para construir ou melhore uma estrutura.", x0 + 16, y + 53, CINZA, false);
            String treino = d.getInt("invPremio") > 0 ? "Vencer o treino paga " + d.getLong("invValor") + " FRX-Coin (restam " + d.getInt("invPremio") + " com prêmio hoje)." : "Os treinos com prêmio de hoje já foram. Dá para treinar sem prêmio.";
            g.drawString(font, treino, x0 + 16, y0 + ALT - 86, CINZA, false);
        } else if (aba == 1) {
            CompoundTag e = estrutura();
            int xd = x0 + 150;
            if (e != null) {
                g.drawString(font, e.getString("nome") + (e.getBoolean("principal") ? " · nível " + e.getInt("nivel") : ""), xd, y, OURO, false);
                g.drawString(font, e.getString("info"), xd, y + 12, CLARO, false);
                long resta = resta(e);
                if (e.getLong("resta") > 0) g.drawString(font, "⚒ Em obra: " + (resta <= 0 ? "terminando..." : tempo(resta)), xd, y + 22, OURO, false);
                if (e.getBoolean("produz") && e.getInt("nivel") > 0) {
                    g.drawString(font, "Aldeões: " + e.getInt("aldeoes") + "/" + e.getInt("vagas"), xd, y + 34, CLARO, false);
                    double ac = e.getDouble("acumulado"), teto = Math.max(1, e.getDouble("teto"));
                    g.drawString(font, "Produzindo " + num(e.getDouble("taxa")) + " por hora", xd, y + 50, CLARO, false);
                    g.fill(xd, y + 61, xd + 218, y + 67, MADEIRA_CLARA);
                    g.fill(xd, y + 61, xd + (int) (218 * Math.min(1.0, ac / teto)), y + 67, ac >= teto - 0.5 ? VERMELHO : VERDE);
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
            int xd = x0 + 170;
            if (lojaSel >= 0 && lojaSel < l.size()) {
                CompoundTag c = l.getCompound(lojaSel);
                g.drawString(font, c.getString("nome"), xd, y, OURO, false);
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
            g.drawString(font, "Minérios guardados", x0 + 16, y, OURO, false);
            for (int i = 0; i < 4; i++) {
                int rx = x0 + 16 + i * 88;
                g.renderItem(ICONE_MIN[i], rx, y + 12);
                g.drawString(font, num(d.getDouble("min" + i)), rx + 20, y + 16, CLARO, false);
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
                g.fill(x0 + 12, ly - 3, x0 + LARG - 6 - 6, ly + 32, MADEIRA);
                g.drawString(font, c.getString("nome") + " × " + c.getInt("qtd") + (c.getInt("fila") > 0 ? "  (+" + c.getInt("fila") + " na fila)" : ""), x0 + 16, ly, CLARO, false);
                String desc = c.getString("desc");
                if (font.width(desc) > 238) desc = font.plainSubstrByWidth(desc, 232) + "…";
                g.drawString(font, desc, x0 + 16, ly + 11, CINZA, false);
                String trava = c.getString("trava");
                boolean bloqueada = d.getInt("quartel") < c.getInt("quartel");
                String linha = bloqueada ? trava : custo(c.getLongArray("custo")) + " · " + tempo(c.getLong("tempo")) + " · " + c.getInt("espaco") + (c.getInt("espaco") == 1 ? " vaga" : " vagas");
                g.drawString(font, linha, x0 + 16, ly + 22, bloqueada ? VERMELHO : OURO, false);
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
        } else g.drawString(font, "Decoração é livre no seu terreno. Estruturas vêm da Loja.", x0 + 12, y0 + ALT - 14, CINZA, false);
        super.render(g, mx, my, pt);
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
