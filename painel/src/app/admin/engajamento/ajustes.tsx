"use client";

import { useState, useTransition } from "react";
import { salvarEngajamento } from "./actions";
import type { ENGAJAMENTO_PADRAO } from "@/lib/config-jogo";

type Config = typeof ENGAJAMENTO_PADRAO;
type Campo = { k: keyof Config; rotulo: string; dica: string; tipo: "num" | "sim" | "texto"; passo?: number; sufixo?: string; exemplo?: string };

const GRUPOS: { titulo: string; sub: string; campos: Campo[] }[] = [
  { titulo: "Volta de quem sumiu", sub: "Presente ao entrar para quem ficou dias sem jogar. Cresce a cada semana fora, até 4 semanas.", campos: [
    { k: "voltaAtivo", rotulo: "Ligado", dica: "Desligado, ninguém recebe o presente. As novidades do site continuam aparecendo.", tipo: "sim" },
    { k: "voltaDias", rotulo: "Dias fora para ganhar", dica: "Quantos dias sem entrar até contar como volta.", tipo: "num", sufixo: "dias" },
    { k: "voltaXpPct", rotulo: "XP por semana fora", dica: "Parte da XP do nível atual do jogador, por semana fora. 50 = meio nível por semana.", tipo: "num", passo: 5, sufixo: "% do nível" },
    { k: "voltaMoedasNivel", rotulo: "Moedas por semana fora", dica: "Cobre por nível do jogador, por semana fora. 30 no nível 35 = 10 ouro e 50 prata por semana.", tipo: "num", passo: 5, sufixo: "cobre/nível" },
    { k: "voltaBencaoMin", rotulo: "Bênção do Retorno: duração", dica: "Tempo com XP a mais depois de voltar. 0 desliga a bênção.", tipo: "num", passo: 10, sufixo: "min" },
    { k: "voltaBencaoPct", rotulo: "Bênção do Retorno: XP a mais", dica: "Quanto a mais de XP durante a bênção.", tipo: "num", passo: 10, sufixo: "%" },
  ] },
  { titulo: "Evento da semana", sub: "Hora fixa em que o servidor inteiro ganha um bônus. O tema gira a cada semana, na ordem da lista.", campos: [
    { k: "eventoAtivo", rotulo: "Ligado", dica: "Desligado, não há evento nem avisos.", tipo: "sim" },
    { k: "eventoHorarios", rotulo: "Dia e hora", dica: "DIA HH:MM, horário de Brasília. Vários separados por vírgula.", tipo: "texto", exemplo: "SAB 20:00" },
    { k: "eventoDuracaoMin", rotulo: "Duração", dica: "Quanto tempo o bônus fica no ar.", tipo: "num", passo: 15, sufixo: "min" },
    { k: "eventoTemas", rotulo: "Temas, em ordem", dica: "xp = XP em dobro; saque = itens dos monstros em dobro; portais = portais de rank 3× mais e sem falhar.", tipo: "texto", exemplo: "xp,saque,portais" },
  ] },
  { titulo: "Desafios de grupo do dia", sub: "Dois desafios que só andam jogando junto. Renovam à meia-noite. Cada um paga uma vez por dia a cada jogador.", campos: [
    { k: "grupoAtivo", rotulo: "Ligado", dica: "Desligado, o /desafios mostra que está desligado e nada conta.", tipo: "sim" },
    { k: "grupoMonstros", rotulo: "Caçada em grupo", dica: "Monstros abatidos com outro jogador a até 48 blocos. Todos que estão perto ganham o ponto.", tipo: "num", passo: 10, sufixo: "monstros" },
    { k: "grupoPortais", rotulo: "Portal em grupo", dica: "Portais de rank fechados com 2 ou mais pessoas no grupo que venceu o chefão.", tipo: "num", sufixo: "portais" },
    { k: "grupoXpPct", rotulo: "XP de cada desafio", dica: "Parte da XP do nível atual do jogador. 100 = um nível inteiro.", tipo: "num", passo: 10, sufixo: "% do nível" },
    { k: "grupoMoedasNivel", rotulo: "Moedas de cada desafio", dica: "Cobre por nível do jogador. 40 no nível 35 = 14 ouro.", tipo: "num", passo: 5, sufixo: "cobre/nível" },
  ] },
  { titulo: "Prêmios das expedições", sub: "Os pontos são os do ranking do site. Os marcos pagam na hora (ou ao entrar); o 1º, 2º e 3º do ranking ganham o pódio quando a expedição fecha.", campos: [
    { k: "expPremiosAtivo", rotulo: "Ligado", dica: "Desligado, as expedições não pagam prêmios por pontos nem de conclusão.", tipo: "sim" },
    { k: "expMarcoPontos", rotulo: "Marco a cada", dica: "De quantos em quantos pontos o jogador ganha um prêmio.", tipo: "num", passo: 50, sufixo: "pontos" },
    { k: "expMarcoMoedas", rotulo: "Moedas por marco", dica: "Cobre por marco. 500 = 5 ouro.", tipo: "num", passo: 50, sufixo: "cobre" },
    { k: "expMarcoXpPct", rotulo: "XP por marco", dica: "Parte da XP do nível atual do jogador. 100 = um nível inteiro.", tipo: "num", passo: 1, sufixo: "% do nível" },
    { k: "expPodioMinPontos", rotulo: "Mínimo para o pódio", dica: "Pontos mínimos para entrar no pódio quando a expedição fecha.", tipo: "num", passo: 50, sufixo: "pontos" },
    { k: "expPodioMoedas1", rotulo: "1º lugar: moedas", dica: "Cobre. 10000 = 100 ouro.", tipo: "num", passo: 500, sufixo: "cobre" },
    { k: "expPodioXpPct1", rotulo: "1º lugar: XP", dica: "Parte da XP do nível atual do jogador.", tipo: "num", passo: 1, sufixo: "% do nível" },
    { k: "expPodioMoedas2", rotulo: "2º lugar: moedas", dica: "Cobre. 6000 = 60 ouro.", tipo: "num", passo: 500, sufixo: "cobre" },
    { k: "expPodioXpPct2", rotulo: "2º lugar: XP", dica: "Parte da XP do nível atual do jogador.", tipo: "num", passo: 1, sufixo: "% do nível" },
    { k: "expPodioMoedas3", rotulo: "3º lugar: moedas", dica: "Cobre. 3000 = 30 ouro.", tipo: "num", passo: 500, sufixo: "cobre" },
    { k: "expPodioXpPct3", rotulo: "3º lugar: XP", dica: "Parte da XP do nível atual do jogador.", tipo: "num", passo: 1, sufixo: "% do nível" },
  ] },
  { titulo: "Abertura da Guerra dos Reinos", sub: "Com data marcada, o jogo mostra a contagem ao entrar e avisa a 24 h, 6 h, 1 h, 10 min e 1 min.", campos: [
    { k: "reinosAbertura", rotulo: "Data e hora", dica: "AAAA-MM-DD HH:MM, horário de Brasília. Vazio = sem data marcada.", tipo: "texto", exemplo: "2026-12-12 20:00" },
    { k: "reinosAbrirSozinho", rotulo: "Abrir sozinho na hora", dica: "Ligado, abre para todos na hora marcada, com anúncio na tela. Desligado, só avisa os admins para usar /frx reinos abrir.", tipo: "sim" },
  ] },
];

export function Ajustes({ inicial, padrao }: { inicial: Config; padrao: Config }) {
  const [v, setV] = useState<Config>(inicial);
  const [salvo, setSalvo] = useState(JSON.stringify(inicial));
  const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);
  const [salvando, iniciar] = useTransition();
  const mudou = JSON.stringify(v) !== salvo;

  const salvar = () => iniciar(async () => {
    const r = await salvarEngajamento(v);
    setMsg({ ok: r.ok, t: r.mensagem });
    if (r.ok) setSalvo(JSON.stringify(v));
  });

  const borda = (k: keyof Config) => (v[k] !== padrao[k] ? "border-ouro text-ouro" : "border-pedra-700");

  return (
    <section className="mb-10 rounded-xl border border-pedra-700 bg-pedra-900 p-4 md:p-5">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <p className="text-xs text-pedra-500">O que difere do padrão fica dourado.</p>
        <div className="flex gap-2">
          <button onClick={() => setV(padrao)} className="rounded-md border border-pedra-700 px-3 py-2 text-sm text-pedra-400 hover:border-pedra-500">Voltar ao padrão</button>
          <button onClick={salvar} disabled={!mudou || salvando}
            className="rounded-md border border-ouro px-4 py-2 text-sm text-ouro hover:bg-ouro hover:text-pedra-950 disabled:opacity-40">
            {salvando ? "Salvando…" : mudou ? "Salvar" : "Salvo"}
          </button>
        </div>
      </div>
      {msg && <p className={`mb-3 text-sm ${msg.ok ? "text-green-400" : "text-red-400"}`}>{msg.t}</p>}

      {GRUPOS.map((g) => (
        <div key={g.titulo} className="mb-6">
          <h3 className="font-titulo text-lg text-pergaminho">{g.titulo}</h3>
          <p className="mb-2 text-xs text-pedra-500">{g.sub}</p>
          <div className="grid gap-x-8 gap-y-1 md:grid-cols-2">
            {g.campos.map((c) => (
              <label key={c.k} className="flex items-center justify-between gap-3 border-b border-pedra-800 py-2 text-sm" title={c.dica}>
                <span>{c.rotulo}<span className="block text-xs text-pedra-500">{c.dica}</span></span>
                <span className="flex shrink-0 items-center gap-1">
                  {c.tipo === "sim" && (
                    <input type="checkbox" checked={Boolean(v[c.k])} onChange={(e) => setV({ ...v, [c.k]: e.target.checked })} className="h-5 w-5 accent-[#d4a63a]" />
                  )}
                  {c.tipo === "texto" && (
                    <input type="text" value={String(v[c.k])} placeholder={c.exemplo} onChange={(e) => setV({ ...v, [c.k]: e.target.value })}
                      className={`w-44 rounded-md border bg-pedra-950 px-2 py-1 font-mono ${borda(c.k)}`} />
                  )}
                  {c.tipo === "num" && (
                    <>
                      <input type="number" step={c.passo ?? 1} value={Number(v[c.k])} onChange={(e) => setV({ ...v, [c.k]: Number(e.target.value) })}
                        className={`w-24 rounded-md border bg-pedra-950 px-2 py-1 text-right font-mono ${borda(c.k)}`} />
                      <span className="w-20 text-xs text-pedra-500">{c.sufixo}</span>
                    </>
                  )}
                </span>
              </label>
            ))}
          </div>
        </div>
      ))}
    </section>
  );
}
