package br.com.frxcode.frxworld.guerra;

/**
 * Números da Guerra dos Reinos (Fatia 1): estruturas, custos, tempos de obra, produção e limites.
 * Tudo aqui é proposta inicial para ajustar jogando.
 */
public final class Balanco {
    public static final int MADEIRA = 0, PEDRA = 1, COMIDA = 2, COIN = 3;
    public static final String[] RECURSO = {"Madeira", "Pedra", "Comida", "FRX-Coin"};
    public static final int CARVAO = 0, FERRO = 1, OURO = 2, DIAMANTE = 3;
    public static final String[] MINERIO = {"Carvão", "Ferro", "Ouro", "Diamante"};
    public static final int[] PRECO_MINERIO = {2, 5, 10, 40};
    public static final int NIVEL_MAX = 15, CONSTRUTORES_MAX = 4;
    /** Conversão do mundo principal: 1 ouro = 100 FRX-Coin, até 5 ouros por dia. Só de ida. */
    public static final int COIN_POR_OURO = 100, OURO_POR_DIA = 5;
    public static final double[] INICIAL = {300, 200, 200, 100};
    /** Horas de produção que uma estrutura guarda antes de ficar "Cheio!". */
    public static final double HORAS_ACUMULO = 8;

    public enum Tipo {
        CASTELO("Castelo", 21, true, 1, "O centro do reino. O nível dele é o nível do reino."),
        ARMAZEM("Armazém", 9, true, 1, "Guarda madeira, pedra e comida. Quanto maior, mais cabe."),
        CASA("Casa", 7, true, 1, "Cada casa abriga aldeões para trabalhar."),
        SERRARIA("Serraria", 9, true, 1, "Produz madeira."),
        PEDREIRA("Pedreira", 9, true, 1, "Produz pedra."),
        FAZENDA("Fazenda", 11, true, 1, "Produz comida para os aldeões."),
        MINA("Mina", 9, true, 2, "Produz minérios para vender."),
        POSTO("Posto de Venda", 7, true, 2, "Troca minérios por FRX-Coin."),
        CABANA("Cabana do Construtor", 5, false, 1, "Cada cabana dá mais um construtor (máximo de 4)."),
        QUARTEL("Quartel", 11, true, 3, "Treina soldados. O nível libera tropas novas e deixa todas mais fortes."),
        ACAMPAMENTO("Acampamento", 11, true, 3, "Abriga as tropas. Quanto maior, mais soldados o reino mantém."),
        TORRE("Torre de Arqueiros", 5, true, 3, "Atira sozinha em quem invade. O nível aumenta o alcance e o dano."),
        MURALHA("Muralha", 1, true, 3, "Cerca o reino inteiro, com um portão de cada lado. Fecha sozinha quando há invasão.");

        public final String nome, descricao;
        /** Lado da área que a estrutura ocupa (igual em todos os níveis). */
        public final int lado;
        /** Estrutura principal: tem níveis e precisa acompanhar o Castelo. */
        public final boolean principal;
        public final int casteloMinimo;

        Tipo(String nome, int lado, boolean principal, int casteloMinimo, String descricao) {
            this.nome = nome; this.lado = lado; this.principal = principal; this.casteloMinimo = casteloMinimo; this.descricao = descricao;
        }

        public boolean produz() { return this == SERRARIA || this == PEDREIRA || this == FAZENDA || this == MINA; }
        public int recurso() { return this == SERRARIA ? MADEIRA : this == PEDREIRA ? PEDRA : this == FAZENDA ? COMIDA : -1; }
        public static Tipo de(String s) { try { return valueOf(s); } catch (Exception e) { return null; } }
    }

    private Balanco() {}

    /** Quantas estruturas do tipo o reino pode ter com o Castelo neste nível. */
    public static int limite(Tipo t, int castelo) {
        return switch (t) {
            case CASTELO -> 1;
            case CASA -> castelo < 3 ? 2 : Math.min(8, 3 + castelo / 2);   // acompanha as vagas de trabalho: sem isto faltava aldeão nos níveis 1, 3, 4, 6 e 7
            case SERRARIA, PEDREIRA, FAZENDA -> castelo < 3 ? 1 : castelo < 6 ? 2 : castelo < 10 ? 3 : 4;
            case ARMAZEM -> castelo < 5 ? 1 : castelo < 10 ? 2 : 3;
            case MINA -> castelo < 2 ? 0 : castelo < 7 ? 1 : 2;
            case POSTO -> castelo < 2 ? 0 : 1;
            case CABANA -> CONSTRUTORES_MAX - 1;
            case QUARTEL -> castelo < 3 ? 0 : castelo < 9 ? 1 : 2;
            case ACAMPAMENTO -> castelo < 3 ? 0 : castelo < 6 ? 1 : castelo < 10 ? 2 : castelo < 13 ? 3 : 4;
            case TORRE -> castelo < 3 ? 0 : castelo < 6 ? 2 : castelo < 9 ? 4 : castelo < 12 ? 6 : 8;
            case MURALHA -> castelo < 3 ? 0 : 1;
        };
    }

    private static final double[][] BASE = {
            // madeira, pedra, comida, coin  (custo de construir no nível 1)
            {300, 300, 100, 50},   // CASTELO (base da melhoria)
            {80, 40, 0, 0},        // ARMAZEM
            {50, 0, 0, 0},         // CASA
            {40, 0, 0, 0},         // SERRARIA
            {60, 0, 0, 0},         // PEDREIRA
            {50, 0, 0, 0},         // FAZENDA
            {150, 150, 0, 0},      // MINA
            {200, 100, 0, 0},      // POSTO
            {0, 0, 0, 0},          // CABANA (só FRX-Coin, pelo número de construtores)
            {200, 150, 0, 0},      // QUARTEL
            {150, 50, 0, 0},       // ACAMPAMENTO
            {80, 120, 0, 0},       // TORRE
            {100, 400, 0, 0},      // MURALHA
    };
    private static final long[] COIN_CABANA = {500, 2000, 6000};
    /** Parte do custo de madeira + pedra de uma obra que também é cobrada em FRX-Coin (do nível 3) e em comida (do nível 2). */
    public static final double COIN_NA_OBRA = 0.6, COMIDA_NA_OBRA = 0.3;
    /** Quantos soldados de um reino lutam ao mesmo tempo numa batalha: cresce com o Castelo (25 no 3, 46 no 10, 60 no 15). */
    public static int maxSoldados(int castelo) { return Math.min(60, 16 + 3 * Math.max(1, castelo)); }

    /** Custo para construir (nivel 1) ou melhorar até {@code nivel}. jaTem: quantas do tipo o reino já tem (só a Cabana usa). */
    public static long[] custo(Tipo t, int nivel, int jaTem) {
        long[] c = new long[4];
        if (t == Tipo.CABANA) { c[COIN] = COIN_CABANA[Math.max(0, Math.min(COIN_CABANA.length - 1, jaTem))]; return c; }
        double[] b = BASE[t.ordinal()];
        double fator = t == Tipo.CASTELO ? Math.pow(nivel - 1, 2.6) : Math.pow(nivel, 2.4);
        fator *= Ajustes.custo;
        for (int i = 0; i < 3; i++) c[i] = arredondar(b[i] * fator);
        if (t == Tipo.CASTELO) c[COIN] = arredondar(b[COIN] * fator);
        else if (nivel >= 3) c[COIN] = arredondar((b[MADEIRA] + b[PEDRA]) * COIN_NA_OBRA * fator);   // do nível 3 em diante, a obra também custa FRX-Coin
        if (t != Tipo.CASTELO && nivel >= 2) c[COMIDA] = arredondar((b[MADEIRA] + b[PEDRA]) * COMIDA_NA_OBRA * fator);   // e comida para os trabalhadores, do nível 2 em diante
        return c;
    }

    private static long arredondar(double v) {
        if (v < 100) return Math.round(v / 5) * 5;
        if (v < 1000) return Math.round(v / 10) * 10;
        if (v < 10000) return Math.round(v / 50) * 50;
        return Math.round(v / 500) * 500;
    }

    private static final int[] MINUTOS_NIVEL1 = {0, 3, 2, 2, 3, 2, 10, 10, 30, 15, 10, 8, 20};

    /** Tempo da obra em milissegundos. O nível 1 leva minutos; cada nível seguinte demora mais (0,8 h × (nível − 1)²). */
    public static long tempoMs(Tipo t, int nivel) {
        if (nivel <= 1) return (long) (MINUTOS_NIVEL1[t.ordinal()] * 60_000L * Ajustes.tempoObra);
        double horas = 0.8 * (nivel - 1) * (nivel - 1);
        if (t == Tipo.CASTELO) horas *= 2;
        else if (t == Tipo.CASA) horas *= 0.7;
        return (long) (horas * 3_600_000L * Ajustes.tempoObra);
    }

    /** Produção por hora com todos os postos de trabalho ocupados. Mina: unidades de minério. */
    public static double producaoHora(Tipo t, int nivel) {
        if (nivel <= 0) return 0;
        return Ajustes.producao * switch (t) {
            case SERRARIA, PEDREIRA -> 40 * Math.pow(nivel, 1.4);
            case FAZENDA -> 45 * Math.pow(nivel, 1.4);
            case MINA -> 20 * Math.pow(nivel, 1.3);
            default -> 0;
        };
    }

    /** Postos de trabalho de uma estrutura de produção. */
    public static int vagas(Tipo t, int nivel) { return t.produz() && nivel > 0 ? 2 + nivel / 3 : 0; }

    /** Aldeões que uma Casa abriga. */
    public static int moradores(int nivel) { return nivel <= 0 ? 0 : 2 + nivel; }

    /** Quanto de cada recurso (madeira, pedra, comida) um Armazém guarda. */
    public static long capacidade(int nivel) { return nivel <= 0 ? 0 : arredondar(1500 * Math.pow(nivel, 2.5) * Ajustes.capacidade); }

    /** Tropas (Fatia 2). espaco: vagas que ocupa no Acampamento; quartel: nível do Quartel que libera. Custo: madeira, pedra, comida, FRX-Coin. */
    public enum Tropa {
        GUERREIRO("Guerreiro", 1, 1, new long[]{0, 0, 30, 10}, 120, "Linha de frente: segura o inimigo."),
        ARQUEIRO("Arqueiro", 1, 2, new long[]{20, 0, 25, 15}, 180, "Ataca de longe. Frágil de perto."),
        CAVALEIRO("Cavaleiro", 2, 4, new long[]{0, 0, 60, 40}, 360, "Rápido e forte. Ocupa duas vagas."),
        DRUIDA("Druida", 1, 6, new long[]{20, 0, 40, 25}, 240, "Cura os aliados por perto. Fraco de perto."),
        MAGO("Mago", 2, 8, new long[]{0, 0, 50, 60}, 420, "Ataca de longe e fere quem está junto do alvo."),
        ASSASSINO("Assassino", 1, 10, new long[]{0, 0, 40, 50}, 300, "Rápido e mortal, mas frágil."),
        ENGENHEIRO("Engenheiro", 2, 12, new long[]{60, 60, 40, 40}, 480, "Derruba portões e fere o Coração bem mais rápido.");

        public final String nome, descricao;
        public final int espaco, quartel;
        public final long[] custo;
        public final long tempoMs;

        Tropa(String nome, int espaco, int quartel, long[] custo, int segundos, String descricao) {
            this.nome = nome; this.espaco = espaco; this.quartel = quartel; this.custo = custo; this.tempoMs = segundos * 1000L; this.descricao = descricao;
        }
    }

    /** Por tipo de tropa (na ordem do enum): vida, dano e velocidade em relação ao Guerreiro; e o peso na disputa dos pontos de recurso. */
    public static final double[] TROPA_VIDA = {1.0, 0.8, 1.6, 0.8, 0.7, 0.6, 1.0}, TROPA_DANO = {1.0, 1.0, 1.4, 0.5, 1.6, 1.8, 0.6},
            TROPA_VEL = {1.0, 1.0, 1.3, 1.0, 1.0, 1.4, 1.0}, TROPA_PESO = {1.0, 1.1, 2.4, 0.9, 2.2, 1.5, 1.6};

    // ---- defesa e invasões (Fatia 2, parte 2)
    public static double alcanceTorre(int nivel) { return 14 + nivel; }
    public static double danoTorre(int nivel) { return 3 + 1.5 * nivel; }
    /** Invasão automática (segunda a sexta, uma por dia): minutos dentro do reino até ela chegar, Castelo mínimo e força. */
    public static int forcaAuto(int castelo) { return Math.max(1, Math.min(5, 1 + (castelo - 1) / 3)); }
    /**
     * Força da invasão do dia levando em conta o exército: a do Castelo é o teto, e cada 6 vagas de tropa ocupadas liberam
     * um ponto. Reino grande com o Acampamento vazio recebe a invasão mais fraca (e ganha menos prestígio por vencê-la),
     * em vez de uma que o dono sozinho não tem como segurar.
     */
    public static int forcaAuto(int castelo, int vagasOcupadas) { return Math.max(1, Math.min(forcaAuto(castelo), 1 + Math.max(0, vagasOcupadas) / 6)); }

    public static double vidaPortao(int nivel) { return (600 + 300.0 * nivel) * Ajustes.vidaPortao; }
    /**
     * Quanto do saque vale o alvo, pela diferença de Castelo: atacar reino mais fraco rende 20% a menos por nível de
     * diferença (mínimo de 10%); atacar mais forte rende 10% a mais por nível (máximo de 150%).
     */
    public static double fatorSaque(int casteloAtacante, int casteloDefensor) {
        int dif = casteloDefensor - casteloAtacante;
        double f = dif >= 0 ? Math.min(1.5, 1 + 0.1 * dif) : Math.max(0.1, 1 + 0.2 * dif);
        return Math.round(f * 100) / 100.0;
    }

    /** Coração de uma estrutura comum, na guerra entre reinos. */
    public static double vidaEstrutura(int nivel) { return (80 + 50.0 * Math.max(1, nivel)) * Ajustes.vidaCoracao; }
    public static double vidaCoracao(int castelo) { return (300 + 150.0 * castelo) * Ajustes.vidaCoracao; }
    public static final int ONDAS = 3, INVASOES_COM_PREMIO = 2;
    public static int inimigosPorOnda(int castelo, int forca) { return Math.max(1, (int) Math.round((3 + castelo + 2 * forca) * Ajustes.inimigos)); }
    public static long premioInvasao(int castelo, int forca) { return Math.round(40L * castelo * forca * Ajustes.premioInvasao); }
    /** Parte dos recursos que os saqueadores levam quando o Coração cai. */
    public static double perdaInvasao() { return Ajustes.perdaInvasao; }

    /** Vagas de tropa de um Acampamento. */
    public static int vagasTropa(int nivel) { return nivel <= 0 ? 0 : 4 + 2 * nivel; }

    /** Comida que cada vaga de tropa ocupada come por hora. */
    public static final double COMIDA_POR_SOLDADO = 2.0;
    public static final int FILA_MAX = 20;

    /** Comida que cada aldeão come por hora. */
    public static final double COMIDA_POR_ALDEAO = 1.0;

    /** Parte de cada minério na produção da Mina, pelo nível dela (soma 1). */
    public static double[] mistura(int nivelMina) {
        double ouro = nivelMina >= 3 ? 0.08 : 0, dia = nivelMina >= 6 ? 0.02 : 0, ferro = 0.30;
        return new double[]{1 - ferro - ouro - dia, ferro, ouro, dia};
    }

    /** Bônus de preço do Posto de Venda: +2% por nível acima do 1. */
    public static double bonusPosto(int nivel) { return 1 + 0.02 * Math.max(0, nivel - 1); }

    /** Lado do terreno do reino: 150 no Castelo 1 até 248 no 15. */
    public static int lote(int castelo) { return 150 + (Math.max(1, castelo) - 1) * 7; }

    public static String tempo(long ms) {
        long s = Math.max(0, ms / 1000);
        long d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "min";
        if (m > 0) return m + "min";
        return s + "s";
    }

    public static String numero(double v) {
        long n = (long) Math.floor(v);
        if (n >= 1_000_000) return String.format(java.util.Locale.ROOT, "%.1fM", n / 1_000_000.0);
        if (n >= 10_000) return String.format(java.util.Locale.ROOT, "%.1fk", n / 1000.0);
        return String.valueOf(n);
    }
}
