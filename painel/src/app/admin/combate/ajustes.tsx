"use client";

import { useState, useTransition } from "react";
import { salvarCombate } from "./actions";

type Config = {
  expMonstrosDia: number; expMonstrosNoite: number; expPausaSeg: number;
  invDanoNivelPct: number; invDanoHabPct: number; invGolemPct: number; invMax: number;
  fendaFogoSeg: number; fendaRitualSeg: number; fendaEspectroGolpes: number; fendaChefeVida: number;
  armaduraDesgastePct: number;
};
type Campo = { k: keyof Config; rotulo: string; dica: string; passo?: number; sufixo?: string };

const GRUPOS: { titulo: string; sub: string; campos: Campo[] }[] = [
  { titulo: "Equipamento", sub: "Vale em todo lugar: mundo, dungeons, portais, Torre e reinos.", campos: [
    { k: "armaduraDesgastePct", rotulo: "Desgaste da armadura", dica: "Quanto do desgaste normal cada golpe tira da armadura. O dano dos monstros do FRX é alto e o jogador aguenta muitos golpes; 100 é o desgaste do jogo sem corte.", passo: 5, sufixo: "%" },
  ] },
  { titulo: "Terras Inexploradas", sub: "Quantos monstros o servidor mantém em volta de cada jogador (48 blocos) e em que ritmo repõe.", campos: [
    { k: "expMonstrosDia", rotulo: "Monstros de dia", dica: "Na superfície, com sol. Era 30 até a 3.0.60.", passo: 1, sufixo: "monstros" },
    { k: "expMonstrosNoite", rotulo: "Monstros de noite ou em caverna", dica: "No escuro o lugar continua mais perigoso.", passo: 1, sufixo: "monstros" },
    { k: "expPausaSeg", rotulo: "Intervalo da reposição", dica: "Nasce 1 monstro por jogador a cada tantos segundos, até o alvo.", passo: 1, sufixo: "s" },
  ] },
  { titulo: "Invocações do Invocador", sub: "Vale para Golem, Matilha e as outras habilidades de invocar. As sombras do Exército têm conta própria.", campos: [
    { k: "invDanoNivelPct", rotulo: "Dano por nível do jogador", dica: "Quanto o dano da criatura cresce a cada nível do dono. As habilidades de dano usam 3.", passo: 0.5, sufixo: "%" },
    { k: "invDanoHabPct", rotulo: "Dano por nível da habilidade", dica: "Até o nível 10 da habilidade; depois cresce a pouco mais de um terço disso.", passo: 0.5, sufixo: "%" },
    { k: "invGolemPct", rotulo: "Dano do Golem", dica: "O golem de ferro bate 15 de fábrica, bem acima das outras criaturas. 100 é o dano inteiro.", passo: 5, sufixo: "%" },
    { k: "invMax", rotulo: "Criaturas ao mesmo tempo", dica: "Passou disso, a mais antiga sai. As sombras não contam.", passo: 1, sufixo: "criaturas" },
  ] },
  { titulo: "Fendas (portais de rank)", sub: "Os desafios das câmaras e a vida mínima do chefão.", campos: [
    { k: "fendaFogoSeg", rotulo: "Braseiro aceso por", dica: "Desafio dos braseiros: todos precisam estar acesos ao mesmo tempo.", passo: 1, sufixo: "s" },
    { k: "fendaRitualSeg", rotulo: "Tempo do ritual", dica: "Segundos dentro do círculo do altar. Só conta com alguém dentro.", passo: 5, sufixo: "s" },
    { k: "fendaEspectroGolpes", rotulo: "Golpes no espectro", dica: "Quantos golpes até o Espectro Ladrão largar a chave.", passo: 1, sufixo: "golpes" },
    { k: "fendaChefeVida", rotulo: "Vida mínima do chefão", dica: "Multiplica o piso de vida do chefão de fenda. 1 é o padrão; 2 dobra.", passo: 0.1, sufixo: "×" },
  ] },
];

export function Ajustes({ inicial, padrao }: { inicial: Config; padrao: Config }) {
  const [v, setV] = useState<Config>(inicial);
  const [salvo, setSalvo] = useState(JSON.stringify(inicial));
  const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);
  const [salvando, iniciar] = useTransition();
  const mudou = JSON.stringify(v) !== salvo;

  const salvar = () => iniciar(async () => {
    const r = await salvarCombate(v);
    setMsg({ ok: r.ok, t: r.mensagem });
    if (r.ok) setSalvo(JSON.stringify(v));
  });

  return (
    <section className="mb-10 rounded-xl border border-pedra-700 bg-pedra-900 p-4 md:p-5">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <p className="text-xs text-pedra-500">Mexa com calma: uma mudança por vez e veja o efeito no jogo antes da próxima. O que difere do padrão fica dourado.</p>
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
                  <input type="number" step={c.passo ?? 1} value={v[c.k]} onChange={(e) => setV({ ...v, [c.k]: Number(e.target.value) })}
                    className={`w-24 rounded-md border bg-pedra-950 px-2 py-1 text-right font-mono ${v[c.k] !== padrao[c.k] ? "border-ouro text-ouro" : "border-pedra-700"}`} />
                  <span className="w-16 text-xs text-pedra-500">{c.sufixo}</span>
                </span>
              </label>
            ))}
          </div>
        </div>
      ))}
    </section>
  );
}
