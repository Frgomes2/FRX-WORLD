"use client";

import { useState, useTransition } from "react";
import { salvarGuerraReinos } from "./actions";

type Config = {
  custo: number; tempoObra: number; producao: number; capacidade: number; tempoTreino: number;
  vidaPortao: number; vidaCoracao: number; inimigos: number; premioInvasao: number;
  perdaInvasaoPct: number; autoMinutos: number; autoCastelo: number;
  guerra: "auto" | "aberta" | "fechada"; guerraTeste: boolean;
  guerraCastelo: number; guerraMinutos: number; saquePct: number; escudoHoras: number; escudoPerda: number;
  adormeceDias: number;
  soldoDia: number; pontosMax: number; pontoRenda: number;
  heroiVida: number; heroiAtaque: number; rankNoCastelo: boolean; escudoNovoHoras: number;
};
type Chave = Exclude<keyof Config, "guerra" | "guerraTeste" | "rankNoCastelo">;
type Campo = { k: Chave; rotulo: string; dica: string; passo?: number; sufixo?: string };

const GRUPOS: { titulo: string; sub: string; campos: Campo[] }[] = [
  { titulo: "Economia do reino", sub: "Multiplicadores: 1 é o padrão do jogo, 2 é o dobro, 0,5 é a metade.", campos: [
    { k: "custo", rotulo: "Custo das obras", dica: "Preço de construir e melhorar tudo.", passo: 0.05, sufixo: "×" },
    { k: "tempoObra", rotulo: "Tempo das obras", dica: "Quanto demora cada construção e melhoria.", passo: 0.05, sufixo: "×" },
    { k: "producao", rotulo: "Produção", dica: "Madeira, pedra, comida e minérios por hora.", passo: 0.05, sufixo: "×" },
    { k: "capacidade", rotulo: "Capacidade do Armazém", dica: "Quanto de cada recurso o reino guarda.", passo: 0.05, sufixo: "×" },
    { k: "tempoTreino", rotulo: "Tempo de treino das tropas", dica: "Quanto demora treinar cada soldado.", passo: 0.05, sufixo: "×" },
  ] },
  { titulo: "Invasões de monstros", sub: "A de treino é chamada pelo jogador; a automática vem de segunda a sexta, uma por dia.", campos: [
    { k: "vidaPortao", rotulo: "Vida dos portões", dica: "Resistência dos portões da Muralha.", passo: 0.1, sufixo: "×" },
    { k: "vidaCoracao", rotulo: "Vida do Coração", dica: "Quanto o Castelo aguenta antes de cair.", passo: 0.1, sufixo: "×" },
    { k: "inimigos", rotulo: "Quantidade de saqueadores", dica: "Monstros por onda.", passo: 0.1, sufixo: "×" },
    { k: "premioInvasao", rotulo: "Prêmio do treino", dica: "FRX-Coin por vencer o treino de defesa.", passo: 0.1, sufixo: "×" },
    { k: "perdaInvasaoPct", rotulo: "Perda ao cair", dica: "Parte dos recursos que os monstros levam quando o Coração cai.", passo: 1, sufixo: "%" },
    { k: "autoMinutos", rotulo: "Invasão do dia chega em", dica: "Minutos do dono dentro do reino até a invasão automática.", passo: 1, sufixo: "min" },
    { k: "autoCastelo", rotulo: "Castelo mínimo (automática)", dica: "Abaixo deste nível o reino não recebe a invasão do dia.", passo: 1, sufixo: "nível" },
  ] },
  { titulo: "Guerra entre reinos", sub: "Um reino ataca o outro: o saque é proporcional ao estrago no Coração.", campos: [
    { k: "guerraCastelo", rotulo: "Castelo mínimo para guerrear", dica: "Vale para quem ataca e para quem é atacado.", passo: 1, sufixo: "nível" },
    { k: "guerraMinutos", rotulo: "Teto de tempo da batalha", dica: "Passou disso, a batalha acaba pelo que foi destruído.", passo: 1, sufixo: "min" },
    { k: "saquePct", rotulo: "Saque máximo", dica: "Parte dos recursos levada com o Coração 100% destruído.", passo: 1, sufixo: "%" },
    { k: "escudoHoras", rotulo: "Duração do escudo", dica: "Proteção depois de perder feio. Atacar alguém derruba o próprio escudo.", passo: 1, sufixo: "h" },
    { k: "escudoNovoHoras", rotulo: "Escudo de reino novo", dica: "Horas de proteção de um reino recém-fundado. Atacar alguém derruba o escudo.", passo: 1, sufixo: "h" },
    { k: "escudoPerda", rotulo: "Escudo por saque acumulado", dica: "Somando este tanto de recursos perdidos, o reino ganha escudo mesmo sem ter caído.", passo: 500, sufixo: "recursos" },
    { k: "soldoDia", rotulo: "Soldo das tropas", dica: "FRX-Coin por vaga de tropa ocupada, por dia. Sem FRX-Coin a tropa luta mais fraca.", passo: 0.5, sufixo: "coin/dia" },
  ] },
  { titulo: "Pontos de recurso", sub: "Os hexágonos marrons do mapa: disputados no fim de semana, rendem a semana toda.", campos: [
    { k: "pontosMax", rotulo: "Pontos por reino", dica: "Quantos pontos um reino pode segurar ao mesmo tempo.", passo: 1, sufixo: "pontos" },
    { k: "pontoRenda", rotulo: "Renda dos pontos", dica: "O que cada ponto entrega por hora.", passo: 0.1, sufixo: "×" },
  ] },
  { titulo: "Reino abandonado", sub: "O reino adormece, libera o lugar no mapa e volta inteiro quando o dono abrir o menu.", campos: [
    { k: "adormeceDias", rotulo: "Adormece depois de", dica: "Dias sem o dono entrar no reino nem mexer no menu.", passo: 1, sufixo: "dias" },
  ] },
];

export function Ajustes({ inicial, padrao }: { inicial: Config; padrao: Config }) {
  const [v, setV] = useState<Config>(inicial);
  const [salvo, setSalvo] = useState(JSON.stringify(inicial));
  const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);
  const [salvando, iniciar] = useTransition();
  const mudou = JSON.stringify(v) !== salvo;

  const salvar = () => iniciar(async () => {
    const r = await salvarGuerraReinos(v);
    setMsg({ ok: r.ok, t: r.mensagem });
    if (r.ok) setSalvo(JSON.stringify(v));
  });

  return (
    <section className="mb-10 rounded-xl border border-pedra-700 bg-pedra-900 p-4 md:p-5">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="font-titulo text-xl text-ouro">⚔️ Números do jogo</h2>
          <p className="text-xs text-pedra-500">Mexa com calma: uma mudança por vez e veja o efeito no jogo antes da próxima.</p>
        </div>
        <div className="flex gap-2">
          <button onClick={() => setV(padrao)} className="rounded-md border border-pedra-700 px-3 py-2 text-sm text-pedra-400 hover:border-pedra-500">Voltar ao padrão</button>
          <button onClick={salvar} disabled={!mudou || salvando}
            className="rounded-md border border-ouro px-4 py-2 text-sm text-ouro hover:bg-ouro hover:text-pedra-950 disabled:opacity-40">
            {salvando ? "Salvando…" : mudou ? "Salvar" : "Salvo"}
          </button>
        </div>
      </div>
      {msg && <p className={`mb-3 text-sm ${msg.ok ? "text-green-400" : "text-red-400"}`}>{msg.t}</p>}

      <div className="mb-6 flex flex-wrap items-end gap-6 border-b border-pedra-800 pb-4 text-sm">
        <label><span className="block text-xs text-pedra-500">Janela de guerra</span>
          <select value={v.guerra} onChange={(e) => setV({ ...v, guerra: e.target.value as Config["guerra"] })} className="rounded-md border border-pedra-700 bg-pedra-950 px-2 py-1.5">
            <option value="auto">Sábado e domingo</option>
            <option value="aberta">Aberta todo dia</option>
            <option value="fechada">Fechada</option>
          </select>
        </label>
        <label className="flex items-center gap-2">
          <input type="checkbox" checked={v.guerraTeste} onChange={(e) => setV({ ...v, guerraTeste: e.target.checked })} />
          <span>Guerra de teste <span className="text-xs text-pedra-500">(a batalha acontece, mas ninguém perde nem ganha recursos, e não há escudo)</span></span>
        </label>
      </div>

      <label className="mb-6 flex items-center gap-2 text-sm">
        <input type="checkbox" checked={v.rankNoCastelo} onChange={(e) => setV({ ...v, rankNoCastelo: e.target.checked })} />
        <span>Castelo pede rank da Guilda <span className="text-xs text-pedra-500">(níveis 1–3 rank E, 4–6 D, 7–9 C, 10–12 B, 13–14 A, 15 S; vale o maior rank entre os personagens da conta)</span></span>
      </label>

      {GRUPOS.map((g) => (
        <div key={g.titulo} className="mb-6">
          <h3 className="font-titulo text-lg text-pergaminho">{g.titulo}</h3>
          <p className="mb-2 text-xs text-pedra-500">{g.sub}</p>
          <div className="grid gap-x-8 gap-y-1 md:grid-cols-2">
            {g.campos.map((c) => (
              <label key={c.k} className="flex items-center justify-between gap-3 border-b border-pedra-800 py-2 text-sm" title={c.dica}>
                <span>{c.rotulo}<span className="block text-xs text-pedra-500">{c.dica}</span></span>
                <span className="flex shrink-0 items-center gap-1">
                  <input type="number" step={c.passo ?? 1} value={v[c.k]} onChange={(e) => setV({ ...v, [c.k]: Number(e.target.value) })}
                    className={`w-24 rounded-md border bg-pedra-950 px-2 py-1 text-right font-mono ${v[c.k] !== padrao[c.k] ? "border-ouro text-ouro" : "border-pedra-700"}`} />
                  <span className="w-14 text-xs text-pedra-500">{c.sufixo}</span>
                </span>
              </label>
            ))}
          </div>
        </div>
      ))}
    </section>
  );
}
