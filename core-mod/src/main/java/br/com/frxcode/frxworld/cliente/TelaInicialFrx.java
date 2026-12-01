package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.FrxWorld;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Axis;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.ModListScreen;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tela inicial do FRX-WORLD (no lugar da do Minecraft e da do Ice and Fire): fundo do castelo ao luar, logo,
 * botões em pixel e o painel "Mais fortes" com o top 10 do site (craft.frgomes.com.br/api/publico/menu), com a
 * cabeça da skin de cada jogador. Tudo é desenhado numa área virtual de 1280×720 escalada para a janela.
 * "Jogar no FRX-WORLD" entra direto no servidor; com Shift abre a lista de servidores.
 * Se algo der erro aqui, volta para a tela normal do Minecraft até fechar o jogo.
 */
@Mod.EventBusSubscriber(modid = FrxWorld.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class TelaInicialFrx extends Screen {
    private static final ResourceLocation FUNDO = new ResourceLocation(FrxWorld.MOD_ID, "textures/gui/menu/fundo.png");
    private static final ResourceLocation LOGO = new ResourceLocation(FrxWorld.MOD_ID, "textures/gui/menu/logo.png");
    private static final int FUNDO_W = 1672, FUNDO_H = 941, LOGO_W = 976, LOGO_H = 233;
    private static final int VW = 1280, VH = 720;
    private static final String ENDERECO_PADRAO = "impairment-marcus.tun.ply.gg";
    private static final String URL_MENU = "https://craft.frgomes.com.br/api/publico/menu";

    private static volatile boolean falhou;
    private static volatile List<Linha> top = List.of();
    private static volatile String estado = "carregando";   // carregando | ok | erro
    private static volatile boolean online;
    private static volatile int jogando;
    private static volatile String frase = "";
    private static volatile long buscadoEm;

    private record Linha(String nome, String conta, int nivel, String rank, String classe) {}
    private record Botao(int x, int y, int w, int h, String texto, int icone, int cor, Runnable acao) {}

    private final List<Botao> botoes = new ArrayList<>();
    private float s = 1, ox, oy;
    private final long abriu = Util.getMillis();

    public TelaInicialFrx() { super(Component.literal("FRX-WORLD")); }

    // ------------------------------------------------------------------ entrar no lugar da tela inicial

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void aoAbrir(ScreenEvent.Opening e) {
        if (falhou) return;
        Screen nova = e.getNewScreen();
        if (nova instanceof TitleScreen || (nova != null && nova.getClass().getName().startsWith("com.github.alexthe666.iceandfire") && nova.getClass().getSimpleName().contains("MainMenu")))
            e.setNewScreen(new TelaInicialFrx());
    }

    private void desistir(Throwable t) {
        falhou = true;
        FrxWorld.LOG.error("Tela inicial do FRX-WORLD falhou; voltando para a do Minecraft", t);
        Minecraft.getInstance().setScreen(new TitleScreen());
    }

    // ------------------------------------------------------------------ dados do site

    private static void buscar() {
        if (Util.getMillis() - buscadoEm < 60_000 && !"erro".equals(estado)) return;
        buscadoEm = Util.getMillis();
        HttpClient cli = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest req = HttpRequest.newBuilder(URI.create(URL_MENU)).timeout(Duration.ofSeconds(8)).header("User-Agent", "FRX-WORLD-mod").GET().build();
        cli.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((r, erro) -> {
            if (erro != null || r == null || r.statusCode() != 200) { if (top.isEmpty()) estado = "erro"; return; }
            try {
                JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
                List<Linha> lista = new ArrayList<>();
                JsonArray arr = o.getAsJsonArray("top");
                if (arr != null) for (JsonElement el : arr) {
                    JsonObject j = el.getAsJsonObject();
                    lista.add(new Linha(texto(j, "nome"), texto(j, "conta"), j.has("nivel") ? j.get("nivel").getAsInt() : 0, texto(j, "rank"), texto(j, "classe")));
                }
                top = List.copyOf(lista);
                online = o.has("online") && o.get("online").getAsBoolean();
                jogando = o.has("jogadores") ? o.get("jogadores").getAsInt() : 0;
                frase = texto(o, "frase");
                estado = "ok";
            } catch (Exception ex) { if (top.isEmpty()) estado = "erro"; }
        });
    }

    private static String texto(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }

    /** Textura de uma skin baixada do site, com o tamanho real (64×64 ou a antiga 64×32). */
    private record Skin(ResourceLocation tex, int w, int h) {}
    private static final Map<String, Skin> SKINS = new ConcurrentHashMap<>();
    private static final java.util.Set<String> PEDIDAS = ConcurrentHashMap.newKeySet();
    private static final String URL_SKIN = "https://craft.frgomes.com.br/api/publico/skin?nick=";

    /**
     * A mesma skin que o site mostra (a que o jogador usa no servidor, do SkinsRestorer): baixa uma vez por nome
     * de craft.frgomes.com.br/api/publico/skin; enquanto não chega (ou se falhar), a skin padrão daquele nome.
     */
    private static Skin skin(String nick) {
        String nome = nick == null || nick.isEmpty() ? "?" : nick;
        String chave = nome.toLowerCase(java.util.Locale.ROOT);
        Skin pronta = SKINS.get(chave);
        if (pronta != null) return pronta;
        if (PEDIDAS.add(chave)) {
            HttpClient cli = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            HttpRequest req = HttpRequest.newBuilder(URI.create(URL_SKIN + java.net.URLEncoder.encode(nome, java.nio.charset.StandardCharsets.UTF_8)))
                    .timeout(Duration.ofSeconds(8)).header("User-Agent", "FRX-WORLD-mod").GET().build();
            cli.sendAsync(req, HttpResponse.BodyHandlers.ofByteArray()).whenComplete((r, erro) -> {
                if (erro != null || r == null || r.statusCode() != 200 || r.body() == null || r.body().length == 0) return;
                byte[] png = r.body();
                Minecraft.getInstance().execute(() -> {
                    try {
                        com.mojang.blaze3d.platform.NativeImage img = com.mojang.blaze3d.platform.NativeImage.read(new java.io.ByteArrayInputStream(png));
                        int w = img.getWidth(), h = img.getHeight();
                        ResourceLocation rl = new ResourceLocation(FrxWorld.MOD_ID, "menu_skin/" + chave.replaceAll("[^a-z0-9_.-]", "_"));
                        Minecraft.getInstance().getTextureManager().register(rl, new net.minecraft.client.renderer.texture.DynamicTexture(img));
                        SKINS.put(chave, new Skin(rl, w, h));
                    } catch (Exception ex) { /* PNG inválido: fica a padrão */ }
                });
            });
        }
        return new Skin(DefaultPlayerSkin.getDefaultSkin(UUIDUtil.createOfflinePlayerUUID(nome)), 64, 64);
    }

    // ------------------------------------------------------------------ botões

    @Override
    protected void init() {
        buscar();
        Minecraft mc = Minecraft.getInstance();
        botoes.clear();
        botoes.add(new Botao(160, 286, 410, 70, "Jogar no FRX-WORLD", 1, 0, this::jogar));
        botoes.add(new Botao(160, 372, 410, 58, "Um jogador", 2, 1, () -> mc.setScreen(new SelectWorldScreen(this))));
        botoes.add(new Botao(160, 446, 200, 58, "Mods", 3, 1, () -> mc.setScreen(new ModListScreen(this))));
        botoes.add(new Botao(370, 446, 200, 58, "Opções", 4, 1, () -> mc.setScreen(new OptionsScreen(this, mc.options))));
        botoes.add(new Botao(160, 520, 410, 58, "Sair do jogo", 5, 1, mc::stop));
    }

    private void jogar() {
        Minecraft mc = Minecraft.getInstance();
        if (hasShiftDown()) { mc.setScreen(new JoinMultiplayerScreen(this)); return; }
        // O JourneyMap guarda o mapa explorado numa pasta com o NOME do servidor. Para o mapa de cada um continuar valendo,
        // o botão entra com o mesmo nome que o jogador já usava: o da entrada dele na lista ou, para quem entrava por
        // "Conexão direta" (que não cria entrada visível), o nome padrão do Minecraft ("Servidor de Minecraft").
        String ip = ENDERECO_PADRAO, nome = net.minecraft.client.resources.language.I18n.get("selectServer.defaultName");
        try {
            ServerList lista = new ServerList(mc);
            lista.load();
            for (int i = 0; i < lista.size(); i++) if (lista.get(i).ip.contains("ply.gg")) { ip = lista.get(i).ip; break; }
            // dono do servidor: já entrou por localhost alguma vez (na lista ou por conexão direta) e o servidor responde neste computador
            if (lista.get("localhost") != null || lista.get("127.0.0.1") != null || lista.get("localhost:25565") != null) {
                try (java.net.Socket teste = new java.net.Socket()) {
                    teste.connect(new java.net.InetSocketAddress("127.0.0.1", 25565), 400);
                    ip = "localhost";
                } catch (Exception foraDoAr) { /* não é o computador do servidor (ou ele está desligado): entra pelo endereço de fora */ }
            }
            ServerData salvo = lista.get(ip);   // procura nas entradas visíveis e nas de conexão direta
            if (salvo != null && salvo.name != null && !salvo.name.isBlank()) nome = salvo.name;
        } catch (Exception ignorado) { /* sem servers.dat: fica o endereço padrão */ }
        ServerData dados = new ServerData(nome, ip, false);   // o JourneyMap guarda o mapa pelo nome do servidor: com o nome da lista o mapa já explorado continua valendo
        ConnectScreen.startConnecting(this, mc, ServerAddress.parseString(ip), dados, false);
    }

    private void calcular() {
        s = Math.min(width / (float) VW, height / (float) VH);
        ox = (width - VW * s) / 2f;
        oy = (height - VH * s) / 2f;
    }

    private Botao sob(double mx, double my) {
        double vx = (mx - ox) / s, vy = (my - oy) / s;
        for (Botao b : botoes) if (vx >= b.x && vx < b.x + b.w && vy >= b.y && vy < b.y + b.h) return b;
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int botao) {
        if (botao == 0) {
            Botao b = sob(mx, my);
            if (b != null) {
                Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
                try { b.acao.run(); } catch (Throwable t) { desistir(t); }
                return true;
            }
        }
        return super.mouseClicked(mx, my, botao);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean isPauseScreen() { return false; }

    // ------------------------------------------------------------------ desenho

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        try { desenhar(g, mx, my); } catch (Throwable t) { desistir(t); }
    }

    private void desenhar(GuiGraphics g, int mx, int my) {
        calcular();
        RenderSystem.enableBlend();
        // fundo cobrindo a janela inteira
        float bs = Math.max(width / (float) FUNDO_W, height / (float) FUNDO_H);
        g.pose().pushPose();
        g.pose().translate((width - FUNDO_W * bs) / 2f, (height - FUNDO_H * bs) / 2f, 0);
        g.pose().scale(bs, bs, 1);
        g.blit(FUNDO, 0, 0, 0, 0, FUNDO_W, FUNDO_H, FUNDO_W, FUNDO_H);
        g.pose().popPose();

        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(s, s, 1);

        // logo e frase amarela
        int lw = 563, lh = lw * LOGO_H / LOGO_W;
        g.blit(LOGO, 99, 28, lw, lh, 0, 0, LOGO_W, LOGO_H, LOGO_W, LOGO_H);
        String fr = frase.isEmpty() ? "Bem-vindo ao FRX-WORLD!" : frase;
        g.pose().pushPose();
        g.pose().translate(640, 236, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-18));
        float pulso = 1.6f * (1f + 0.06f * Mth.sin((Util.getMillis() - abriu) / 160f));
        g.pose().scale(pulso, pulso, 1);
        g.drawString(font, fr, -font.width(fr) / 2, -4, 0xFFFFFF55, true);
        g.pose().popPose();

        // botões
        Botao em = sob(mx, my);
        for (Botao b : botoes) botao(g, b, b == em);

        painel(g);

        // rodapé
        g.fill(0, 690, VW, VH, 0xC0100C18);
        String ver = ModList.get().getModContainerById(FrxWorld.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("");
        texto(g, "FRX-WORLD v" + ver, 14, 697, 2f, 0xFFFFFFFF, false);
        String st = switch (estado) {
            case "ok" -> online ? "● Servidor online" + (jogando > 0 ? " · " + jogando + " jogando" : "") : "● Servidor fora do ar";
            case "erro" -> "● Sem conexão com o site";
            default -> "● Conectando...";
        };
        int cor = "ok".equals(estado) && online ? 0xFF55FF55 : "ok".equals(estado) ? 0xFFFF5555 : 0xFFAAAAAA;
        String linha = st + "  ·  craft.frgomes.com.br";
        texto(g, linha, VW - 14 - (int) (font.width(linha) * 2f), 697, 2f, cor, false);

        g.pose().popPose();
    }

    private void texto(GuiGraphics g, String t, float x, float y, float esc, int cor, boolean centro) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(esc, esc, 1);
        g.drawString(font, t, centro ? -font.width(t) / 2 : 0, 0, cor, true);
        g.pose().popPose();
    }

    private static void moldura(GuiGraphics g, int x, int y, int w, int h, int fundo, int claro, int escuro) {
        g.fill(x, y, x + w, y + h, 0xFF0A0A0E);
        g.fill(x + 4, y + 4, x + w - 4, y + h - 4, fundo);
        g.fill(x + 4, y + 4, x + w - 4, y + 8, claro);
        g.fill(x + 4, y + 4, x + 8, y + h - 4, claro);
        g.fill(x + 4, y + h - 10, x + w - 4, y + h - 4, escuro);
        g.fill(x + w - 8, y + 4, x + w - 4, y + h - 4, escuro);
    }

    private void botao(GuiGraphics g, Botao b, boolean sobre) {
        boolean verde = b.cor == 0;
        int fundo = verde ? (sobre ? 0xFF5CC23A : 0xFF4AA62E) : (sobre ? 0xFF7A7A86 : 0xFF5E5E68);
        int claro = verde ? 0xFF8BE05A : 0xFF9A9AA6;
        int escuro = verde ? 0xFF2E6B1A : 0xFF3A3A42;
        moldura(g, b.x, b.y, b.w, b.h, fundo, claro, escuro);
        // rebites nos cantos
        int rb = verde ? 0xFFB8F08A : 0xFFB0B0BA;
        g.fill(b.x + 10, b.y + 10, b.x + 14, b.y + 14, rb);
        g.fill(b.x + b.w - 14, b.y + 10, b.x + b.w - 10, b.y + 14, rb);
        g.fill(b.x + 10, b.y + b.h - 16, b.x + 14, b.y + b.h - 12, rb);
        g.fill(b.x + b.w - 14, b.y + b.h - 16, b.x + b.w - 10, b.y + b.h - 12, rb);
        if (sobre) g.fill(b.x - 4, b.y - 4, b.x + b.w + 4, b.y, 0xFFFFFF55);

        int tam = b.h - 26;
        int ix = b.x + 24, iy = b.y + (b.h - tam) / 2 - 2;
        icone(g, b.icone, ix, iy, tam);
        float esc = verde ? 2.8f : 2.8f;
        int tx = verde ? b.x + b.w / 2 + 30 : b.w > 300 ? b.x + b.w / 2 + 20 : b.x + b.w / 2 + 24;
        texto(g, b.texto, tx, b.y + (b.h - 8 * esc) / 2f - 2, esc, 0xFFFFFFFF, true);
    }

    // ícones 8×8 em pixel
    private static final String[] ENGRENAGEM = {"..#..#..", ".######.", ".##..##.", "###..###", "###..###", ".##..##.", ".######.", "..#..#.."};
    private static final String[] FERRAMENTAS = {"#.....##", "##...###", ".##.###.", "..####..", "..###...", ".###.#..", "###...#.", "##.....#"};
    private static final String[] PORTA = {"######..", "#....#..", "#....#..", "#..#.#..", "#....#.#", "#....#.#", "#....#..", "######.."};
    private static final String[] PLAY = {"##......", "####....", "######..", "########", "########", "######..", "####....", "##......"};
    private static final String[] COROA = {"#..##..#", "#..##..#", "##.##.##", "########", "########", ".######.", ".######.", "........"};

    private static void bitmap(GuiGraphics g, String[] m, int x, int y, int tam, int cor, int sombra) {
        int p = Math.max(1, tam / 8);
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) if (m[r].charAt(c) == '#') {
            if (sombra != 0) g.fill(x + c * p + p / 2, y + r * p + p / 2, x + (c + 1) * p + p / 2, y + (r + 1) * p + p / 2, sombra);
            g.fill(x + c * p, y + r * p, x + (c + 1) * p, y + (r + 1) * p, cor);
        }
    }

    private void icone(GuiGraphics g, int qual, int x, int y, int tam) {
        switch (qual) {
            case 1 -> bitmap(g, PLAY, x, y, tam, 0xFFFFFFFF, 0xFF2E6B1A);
            case 2 -> {   // a cara de quem está jogando
                g.fill(x - 2, y - 2, x + tam + 2, y + tam + 2, 0xFF0A0A0E);
                cabeca(g, skin(Minecraft.getInstance().getUser().getName()), x, y, tam);
            }
            case 3 -> bitmap(g, FERRAMENTAS, x, y, tam, 0xFFD8D8E0, 0xFF2A2A30);
            case 4 -> bitmap(g, ENGRENAGEM, x, y, tam, 0xFFD8D8E0, 0xFF2A2A30);
            case 5 -> bitmap(g, PORTA, x, y, tam, 0xFFE0A040, 0xFF5A3A10);
            default -> { }
        }
    }

    private static void cabeca(GuiGraphics g, Skin sk, int x, int y, int tam) {
        RenderSystem.enableBlend();
        int fw = Math.max(1, sk.w() / 64), fh = fw;   // 1 "pixel" da skin (skins HD de 128 → 2)
        g.blit(sk.tex(), x, y, tam, tam, 8 * fw, 8 * fh, 8 * fw, 8 * fh, sk.w(), sk.h());
        g.blit(sk.tex(), x, y, tam, tam, 40 * fw, 8 * fh, 8 * fw, 8 * fh, sk.w(), sk.h());
    }

    private static int corRank(String r) {
        return switch (r) {
            case "S" -> 0xFFB03AD4; case "A" -> 0xFFD43A3A; case "B" -> 0xFFE08A1E; case "C" -> 0xFF2F7AD4;
            case "D" -> 0xFF3FA62C; case "E" -> 0xFF9A7A50; default -> 0xFF2A2A30;
        };
    }

    /** Corta o texto (com "...") para caber em {@code max} pixels virtuais na escala {@code esc}. */
    private String cortar(String t, float esc, int max) {
        if (font.width(t) * esc <= max) return t;
        String c = t;
        while (c.length() > 1 && font.width(c + "...") * esc > max) c = c.substring(0, c.length() - 1);
        return c + "...";
    }

    private void painel(GuiGraphics g) {
        int px = 736, py = 70, pw = 490, ph = 604;
        moldura(g, px, py, pw, ph, 0xEE23252E, 0xFF5A5E6E, 0xFF14151A);
        // cabeçalho
        bitmap(g, COROA, px + 96, py + 20, 32, 0xFFFFC832, 0xFF6A4A0A);
        texto(g, "Mais fortes", px + pw / 2f + 22, py + 22, 3.4f, 0xFFFFD84A, true);
        g.fill(px + 24, py + 66, px + pw - 24, py + 70, 0xFFB88A2A);

        List<Linha> l = top;
        int y0 = py + 82;
        if (l.isEmpty()) {
            String msg = "erro".equals(estado) ? "Ranking indisponível agora" : "Carregando ranking...";
            texto(g, msg, px + pw / 2f, py + ph / 2f, 2.2f, 0xFFAAAAAA, true);
        }
        for (int i = 0; i < Math.min(10, l.size()); i++) {
            Linha j = l.get(i);
            int y = y0 + i * 48;
            g.fill(px + 16, y, px + pw - 16, y + 44, 0xFF0E0F14);
            g.fill(px + 18, y + 2, px + pw - 18, y + 42, i % 2 == 0 ? 0xFF30333E : 0xFF2A2C36);
            int corPos = i == 0 ? 0xFFFFD84A : i == 1 ? 0xFFE6E6F0 : i == 2 ? 0xFFE0904A : 0xFFFFC832;
            texto(g, String.valueOf(i + 1), px + 44, y + 11, 2.8f, corPos, true);
            g.fill(px + 68, y + 4, px + 104, y + 40, 0xFF0A0A0E);
            cabeca(g, skin(j.conta().isEmpty() ? j.nome() : j.conta()), px + 70, y + 6, 32);   // a skin é da conta (personagens extras usam a dela)
            texto(g, cortar(j.nome(), 2.2f, 158), px + 116, y + 13, 2.2f, 0xFFFFFFFF, false);
            texto(g, cortar(j.classe(), 1.8f, 96), px + 284, y + 15, 1.8f, 0xFF9A9CAA, false);
            String nv = String.valueOf(j.nivel());
            texto(g, nv, px + pw - 66 - font.width(nv) * 2.6f, y + 11, 2.6f, 0xFFFFD84A, false);
            int rx = px + pw - 56;
            g.fill(rx, y + 6, rx + 32, y + 38, 0xFF0A0A0E);
            g.fill(rx + 2, y + 8, rx + 30, y + 36, corRank(j.rank()));
            texto(g, j.rank(), rx + 16, y + 12, 2.6f, 0xFFFFFFFF, true);
        }
        texto(g, "nível · atualiza pelo site", px + pw / 2f, py + ph - 34, 2f, 0xFFD8C890, true);
    }
}
