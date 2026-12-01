package br.com.frxcode.frxworld.guerra;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Mapa da Terra dos Reinos: 37 hexágonos (o centro e três anéis). 20 são de reino e 17 são de recurso/neutros.
 * Coordenadas axiais (q, r); o centro de cada hexágono fica a PASSO blocos dos vizinhos.
 */
public final class Hex {
    public static final int PASSO = 400, RAIO = 3;
    private static final double RAIZ3_2 = 0.8660254037844386;

    /** Um hexágono do mapa. indice: posição na ordem de ocupação (reinos) ou na lista de recursos. */
    public record Casa(int q, int r, boolean reino, int indice) {
        public int cx() { return (int) Math.round(PASSO * (q + r / 2.0)); }
        public int cz() { return (int) Math.round(PASSO * RAIZ3_2 * r); }
        public int anel() { return Math.max(Math.abs(q), Math.max(Math.abs(r), Math.abs(q + r))); }
    }

    public static final List<Casa> TODAS = new ArrayList<>(), REINOS = new ArrayList<>(), RECURSOS = new ArrayList<>();

    static {
        List<int[]> bruto = new ArrayList<>();
        for (int q = -RAIO; q <= RAIO; q++)
            for (int r = -RAIO; r <= RAIO; r++)
                if (Math.max(Math.abs(q), Math.max(Math.abs(r), Math.abs(q + r))) <= RAIO) bruto.add(new int[]{q, r});
        // do centro para fora; no mesmo anel, em volta do centro
        bruto.sort(Comparator.<int[]>comparingInt(c -> Math.max(Math.abs(c[0]), Math.max(Math.abs(c[1]), Math.abs(c[0] + c[1]))))
                .thenComparingDouble(c -> Math.atan2(RAIZ3_2 * c[1], c[0] + c[1] / 2.0)));
        for (int[] c : bruto) {
            boolean recurso = Math.floorMod(c[0] - c[1], 3) == 0 || extraRecurso(c[0], c[1]);
            Casa casa = new Casa(c[0], c[1], !recurso, recurso ? RECURSOS.size() : REINOS.size());
            TODAS.add(casa);
            (recurso ? RECURSOS : REINOS).add(casa);
        }
    }

    /** Quatro hexágonos do anel de fora que também são de recurso (fecha a conta em 20 reinos e 17 recursos). */
    private static boolean extraRecurso(int q, int r) {
        return (q == 2 && r == 1) || (q == -2 && r == -1) || (q == 1 && r == -3) || (q == -1 && r == 3);
    }

    private Hex() {}

    public static Casa reino(int indice) { return indice >= 0 && indice < REINOS.size() ? REINOS.get(indice) : null; }

    /** O hexágono que contém o ponto (x, z), ou null fora do mapa. */
    public static Casa em(double x, double z) {
        double rf = z / (PASSO * RAIZ3_2), qf = x / PASSO - rf / 2.0, sf = -qf - rf;
        long q = Math.round(qf), r = Math.round(rf), s = Math.round(sf);
        double dq = Math.abs(q - qf), dr = Math.abs(r - rf), ds = Math.abs(s - sf);
        if (dq > dr && dq > ds) q = -r - s; else if (dr > ds) r = -q - s;
        for (Casa c : TODAS) if (c.q == q && c.r == r) return c;
        return null;
    }
}
