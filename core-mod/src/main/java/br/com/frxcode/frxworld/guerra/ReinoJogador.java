package br.com.frxcode.frxworld.guerra;

import br.com.frxcode.frxworld.guerra.Balanco.Tipo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * O reino de um jogador (um por conta): recursos, estruturas, obras e produção.
 * Toda a conta é feita pelo relógio real, então obras e produção andam com o dono fora do servidor.
 */
public class ReinoJogador {
    public static class Estrutura {
        public int id;
        public Tipo tipo;
        /** 0 = ainda em construção pela primeira vez. */
        public int nivel;
        /** Centro da área ocupada. */
        public int x, z;
        public int aldeoes;
        /** Produção guardada na estrutura, esperando o "Coletar". */
        public double acumulado;
        /** Obra em andamento: quando termina (0 = nenhuma) e quando começou. */
        public long obraFim, obraInicio;
        /** Nível que está desenhado no mundo (-1 = nada, 0 = canteiro de obra). */
        public int visual = -1;
        /** Uso da própria estrutura (Muralha: o raio em que ela está desenhada). */
        public int extra;
        /** Danificada numa guerra: não funciona até o conserto. conserto: a obra em andamento é o conserto (não sobe de nível). */
        public boolean danificada, conserto;

        public boolean emObra() { return obraFim > 0; }
        /** Em obra a estrutura de produção para. Casa, Armazém e Castelo continuam valendo no nível antigo. */
        public boolean funcionando() { return nivel > 0 && !danificada && !(emObra() && (tipo.produz() || tipo == Tipo.POSTO)); }
        public int raio() { return tipo.lado / 2; }
        public boolean contem(int bx, int bz) { return Math.abs(bx - x) <= raio() && Math.abs(bz - z) <= raio(); }

        CompoundTag salvar() {
            CompoundTag t = new CompoundTag();
            t.putInt("id", id); t.putString("tipo", tipo.name()); t.putInt("nivel", nivel); t.putInt("x", x); t.putInt("z", z);
            t.putInt("aldeoes", aldeoes); t.putDouble("acumulado", acumulado); t.putLong("obraFim", obraFim); t.putLong("obraInicio", obraInicio);
            t.putInt("visual", visual); t.putInt("extra", extra);
            if (danificada) t.putBoolean("danificada", true);
            if (conserto) t.putBoolean("conserto", true);
            return t;
        }

        static Estrutura ler(CompoundTag t) {
            Tipo tipo = Tipo.de(t.getString("tipo"));
            if (tipo == null) return null;
            Estrutura e = new Estrutura();
            e.id = t.getInt("id"); e.tipo = tipo; e.nivel = t.getInt("nivel"); e.x = t.getInt("x"); e.z = t.getInt("z");
            e.aldeoes = t.getInt("aldeoes"); e.acumulado = t.getDouble("acumulado"); e.obraFim = t.getLong("obraFim"); e.obraInicio = t.getLong("obraInicio");
            e.visual = t.getInt("visual"); e.extra = t.getInt("extra");
            e.danificada = t.getBoolean("danificada"); e.conserto = t.getBoolean("conserto");
            return e;
        }
    }

    public UUID dono;
    public String nome = "", nick = "";
    /** Cor do estandarte (0 a 15, as cores de tintura). */
    public int cor;
    /** Posição na lista Hex.REINOS. */
    public int casa;
    public long criado, ultimoAcesso, calculado;
    public final double[] rec = new double[4], minerios = new double[4];
    public final List<Estrutura> estruturas = new ArrayList<>();
    public int proximoId = 1;
    /** Tropas prontas (por Balanco.Tropa), a fila de treino e quando o soldado em treino fica pronto (0 = ninguém treinando). */
    public final int[] tropas = new int[Balanco.Tropa.values().length];
    public final List<Integer> fila = new ArrayList<>();
    public long treinoFim;
    /** Conversão de ouro do dia: dia (AAAA-MM-DD) e quantos ouros já foram convertidos nele. */
    public String convDia = "";
    public int convHoje;
    /** Lado do terreno que está marcado no mundo (0 = nenhum). */
    public int loteMarcado;
    public boolean semComida;
    public boolean semSoldo;
    /** Arsenal: armaduras que o dono deu para cada tipo de tropa ("t<tipo>_<peça 0..3>" → item). Sem nada, vale a do Quartel. */
    public CompoundTag arsenal = new CompoundTag();
    /** Força das tropas em combate: cai sem comida e sem soldo. */
    public double moral() { return (semComida ? 0.6 : 1.0) * (semSoldo ? 0.7 : 1.0); }
    /** Conserto de uma estrutura danificada: 20% do preço do nível dela e 10% do tempo da obra (mínimo de 2 minutos). */
    public long[] custoConserto(Estrutura e) {
        long[] base = Balanco.custo(e.tipo, Math.max(1, e.nivel), 0), c = new long[4];
        for (int i = 0; i < 4; i++) c[i] = Math.round(base[i] * 0.2);
        return c;
    }
    public long tempoConserto(Estrutura e) { return Math.max(120_000L, Balanco.tempoMs(e.tipo, Math.max(1, e.nivel)) / 10); }
    /** Invasões de treino do dia que ainda dão prêmio: dia e quantas já foram. */
    public String invDia = "";
    public int invHoje;
    /** Portões derrubados que ainda não foram consertados (bit 0 sul, 1 norte, 2 leste, 3 oeste). */
    public int portoesQuebrados;
    /** Dia da última invasão automática resolvida, e o prestígio ganho defendendo o reino. */
    public String autoDia = "";
    public int prestigio, defesas, quedas;
    /** Guerra entre reinos: ataques vencidos, ataques sofridos e perdidos, ataques segurados, escudo e o que já foi saqueado desde o último escudo. */
    public int vitorias, derrotas, resistiu;
    public long escudoAte;
    public double perdaSaque;

    public int portoesCaidos() { return muralha() == null ? 0 : Integer.bitCount(portoesQuebrados & 15); }
    /** Conserto de todos os portões caídos: 15% do preço do nível da muralha por portão, em madeira e pedra. */
    public long[] custoConserto() {
        Estrutura m = muralha();
        long[] c = new long[4];
        if (m == null || portoesCaidos() == 0) return c;
        long[] base = Balanco.custo(Balanco.Tipo.MURALHA, Math.max(1, m.nivel), 0);
        for (int i = 0; i < 2; i++) c[i] = Math.max(20, Math.round(base[i] * 0.15)) * portoesCaidos();
        return c;
    }

    public Hex.Casa hex() { return Hex.reino(casa); }
    public int cx() { return hex().cx(); }
    public int cz() { return hex().cz(); }

    public Estrutura castelo() { for (Estrutura e : estruturas) if (e.tipo == Tipo.CASTELO) return e; return null; }
    public int nivelCastelo() { Estrutura c = castelo(); return c == null ? 1 : Math.max(1, c.nivel); }
    public int lote() { return Balanco.lote(nivelCastelo()); }
    public Estrutura porId(int id) { for (Estrutura e : estruturas) if (e.id == id) return e; return null; }
    public Estrutura em(int bx, int bz) { for (Estrutura e : estruturas) if (e.contem(bx, bz)) return e; return null; }
    public int quantas(Tipo t) { int n = 0; for (Estrutura e : estruturas) if (e.tipo == t) n++; return n; }

    public boolean noLote(int bx, int bz) { int m = lote() / 2; return Math.abs(bx - cx()) <= m && Math.abs(bz - cz()) <= m; }

    public int construtores() {
        int n = 1;
        for (Estrutura e : estruturas) if (e.tipo == Tipo.CABANA && e.nivel > 0) n++;
        return Math.min(Balanco.CONSTRUTORES_MAX, n);
    }
    public int obras() { int n = 0; for (Estrutura e : estruturas) if (e.emObra()) n++; return n; }
    public int construtoresLivres() { return Math.max(0, construtores() - obras()); }

    public int populacao() { int n = 0; for (Estrutura e : estruturas) if (e.tipo == Tipo.CASA) n += Balanco.moradores(e.nivel); return n; }
    public int alocados() { int n = 0; for (Estrutura e : estruturas) n += e.aldeoes; return n; }
    public long capacidade() { long n = 0; for (Estrutura e : estruturas) if (e.tipo == Tipo.ARMAZEM) n += Balanco.capacidade(e.nivel); return Math.max(500, n); }
    public int nivelPosto() { int n = 0; for (Estrutura e : estruturas) if (e.tipo == Tipo.POSTO && e.funcionando()) n = Math.max(n, e.nivel); return n; }

    public Estrutura muralha() { for (Estrutura e : estruturas) if (e.tipo == Tipo.MURALHA) return e; return null; }
    /** Distância do centro até a muralha (um quadrado em volta de tudo, um pouco para dentro da borda do terreno). */
    public int raioMuralha() { return lote() / 2 - 4; }

    public int nivelQuartel() { int n = 0; for (Estrutura e : estruturas) if (e.tipo == Tipo.QUARTEL) n = Math.max(n, e.nivel); return n; }
    public int quarteis() { int n = 0; for (Estrutura e : estruturas) if (e.tipo == Tipo.QUARTEL && e.nivel > 0) n++; return n; }
    public int vagasTropas() { int n = 0; for (Estrutura e : estruturas) if (e.tipo == Tipo.ACAMPAMENTO) n += Balanco.vagasTropa(e.nivel); return n; }
    /** Vagas ocupadas por tropas prontas. */
    public int espacoTropas() { int n = 0; for (Balanco.Tropa t : Balanco.Tropa.values()) n += tropas[t.ordinal()] * t.espaco; return n; }
    /** Vagas ocupadas contando quem ainda está na fila de treino. */
    public int espacoComFila() { int n = espacoTropas(); for (int i : fila) n += Balanco.Tropa.values()[i].espaco; return n; }
    private long tempoTreino(int tropa) { return Math.max(1000, (long) (Balanco.Tropa.values()[tropa].tempoMs * Ajustes.tempoTreino) / Math.max(1, quarteis())); }

    /** Motivo pelo qual não dá para treinar {@code qtd} soldados do tipo, ou null se dá. */
    public String travaTreino(Balanco.Tropa t, int qtd) {
        if (nivelQuartel() <= 0) return "Construa um Quartel primeiro.";
        if (nivelQuartel() < t.quartel) return "Libera no Quartel nível " + t.quartel + ".";
        if (vagasTropas() <= 0) return "Construa um Acampamento para abrigar as tropas.";
        if (espacoComFila() + t.espaco * qtd > vagasTropas()) return "Falta espaço no Acampamento.";
        if (fila.size() + qtd > Balanco.FILA_MAX) return "A fila de treino está cheia.";
        long[] c = new long[4];
        for (int i = 0; i < 4; i++) c[i] = t.custo[i] * qtd;
        if (!pode(c)) return "Faltam recursos.";
        return null;
    }

    public void treinar(Balanco.Tropa t, int qtd, long agora) {
        for (int k = 0; k < qtd; k++) { pagar(t.custo); fila.add(t.ordinal()); }
        if (treinoFim <= 0 && !fila.isEmpty()) treinoFim = agora + tempoTreino(fila.get(0));
    }

    /** Esvazia a fila de treino e devolve o que foi pago. */
    public int cancelarFila() {
        int n = fila.size();
        for (int i : fila) for (int k = 0; k < 4; k++) rec[k] += Balanco.Tropa.values()[i].custo[k];
        fila.clear();
        treinoFim = 0;
        return n;
    }

    /** Produção por hora da estrutura agora (com os aldeões que ela tem). */
    public double taxa(Estrutura e) {
        if (!e.tipo.produz() || !e.funcionando()) return 0;
        int vagas = Balanco.vagas(e.tipo, e.nivel);
        double parte = vagas <= 0 ? 0 : Math.min(1.0, e.aldeoes / (double) vagas);
        return Balanco.producaoHora(e.tipo, e.nivel) * parte * (semComida && e.tipo != Tipo.FAZENDA ? 0.5 : 1.0);
    }
    public double teto(Estrutura e) { return Balanco.producaoHora(e.tipo, e.nivel) * Balanco.HORAS_ACUMULO; }

    /** Traz o reino até {@code agora}: termina as obras vencidas e soma a produção, na ordem em que as coisas aconteceram. */
    public boolean atualizar(long agora) {
        boolean mudou = false;
        if (calculado <= 0) calculado = agora;
        while (true) {
            Estrutura proxima = null;
            for (Estrutura e : estruturas) if (e.emObra() && e.obraFim <= agora && (proxima == null || e.obraFim < proxima.obraFim)) proxima = e;
            boolean treino = !fila.isEmpty() && treinoFim > 0 && treinoFim <= agora && (proxima == null || treinoFim < proxima.obraFim);
            if (treino) {   // um soldado ficou pronto: entra na tropa e o próximo da fila começa
                produzir(Math.max(calculado, treinoFim));
                tropas[fila.remove(0)]++;
                treinoFim = fila.isEmpty() ? 0 : treinoFim + tempoTreino(fila.get(0));
                continue;
            }
            if (proxima == null) break;
            produzir(Math.max(calculado, proxima.obraFim));
            if (proxima.conserto) { proxima.conserto = false; proxima.danificada = false; proxima.visual = -1; }
            else proxima.nivel++;
            proxima.obraFim = 0; proxima.obraInicio = 0;
            mudou = true;
        }
        if (fila.isEmpty()) treinoFim = 0;
        produzir(agora);
        tirarExcesso();
        return mudou;
    }

    private void produzir(long ate) {
        double horas = (ate - calculado) / 3_600_000.0;
        if (horas <= 0) return;
        calculado = ate;
        double come = (populacao() * Balanco.COMIDA_POR_ALDEAO + espacoTropas() * Balanco.COMIDA_POR_SOLDADO) * horas;
        semComida = rec[Balanco.COMIDA] <= 0;
        rec[Balanco.COMIDA] = Math.max(0, rec[Balanco.COMIDA] - come);
        // soldo: cada vaga de tropa custa FRX-Coin por dia. Sem pagamento a tropa enfraquece, mas ninguém vai embora.
        double soldo = espacoTropas() * Ajustes.soldoDia / 24.0 * horas;
        semSoldo = soldo > 0 && rec[Balanco.COIN] <= 0;
        rec[Balanco.COIN] = Math.max(0, rec[Balanco.COIN] - soldo);
        for (Estrutura e : estruturas) {
            double taxa = taxa(e);
            if (taxa <= 0) continue;
            e.acumulado = Math.min(teto(e), e.acumulado + taxa * horas);
        }
    }

    /** Se a população caiu (não devia, mas por segurança), tira aldeões das estruturas até fechar a conta. */
    private void tirarExcesso() {
        int sobra = alocados() - populacao();
        for (int i = estruturas.size() - 1; i >= 0 && sobra > 0; i--) {
            Estrutura e = estruturas.get(i);
            int tira = Math.min(sobra, e.aldeoes);
            e.aldeoes -= tira; sobra -= tira;
        }
        for (Estrutura e : estruturas) { int v = Balanco.vagas(e.tipo, Math.max(1, e.nivel)); if (e.aldeoes > v) e.aldeoes = v; }
    }

    /** Coleta a produção da estrutura. Devolve quanto entrou no estoque (o que não cabe fica na estrutura). */
    public double coletar(Estrutura e) {
        if (!e.tipo.produz() || e.acumulado < 1) return 0;
        if (e.tipo == Tipo.MINA) {
            double[] mix = Balanco.mistura(e.nivel);
            double total = Math.floor(e.acumulado);
            for (int i = 0; i < 4; i++) minerios[i] += total * mix[i];
            e.acumulado -= total;
            return total;
        }
        int r = e.tipo.recurso();
        double cabe = Math.max(0, capacidade() - rec[r]);
        double leva = Math.min(Math.floor(e.acumulado), Math.floor(cabe));
        rec[r] += leva; e.acumulado -= leva;
        if (r == Balanco.COMIDA && leva > 0) semComida = false;
        return leva;
    }

    public boolean pode(long[] custo) { for (int i = 0; i < 4; i++) if (rec[i] + 1e-6 < custo[i]) return false; return true; }
    public void pagar(long[] custo) { for (int i = 0; i < 4; i++) rec[i] = Math.max(0, rec[i] - custo[i]); }

    /** Motivo pelo qual a estrutura não pode ser melhorada agora, ou null se pode. */
    public String travaMelhoria(Estrutura e) {
        if (!e.tipo.principal) return "Esta estrutura não tem níveis.";
        if (e.nivel <= 0 || e.emObra()) return "Ela já está em obra.";
        if (e.danificada) return "Está danificada: conserte antes de melhorar.";
        if (e.nivel >= Balanco.NIVEL_MAX) return "Já está no nível máximo.";
        if (e.tipo == Tipo.CASTELO) {
            for (Estrutura o : estruturas)
                if (o.tipo.principal && o.tipo != Tipo.CASTELO && o.nivel < e.nivel) return o.tipo.nome + " ainda está no nível " + o.nivel + ". Tudo precisa chegar ao nível " + e.nivel + " antes.";
        } else if (e.nivel >= nivelCastelo()) return "Melhore o Castelo primeiro (nível " + nivelCastelo() + ").";
        if (construtoresLivres() <= 0) return "Todos os construtores estão ocupados.";
        if (!pode(Balanco.custo(e.tipo, e.nivel + 1, 0))) return "Faltam recursos.";
        return null;
    }

    /** Motivo pelo qual não dá para comprar mais uma estrutura do tipo, ou null se dá. */
    public String travaCompra(Tipo t) {
        if (t == Tipo.CASTELO) return "O reino já tem um Castelo.";
        if (nivelCastelo() < t.casteloMinimo) return "Libera no Castelo nível " + t.casteloMinimo + ".";
        if (quantas(t) >= Balanco.limite(t, nivelCastelo())) return t == Tipo.CABANA ? "O reino já tem o máximo de construtores." : "Limite deste nível de Castelo atingido.";
        if (construtoresLivres() <= 0) return "Todos os construtores estão ocupados.";
        if (!pode(Balanco.custo(t, 1, quantas(t)))) return "Faltam recursos.";
        if (t == Tipo.MURALHA) for (Estrutura e : estruturas)
            if (Math.abs(e.x - cx()) + e.raio() > raioMuralha() - 3 || Math.abs(e.z - cz()) + e.raio() > raioMuralha() - 3) return e.tipo.nome + " está no caminho da muralha. Mude de lugar, mais para dentro.";
        return null;
    }

    /** Motivo pelo qual a área (centro x, z) não serve para o tipo, ou null se serve. */
    public String travaLugar(Tipo t, int x, int z) { return travaLugar(t, x, z, 0); }

    /** ignorar: id de uma estrutura que não conta (a própria, quando ela está mudando de lugar). */
    public String travaLugar(Tipo t, int x, int z, int ignorar) {
        int r = t.lado / 2, m = lote() / 2 - 2;
        if (Math.abs(x - cx()) + r > m || Math.abs(z - cz()) + r > m) return "Fica fora do seu terreno.";
        if (muralha() != null && (Math.abs(x - cx()) + r > raioMuralha() - 3 || Math.abs(z - cz()) + r > raioMuralha() - 3)) return "Fica em cima da muralha. Construa mais para dentro.";
        for (Estrutura e : estruturas)
            if (e.id != ignorar && Math.abs(e.x - x) <= e.raio() + r + 2 && Math.abs(e.z - z) <= e.raio() + r + 2) return "Muito perto de " + e.tipo.nome + ".";
        return null;
    }

    public Estrutura nova(Tipo t, int x, int z, long agora) {
        Estrutura e = new Estrutura();
        e.id = proximoId++; e.tipo = t; e.x = x; e.z = z; e.nivel = 0;
        e.obraInicio = agora; e.obraFim = agora + Math.max(1000, Balanco.tempoMs(t, 1));
        estruturas.add(e);
        return e;
    }

    public CompoundTag salvar() {
        CompoundTag t = new CompoundTag();
        t.putUUID("dono", dono); t.putString("nome", nome); t.putString("nick", nick); t.putInt("cor", cor); t.putInt("casa", casa);
        t.putLong("criado", criado); t.putLong("ultimoAcesso", ultimoAcesso); t.putLong("calculado", calculado);
        for (int i = 0; i < 4; i++) { t.putDouble("rec" + i, rec[i]); t.putDouble("min" + i, minerios[i]); }
        ListTag l = new ListTag();
        for (Estrutura e : estruturas) l.add(e.salvar());
        t.put("estruturas", l);
        t.putInt("proximoId", proximoId); t.putString("convDia", convDia); t.putInt("convHoje", convHoje); t.putInt("loteMarcado", loteMarcado);
        t.putBoolean("semComida", semComida); t.putBoolean("semSoldo", semSoldo);
        t.put("arsenal", arsenal.copy());
        t.putIntArray("tropas", tropas);
        t.putIntArray("fila", fila.stream().mapToInt(Integer::intValue).toArray());
        t.putLong("treinoFim", treinoFim);
        t.putString("invDia", invDia); t.putInt("invHoje", invHoje);
        t.putInt("portoesQuebrados", portoesQuebrados); t.putString("autoDia", autoDia);
        t.putInt("prestigio", prestigio); t.putInt("defesas", defesas); t.putInt("quedas", quedas);
        t.putInt("vitorias", vitorias); t.putInt("derrotas", derrotas); t.putInt("resistiu", resistiu);
        t.putLong("escudoAte", escudoAte); t.putDouble("perdaSaque", perdaSaque);
        return t;
    }

    public static ReinoJogador ler(CompoundTag t) {
        ReinoJogador r = new ReinoJogador();
        r.dono = t.getUUID("dono"); r.nome = t.getString("nome"); r.nick = t.getString("nick"); r.cor = t.getInt("cor"); r.casa = t.getInt("casa");
        r.criado = t.getLong("criado"); r.ultimoAcesso = t.getLong("ultimoAcesso"); r.calculado = t.getLong("calculado");
        for (int i = 0; i < 4; i++) { r.rec[i] = t.getDouble("rec" + i); r.minerios[i] = t.getDouble("min" + i); }
        for (Tag e : t.getList("estruturas", Tag.TAG_COMPOUND)) { Estrutura es = Estrutura.ler((CompoundTag) e); if (es != null) r.estruturas.add(es); }
        r.proximoId = Math.max(1, t.getInt("proximoId")); r.convDia = t.getString("convDia"); r.convHoje = t.getInt("convHoje"); r.loteMarcado = t.getInt("loteMarcado");
        r.semComida = t.getBoolean("semComida"); r.semSoldo = t.getBoolean("semSoldo");
        r.arsenal = t.getCompound("arsenal").copy();
        int[] tr = t.getIntArray("tropas");
        for (int i = 0; i < tr.length && i < r.tropas.length; i++) r.tropas[i] = Math.max(0, tr[i]);
        for (int i : t.getIntArray("fila")) if (i >= 0 && i < r.tropas.length) r.fila.add(i);
        r.treinoFim = t.getLong("treinoFim");
        r.invDia = t.getString("invDia"); r.invHoje = t.getInt("invHoje");
        r.portoesQuebrados = t.getInt("portoesQuebrados"); r.autoDia = t.getString("autoDia");
        r.prestigio = t.getInt("prestigio"); r.defesas = t.getInt("defesas"); r.quedas = t.getInt("quedas");
        r.vitorias = t.getInt("vitorias"); r.derrotas = t.getInt("derrotas"); r.resistiu = t.getInt("resistiu");
        r.escudoAte = t.getLong("escudoAte"); r.perdaSaque = t.getDouble("perdaSaque");
        return r;
    }
}
