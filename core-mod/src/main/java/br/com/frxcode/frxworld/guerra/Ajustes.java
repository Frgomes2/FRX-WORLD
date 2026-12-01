package br.com.frxcode.frxworld.guerra;

/**
 * Números da Guerra dos Reinos que o painel pode mudar (Admin → Guerra dos Reinos), sem mexer no código.
 * Os valores daqui são os padrões; {@code GuerraReinos} troca pelos do painel a cada poucos segundos.
 * Só tipos simples: o {@link Balanco} usa esta classe e precisa compilar sozinho.
 */
public final class Ajustes {
    private Ajustes() {}

    // multiplicadores (1 = como está no Balanco)
    public static double custo = 1, tempoObra = 1, producao = 1, capacidade = 1, tempoTreino = 1;
    public static double vidaPortao = 1, vidaCoracao = 1, inimigos = 1, premioInvasao = 1;
    // invasões de monstros
    public static double perdaInvasao = 0.10;
    public static int autoMinutos = 5, autoCastelo = 3;
    // guerra entre reinos
    /** "auto" (sábado e domingo), "aberta" (qualquer dia) ou "fechada". */
    public static String guerra = "auto";
    /** Guerra de teste: tudo acontece, mas ninguém perde nem ganha recursos. */
    public static boolean guerraTeste = true;
    public static int guerraCastelo = 3, guerraMinutos = 12, escudoHoras = 12;
    public static double saque = 0.15, escudoPerda = 5000;
    /** FRX-Coin que cada vaga de tropa ocupada custa por dia (soldo). Sem FRX-Coin, a tropa luta mais fraca. */
    public static double soldoDia = 30;
    /** Pontos de recurso: quantos um reino segura e o multiplicador do que rendem. */
    public static int pontosMax = 3;
    public static double pontoRenda = 1;
    /** Herói do reino: multiplicadores da vida e do ataque que o nível do Castelo dá. */
    public static double heroiVida = 1, heroiAtaque = 1;
    /** O Castelo só sobe se a conta tiver o rank da Guilda que o nível pede. */
    public static boolean rankNoCastelo = true;
    /** Reino recém-fundado: horas de escudo. */
    public static int escudoNovoHoras = 72;
    // reino adormecido
    public static int adormeceDias = 60;

    static double faixa(double v, double min, double max, double padrao) { return Double.isNaN(v) ? padrao : Math.max(min, Math.min(max, v)); }
}
