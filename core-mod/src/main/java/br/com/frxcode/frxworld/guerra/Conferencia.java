package br.com.frxcode.frxworld.guerra;

import br.com.frxcode.frxworld.guerra.Balanco.Tipo;
import br.com.frxcode.frxworld.guerra.ReinoJogador.Estrutura;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Testes automáticos da Guerra dos Reinos (rodam com os outros, ao ligar o servidor e em /frx teste reino).
 * Só contas e dados: nada aqui mexe no mundo nem nos reinos de verdade.
 * Cada resultado é {passou (Boolean), descrição (String)}.
 */
public final class Conferencia {
    private Conferencia() {}

    private static void conferir(List<Object[]> l, boolean passou, String texto) { l.add(new Object[]{passou, texto}); }

    public static List<Object[]> rodar() {
        List<Object[]> l = new ArrayList<>();
        mapa(l);
        balanco(l);
        ranks(l);
        reino(l);
        placar(l);
        return l;
    }

    private static void mapa(List<Object[]> l) {
        conferir(l, Hex.TODAS.size() == 37 && Hex.REINOS.size() == 20 && Hex.RECURSOS.size() == 17,
                "Mapa: " + Hex.TODAS.size() + " hexágonos, " + Hex.REINOS.size() + " de reino e " + Hex.RECURSOS.size() + " de recurso");
        int errados = 0;
        for (Hex.Casa c : Hex.TODAS) if (Hex.em(c.cx(), c.cz()) != c) errados++;
        conferir(l, errados == 0, "Mapa: o centro de cada hexágono cai no próprio hexágono" + (errados > 0 ? " (" + errados + " errados)" : ""));
    }

    private static void balanco(List<Object[]> l) {
        StringBuilder ruim = new StringBuilder();
        for (Tipo t : Tipo.values()) {
            if (!t.principal) continue;
            for (int n = 2; n <= Balanco.NIVEL_MAX; n++) {
                long antes = 0, agora = 0;
                for (long v : Balanco.custo(t, n - 1, 0)) antes += v;
                for (long v : Balanco.custo(t, n, 0)) agora += v;
                if (n > 2 && agora < antes) ruim.append(t.nome).append(" custo ").append(n).append("; ");
                if (Balanco.tempoMs(t, n) < Balanco.tempoMs(t, n - 1)) ruim.append(t.nome).append(" tempo ").append(n).append("; ");
            }
        }
        conferir(l, ruim.length() == 0, "Balanço: custo e tempo de obra nunca diminuem com o nível" + (ruim.length() > 0 ? " → " + ruim : ""));
        boolean cresce = true;
        for (int n = 2; n <= Balanco.NIVEL_MAX; n++) if (Balanco.capacidade(n) <= Balanco.capacidade(n - 1) || Balanco.producaoHora(Tipo.SERRARIA, n) <= Balanco.producaoHora(Tipo.SERRARIA, n - 1)
                || Balanco.vidaEstrutura(n) <= Balanco.vidaEstrutura(n - 1) || Balanco.vidaCoracao(n) <= Balanco.vidaCoracao(n - 1)) cresce = false;
        conferir(l, cresce, "Balanço: capacidade, produção e vida dos corações crescem com o nível");
        int n = Balanco.Tropa.values().length;
        conferir(l, Balanco.TROPA_VIDA.length == n && Balanco.TROPA_DANO.length == n && Balanco.TROPA_VEL.length == n && Balanco.TROPA_PESO.length == n,
                "Tropas: as tabelas de vida, dano, velocidade e peso têm os " + n + " tipos");
        long custoCastelo2 = 0;
        for (long v : Balanco.custo(Tipo.CASTELO, 2, 0)) custoCastelo2 += v;
        conferir(l, custoCastelo2 > 0 && custoCastelo2 < 100_000, "Balanço: Castelo nível 2 custa " + custoCastelo2 + " no total (com os multiplicadores do painel)");
    }

    private static void ranks(List<Object[]> l) {
        boolean ok = GuerraReinos.rankDoCastelo(1) == 1 && GuerraReinos.rankDoCastelo(3) == 1 && GuerraReinos.rankDoCastelo(4) == 2 && GuerraReinos.rankDoCastelo(9) == 3
                && GuerraReinos.rankDoCastelo(12) == 4 && GuerraReinos.rankDoCastelo(14) == 5 && GuerraReinos.rankDoCastelo(15) == 6;
        for (int n = 2; n <= 15; n++) if (GuerraReinos.rankDoCastelo(n) < GuerraReinos.rankDoCastelo(n - 1)) ok = false;
        conferir(l, ok, "Rank do Castelo: 1–3 E, 4–6 D, 7–9 C, 10–12 B, 13–14 A, 15 S");
        // a classe dos itens é a do próprio jogo (ClassesEquip): aqui só se confere que o reino a usa direito
        Item[] peitorais = {Items.LEATHER_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE};
        Item[] espadas = {Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD};
        StringBuilder classes = new StringBuilder();
        boolean crescente = true;
        for (int i = 0; i < 5; i++) {
            int a = GuerraReinos.rankDoItem(new ItemStack(peitorais[i])), e = GuerraReinos.rankDoItem(new ItemStack(espadas[i]));
            if (a < 0 || e < 0 || (i > 0 && (a < GuerraReinos.rankDoItem(new ItemStack(peitorais[i - 1])) || e < GuerraReinos.rankDoItem(new ItemStack(espadas[i - 1]))))) crescente = false;
            classes.append("FEDCBAS".charAt(Math.max(0, a))).append('/').append("FEDCBAS".charAt(Math.max(0, e))).append(' ');
        }
        conferir(l, crescente, "Classe dos itens: peitoral/espada de couro·madeira, malha·pedra, ferro, diamante e netherite têm classe e ela não cai (" + classes.toString().trim() + ")");
        conferir(l, GuerraReinos.rankDoItem(new ItemStack(Items.STICK)) < 0 && GuerraReinos.rankDoItem(new ItemStack(Items.BREAD)) < 0, "Classe dos itens: o que não é arma nem armadura não tem classe");
        // as tropas nascem com o melhor equipamento que a classe do Castelo aceita, nunca acima dela
        StringBuilder fora = new StringBuilder(), fabrica = new StringBuilder();
        String[] material = {"couro", "malha", "ferro", "diamante", "netherite"};
        int anterior = -1;
        for (int castelo = 1; castelo <= 15; castelo++) {
            int f = GuerraReinos.faixaArmadura(castelo), rank = GuerraReinos.rankDoCastelo(castelo);
            for (Item peca : new Item[]{peitorais[f]}) if (GuerraReinos.rankDoItem(new ItemStack(peca)) > rank) fora.append(castelo).append(' ');
            if (GuerraReinos.rankDoItem(new ItemStack(espadas[GuerraReinos.faixaArma(castelo, espadas)])) > rank) fora.append(castelo).append("(arma) ");
            if (rank != anterior) { fabrica.append("FEDCBAS".charAt(rank)).append(' ').append(material[f]).append(GuerraReinos.encantoDeFabrica(castelo) > 0 ? "+" + GuerraReinos.encantoDeFabrica(castelo) : "").append(" · "); anterior = rank; }
        }
        conferir(l, fora.length() == 0, "Tropas: o equipamento de fábrica cabe na classe do Castelo em todos os níveis (" + fabrica.toString().replaceAll(" · $", "") + ")" + (fora.length() > 0 ? " → falha nos níveis " + fora.toString().trim() : ""));
    }

    private static ReinoJogador exemplo() {
        ReinoJogador r = new ReinoJogador();
        r.dono = UUID.nameUUIDFromBytes("frx-teste-reino".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        r.nome = "Teste"; r.nick = "Teste"; r.casa = 0;
        long agora = System.currentTimeMillis();
        r.criado = agora; r.ultimoAcesso = agora; r.calculado = agora;
        Tipo[] tipos = {Tipo.CASTELO, Tipo.ARMAZEM, Tipo.CASA, Tipo.SERRARIA, Tipo.QUARTEL, Tipo.ACAMPAMENTO, Tipo.TORRE};
        int i = 0;
        for (Tipo t : tipos) { Estrutura e = new Estrutura(); e.id = r.proximoId++; e.tipo = t; e.nivel = 3; e.x = r.cx() + i * 14; e.z = r.cz() + (t == Tipo.CASTELO ? 0 : 30); r.estruturas.add(e); i++; }
        for (int k = 0; k < 4; k++) r.rec[k] = 1000;
        return r;
    }

    private static void reino(List<Object[]> l) {
        ReinoJogador r = exemplo();
        r.tropas[0] = 4; r.tropas[Balanco.Tropa.ENGENHEIRO.ordinal()] = 1;
        r.portoesQuebrados = 5; r.prestigio = 7; r.escudoAte = 123456789L; r.vitorias = 2;
        r.estruturas.get(3).danificada = true;
        net.minecraft.nbt.ListTag pecas = new net.minecraft.nbt.ListTag();
        pecas.add(new ItemStack(Items.IRON_CHESTPLATE).save(new net.minecraft.nbt.CompoundTag()));
        r.arsenal.put("t0_1", pecas);
        ReinoJogador c = ReinoJogador.ler(r.salvar());
        conferir(l, c.tropas[0] == 4 && c.tropas[Balanco.Tropa.ENGENHEIRO.ordinal()] == 1 && c.portoesQuebrados == 5 && c.prestigio == 7 && c.escudoAte == 123456789L && c.vitorias == 2
                        && c.estruturas.size() == r.estruturas.size() && c.estruturas.get(3).danificada && c.arsenal.getList("t0_1", 10).size() == 1,
                "Reino: gravar e ler de novo mantém tropas, portões, prestígio, escudo, estrutura danificada e arsenal");

        // conserto: a obra termina, a estrutura volta a funcionar e NÃO sobe de nível
        ReinoJogador k = exemplo();
        Estrutura serraria = k.estruturas.get(3);
        serraria.danificada = true;
        boolean parada = !serraria.funcionando();
        long agora = System.currentTimeMillis();
        serraria.conserto = true; serraria.obraInicio = agora - 10_000; serraria.obraFim = agora - 1_000;
        k.atualizar(agora);
        conferir(l, parada && !serraria.danificada && !serraria.conserto && serraria.nivel == 3 && !serraria.emObra(), "Reino: estrutura danificada para; o conserto devolve o funcionamento sem subir o nível");

        // melhoria comum sobe um nível
        ReinoJogador m = exemplo();
        Estrutura torre = m.estruturas.get(6);
        torre.obraInicio = agora - 10_000; torre.obraFim = agora - 1_000;
        m.atualizar(agora);
        conferir(l, torre.nivel == 4 && !torre.emObra(), "Reino: obra de melhoria terminada sobe um nível");
        conferir(l, Balanco.forcaAuto(12, 0) == 1 && Balanco.forcaAuto(12, 6) == 2 && Balanco.forcaAuto(12, 60) == Balanco.forcaAuto(12) && Balanco.forcaAuto(1, 60) == 1,
                "Invasão do dia: a força acompanha o exército e nunca passa da força do Castelo");
        // vigias no topo da torre e o cerco (3.0.59)
        conferir(l, GuerraReinos.vigiasDaTorre(torre) == 1, "Torre: nível 4 tem 1 vigia");
        int nivelTorre = torre.nivel;
        torre.nivel = 8; boolean dois = GuerraReinos.vigiasDaTorre(torre) == 2;
        torre.nivel = 12; boolean tres = GuerraReinos.vigiasDaTorre(torre) == 3;
        torre.danificada = true; boolean nenhum = GuerraReinos.vigiasDaTorre(torre) == 0;
        torre.danificada = false; torre.nivel = nivelTorre;
        conferir(l, dois && tres && nenhum, "Torre: 2 vigias até o nível 10, 3 acima, nenhum com a torre danificada");
        conferir(l, Math.abs(GuerraReinos.reforcoTorre(m, torre) - 1.0) < 1e-9, "Torre: sem armadura do dono o coração não muda");
        conferir(l, GuerraReinos.gastarFlecha(m).isEmpty(), "Torre: sem estoque de flechas o tiro sai comum");
        for (int nv = 1; nv <= 15; nv++) conferir(l, Modelos.montar(Balanco.Tipo.TORRE, nv, 0).blocos.get(new net.minecraft.core.BlockPos(0, Modelos.pisoTorre(nv), 0)).getBlock() == net.minecraft.world.level.block.Blocks.LADDER
                && Modelos.montar(Balanco.Tipo.TORRE, nv, 0).blocos.get(new net.minecraft.core.BlockPos(1, Modelos.pisoTorre(nv), 1)) != null, "Torre nível " + nv + ": escada até o piso dos vigias");
        double borda = m.lote() / 2.0;
        conferir(l, Invasao.pontoDeCerco(m, m.cx() + 0.5, m.cz() + 0.5 + borda + 20) && !Invasao.pontoDeCerco(m, m.cx() + 0.5, m.cz() + 0.5 + borda - 5)
                && !Invasao.pontoDeCerco(m, m.cx() + 0.5 + 140, m.cz() + 0.5 + 140), "Cerco: tropas só são soltas na faixa de fora, dentro do hexágono");

        // soldo e comida enfraquecem, nunca apagam
        ReinoJogador s = exemplo();
        s.tropas[0] = 6;
        s.rec[Balanco.COIN] = 0; s.rec[Balanco.COMIDA] = 0;
        s.calculado = agora - 3_600_000L;
        s.atualizar(agora);
        s.atualizar(agora + 60_000);
        conferir(l, s.tropas[0] == 6 && s.semSoldo && s.semComida && Math.abs(s.moral() - 0.42) < 0.001, "Reino: sem FRX-Coin e sem comida a tropa fica com 42% da força e ninguém vai embora");

        // saque: alvo mais fraco rende menos, mais forte rende mais
        conferir(l, Balanco.fatorSaque(8, 8) == 1.0 && Balanco.fatorSaque(8, 3) < 0.3 && Balanco.fatorSaque(3, 8) > 1.0 && Balanco.fatorSaque(15, 1) >= 0.1 && Balanco.fatorSaque(1, 15) <= 1.5,
                "Guerra: o saque cai contra reino mais fraco (" + Balanco.fatorSaque(8, 3) + "×) e sobe contra mais forte (" + Balanco.fatorSaque(3, 8) + "×)");
    }

    private static void placar(List<Object[]> l) {
        Invasao.Estado e = new Invasao.Estado(UUID.randomUUID(), 1, false);
        e.atacante = UUID.randomUUID();
        e.coracaoMax = e.coracao = 1000;
        e.coracoes.put(1, new double[]{200, 200});
        e.coracoes.put(2, new double[]{100, 100});
        e.defInicial = 10;
        e.liderVisto = true;
        boolean zero = Invasao.destruido(e) == 0;
        e.coracao = 0;
        double soCastelo = Invasao.destruido(e);
        e.coracoes.get(1)[0] = 0;   // 200 de 300 da vida das estruturas
        double comEstrutura = Invasao.destruido(e);
        e.defMortos = 5;
        e.liderMorto = true;
        double comTropaELider = Invasao.destruido(e);
        e.coracoes.get(2)[0] = 0; e.defMortos = 10;
        double tudo = Invasao.destruido(e);
        conferir(l, zero && Math.abs(soCastelo - 0.40) < 0.001 && Math.abs(comEstrutura - (0.40 + 0.35 * 200 / 300)) < 0.001 && Math.abs(comTropaELider - (0.40 + 0.35 * 200 / 300 + 0.075 + 0.10)) < 0.001 && Math.abs(tudo - 1) < 0.001,
                "Placar: Castelo 40, estruturas 35, tropas 15 e líder 10 somam certo (" + pct(soCastelo) + ", " + pct(comEstrutura) + ", " + pct(comTropaELider) + ", " + pct(tudo) + ")");
        // dono ausente e reino sem tropa: o que não existe sai da conta
        Invasao.Estado v = new Invasao.Estado(UUID.randomUUID(), 1, false);
        v.atacante = UUID.randomUUID();
        v.coracaoMax = 1000; v.coracao = 0;
        v.coracoes.put(1, new double[]{0, 200});
        conferir(l, Math.abs(Invasao.destruido(v) - 1) < 0.001, "Placar: com o dono ausente e sem tropa defensora, destruir tudo dá 100%");
    }

    private static String pct(double v) { return Math.round(v * 100) + "%"; }
}
