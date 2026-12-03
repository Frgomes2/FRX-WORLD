package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.rede.AcaoHabilidade;
import br.com.frxcode.frxworld.rede.Rede;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Teclas do FRX-WORLD (reconfiguráveis em Opções → Controles → FRX-WORLD). */
public final class Teclas {
    public static final String CATEGORIA = "key.categories.frxworld";
    public static final KeyMapping[] BARRA = {
            tecla("hab1", GLFW.GLFW_KEY_R), tecla("hab2", GLFW.GLFW_KEY_G), tecla("hab3", GLFW.GLFW_KEY_V),
            tecla("hab4", GLFW.GLFW_KEY_C), tecla("ultimate", GLFW.GLFW_KEY_X),
            // espaços extras, liberados pelo rank da Guilda (E, D, C, B)
            tecla("hab5", GLFW.GLFW_KEY_Z), tecla("hab6", GLFW.GLFW_KEY_H), tecla("hab7", GLFW.GLFW_KEY_N), tecla("hab8", GLFW.GLFW_KEY_Y)
    };
    public static final KeyMapping MENU = tecla("habilidades", GLFW.GLFW_KEY_K);
    public static final KeyMapping PERSONAGENS = tecla("personagens", GLFW.GLFW_KEY_F8);
    /** Mostra o código para criar a senha da conta do site. */
    public static final KeyMapping SITE = tecla("site", GLFW.GLFW_KEY_F9);
    /** Abre os bolsos da calça (costurados pela Costureira). */
    public static final KeyMapping BOLSOS = tecla("bolsos", GLFW.GLFW_KEY_O);
    /** Despertar: poder especial da classe (Invocador: Levante-se!). */
    public static final KeyMapping DESPERTAR = tecla("despertar", GLFW.GLFW_KEY_B);
    /** Saiyajin: sobe uma forma Super Saiyajin (agachado volta ao normal). */
    public static final KeyMapping TRANSFORMAR = tecla("transformar", GLFW.GLFW_KEY_U);
    /** Exército de sombras (Invocador): 3 atalhos para uma sombra escolhida + chamar/recolher todas. */
    public static final KeyMapping[] SOMBRAS = {
            tecla("sombra1", InputConstants.UNKNOWN.getValue()), tecla("sombra2", InputConstants.UNKNOWN.getValue()),
            tecla("sombra3", InputConstants.UNKNOWN.getValue()), tecla("sombras_todas", GLFW.GLFW_KEY_Z)
    };

    /** Invocador: marca a criatura na mira como alvo das sombras (padrão: botão do meio do mouse). */
    public static final KeyMapping ALVO_SOMBRAS = new KeyMapping("key.frxworld.alvo_sombras", KeyConflictContext.IN_GAME, InputConstants.Type.MOUSE,
            GLFW.GLFW_MOUSE_BUTTON_MIDDLE, CATEGORIA);

    /**
     * Guerra dos Reinos: uma tecla para cada ordem, sem tecla definida de início (o jogador escolhe em Controles).
     * Ordem: Grito de Guerra, Cura do Campo, Guarda Real, reunir as tropas, defender o Castelo, atacar à vontade.
     */
    public static final KeyMapping[] REINO = {
            tecla("reino_grito", InputConstants.UNKNOWN.getValue()), tecla("reino_cura", InputConstants.UNKNOWN.getValue()), tecla("reino_guarda", InputConstants.UNKNOWN.getValue()),
            tecla("reino_reunir", InputConstants.UNKNOWN.getValue()), tecla("reino_defender", InputConstants.UNKNOWN.getValue()), tecla("reino_avancar", InputConstants.UNKNOWN.getValue()),
            tecla("reino_seguir", InputConstants.UNKNOWN.getValue())
    };

    /** Troca o que o radar da batalha mostra: tudo, só inimigos, só tropas, desligado. Começa na tecla I (a R é da 1ª habilidade). */
    public static final KeyMapping RADAR = tecla("reino_radar", GLFW.GLFW_KEY_I);

    private Teclas() {}

    private static KeyMapping tecla(String nome, int codigo) {
        return new KeyMapping("key.frxworld." + nome, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, codigo, CATEGORIA);
    }

    /** Chamado a cada tick do cliente. */
    public static void processar() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        for (int i = 0; i < BARRA.length; i++) {
            while (BARRA[i].consumeClick()) {
                if (mc.screen == null) Rede.CANAL.sendToServer(new AcaoHabilidade(AcaoHabilidade.USAR, i, ""));
            }
        }
        for (int i = 0; i < REINO.length; i++) {
            while (REINO[i].consumeClick()) {
                if (mc.screen == null) Rede.CANAL.sendToServer(new br.com.frxcode.frxworld.rede.AcaoMenu("reino", 0, br.com.frxcode.frxworld.guerra.GuerraReinos.ORDEM, i));
            }
        }
        while (RADAR.consumeClick()) {
            if (mc.screen == null) RadarBatalha.trocar();
        }
        while (DESPERTAR.consumeClick()) {
            if (mc.screen == null && !ClienteHabilidades.classe.isEmpty()) Rede.CANAL.sendToServer(new AcaoHabilidade(AcaoHabilidade.DESPERTAR, 0, ""));
        }
        while (TRANSFORMAR.consumeClick()) {
            if (mc.screen == null) Rede.CANAL.sendToServer(new br.com.frxcode.frxworld.rede.AcaoRaca(br.com.frxcode.frxworld.rede.AcaoRaca.TRANSFORMAR, "", ""));
        }
        for (int i = 0; i < SOMBRAS.length; i++) {
            while (SOMBRAS[i].consumeClick()) {
                if (mc.screen == null && "INVOCADOR".equals(ClienteHabilidades.classe))
                    Rede.CANAL.sendToServer(new br.com.frxcode.frxworld.rede.AcaoSombra(br.com.frxcode.frxworld.rede.AcaoSombra.USAR_ATALHO, i, ""));
            }
        }
        while (ALVO_SOMBRAS.consumeClick()) {
            if (mc.screen == null && "INVOCADOR".equals(ClienteHabilidades.classe))
                Rede.CANAL.sendToServer(new br.com.frxcode.frxworld.rede.AcaoSombra(br.com.frxcode.frxworld.rede.AcaoSombra.MARCAR_ALVO, 0, ""));
        }
        while (PERSONAGENS.consumeClick()) {
            if (mc.screen == null) Rede.CANAL.sendToServer(new br.com.frxcode.frxworld.rede.AcaoMenu("personagens", 0, br.com.frxcode.frxworld.acesso.Personagens.ABRIR, 0));
        }
        while (SITE.consumeClick()) {
            if (mc.screen == null) Rede.CANAL.sendToServer(new br.com.frxcode.frxworld.rede.AcaoMenu("codigosite", 0, 0, 0));
        }
        while (BOLSOS.consumeClick()) {
            if (mc.screen == null) BolsosCliente.abrir();
        }
        while (MENU.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new TelaStatus("STATUS"));
        }
    }

    public static String rotuloDespertar() { return curto(DESPERTAR, 3); }

    /**
     * Nome curto da tecla para caber num botão pequeno. Botão do mouse vira "ME", "MD", "MM" (esquerdo, direito, meio)
     * ou "M4", "M5"...: o nome inteiro ("Botão 4") cortado ficava "Bot" em todos. Tecla sem atribuição vira "—".
     */
    public static String curto(KeyMapping k, int maximo) {
        InputConstants.Key tecla = k.getKey();
        if (tecla == InputConstants.UNKNOWN) return "—";
        if (tecla.getType() == InputConstants.Type.MOUSE) {
            int n = tecla.getValue();
            return n == 0 ? "ME" : n == 1 ? "MD" : n == 2 ? "MM" : "M" + (n + 1);
        }
        String s = k.getTranslatedKeyMessage().getString();
        return s.length() > maximo ? s.substring(0, maximo) : s;
    }

    /** Rótulo curto da tecla atual (ex.: "R"). */
    public static String rotulo(int espaco) {
        return curto(BARRA[espaco], 3);
    }
}
