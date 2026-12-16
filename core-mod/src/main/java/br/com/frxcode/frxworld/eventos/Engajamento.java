package br.com.frxcode.frxworld.eventos;

import br.com.frxcode.frxworld.progressao.ConfigJogo;
import com.google.gson.JsonObject;

import java.time.ZoneId;

/**
 * Números do painel (Admin → Volta e eventos, seção "engajamento") para a recompensa de volta, o evento da semana,
 * os desafios de grupo e a abertura marcada da Guerra dos Reinos. Sem a chave, vale o padrão do código.
 */
public final class Engajamento {
    private Engajamento() {}

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private static JsonObject cfg() { return ConfigJogo.secaoCrua("engajamento"); }

    public static double num(String k, double padrao, double min, double max) {
        double v = padrao;
        try { JsonObject o = cfg(); if (o != null && o.has(k)) v = o.get(k).getAsDouble(); } catch (Exception ignorado) { }
        return Math.max(min, Math.min(max, v));
    }

    public static boolean sim(String k, boolean padrao) {
        try { JsonObject o = cfg(); if (o != null && o.has(k)) return o.get(k).getAsBoolean(); } catch (Exception ignorado) { }
        return padrao;
    }

    public static String texto(String k, String padrao) {
        try { JsonObject o = cfg(); if (o != null && o.has(k) && !o.get(k).isJsonNull()) return o.get(k).getAsString().trim(); } catch (Exception ignorado) { }
        return padrao;
    }
}
