"use client";

import { useState, useTransition } from "react";
import { Moedas } from "@/components/itens";
import { salvarFeiticeiro } from "./actions";

export type ConfigFeiticeiro = {
  ativo: boolean; moedasPorNivel: number; expoente: number; multComum: number; multIncomum: number; multRaro: number; multMuitoRaro: number;
  multTesouro: number; xpBase: number; xpPorNivel: number; xpMax: number; limiteDiario: number; precos: Record<string, number>;
};

const campo = "w-24 rounded-md border border-pedra-700 bg-pedra-950 px-2 py-1 text-right font-mono text-sm outline-none focus:border-ouro";

function Campo({ rotulo, ajuda, valor, onChange, passo = 1, sufixo }: {
  rotulo: string; ajuda?: string; valor: number; onChange: (v: number) => void; passo?: number; sufixo?: string;
}) {
  return (
    <label className="flex items-center justify-between gap-3 border-b border-pedra-800 py-2 text-sm">
      <span className="min-w-0 flex-1">
        <span className="block">{rotulo}</span>
        {ajuda && <span className="block text-xs text-pedra-500">{ajuda}</span>}
      </span>
      <span className="flex shrink-0 items-center gap-1">
        <input type="number" step={passo} value={valor} onChange={(e) => onChange(Number(e.target.value) || 0)} className={campo} />
        {sufixo && <span className="w-12 text-xs text-pedra-500">{sufixo}</span>}
      </span>
    </label>
  );
}

/** Exemplos com o peso da raridade de cada um (o mesmo cálculo do servidor). */
const EXEMPLOS: { nome: string; nivel: number; peso: (c: ConfigFeiticeiro) => number }[] = [
  { nome: "Afiação V", nivel: 5, peso: (c) => c.multComum },
  { nome: "Proteção IV", nivel: 4, peso: (c) => c.multComum },
  { nome: "Eficiência V", nivel: 5, peso: (c) => c.multComum },
  { nome: "Inquebrável III", nivel: 3, peso: (c) => c.multIncomum },
  { nome: "Fortuna III", nivel: 3, peso: (c) => c.multRaro },
  { nome: "Infinidade", nivel: 1, peso: (c) => c.multMuitoRaro },
  { nome: "Remendo", nivel: 1, peso: (c) => c.multRaro * c.multTesouro },
];

export function Feiticeiro({ inicial }: { inicial: ConfigFeiticeiro }) {
  const [c, setC] = useState(inicial);
  const [salvo, setSalvo] = useState(inicial);
  const [msg, setMsg] = useState<{ ok: boolean; t: string } | null>(null);
  const [salvando, iniciar] = useTransition();
  const mudou = JSON.stringify(c) !== JSON.stringify(salvo);
  const set = (p: Partial<ConfigFeiticeiro>) => setC((x) => ({ ...x, ...p }));
  const custo = (nivel: number, peso: number) => ({
    moedas: Math.round(c.moedasPorNivel * peso * Math.pow(nivel, c.expoente)),
    xp: Math.min(c.xpMax, Math.round(c.xpBase + c.xpPorNivel * nivel * peso)),
  });

  const salvar = () => iniciar(async () => {
    const r = await salvarFeiticeiro(c);
    setMsg({ ok: r.ok, t: r.mensagem });
    if (r.ok) setSalvo(c);
  });

  return (
    <section className="mb-10 rounded-xl border border-pedra-700 bg-pedra-900 p-4 md:p-5">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="font-titulo text-xl text-ouro">✦ Feiticeiro — livros encantados</h2>
          <p className="text-xs text-pedra-500">
            Vende o livro de qualquer encantamento do jogo (menos maldições), em qualquer nível. Como a mesa de encantamentos, com ouro no lugar do
            lápis-lazúli: cobra moedas (bolsa e, se faltar, banco), níveis de experiência e um livro comum. Limite de livros por dia para cada personagem.
            Só aparece onde um admin colocar: <code>/frx npc aqui feiticeiro</code>.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={c.ativo} onChange={(e) => set({ ativo: e.target.checked })} /> Ativo</label>
          <button onClick={salvar} disabled={!mudou || salvando}
            className="rounded-md border border-ouro px-4 py-2 text-sm text-ouro hover:bg-ouro hover:text-pedra-950 disabled:opacity-40">
            {salvando ? "Salvando…" : mudou ? "Salvar" : "Salvo"}
          </button>
        </div>
      </div>

      <div className="grid gap-x-8 md:grid-cols-2">
        <div>
          <h3 className="mb-1 text-xs uppercase tracking-wider text-pedra-500">Moedas</h3>
          <Campo rotulo="Base" ajuda="× peso da raridade × nível ^ expoente" valor={c.moedasPorNivel} onChange={(v) => set({ moedasPorNivel: v })} passo={100} sufixo="cobre" />
          <Campo rotulo="Expoente do nível" ajuda="1 = cresce em linha; 1,5 = o nível V custa 11× o I; 2 = 25×" valor={c.expoente} onChange={(v) => set({ expoente: v })} passo={0.1} />
          <Campo rotulo="Peso: comum" valor={c.multComum} onChange={(v) => set({ multComum: v })} passo={0.1} sufixo="×" />
          <Campo rotulo="Peso: incomum" valor={c.multIncomum} onChange={(v) => set({ multIncomum: v })} passo={0.1} sufixo="×" />
          <Campo rotulo="Peso: raro" valor={c.multRaro} onChange={(v) => set({ multRaro: v })} passo={0.1} sufixo="×" />
          <Campo rotulo="Peso: muito raro" valor={c.multMuitoRaro} onChange={(v) => set({ multMuitoRaro: v })} passo={0.1} sufixo="×" />
          <Campo rotulo="A mais se for de tesouro" ajuda="Remendo, Furtividade Ágil, Andar na Alma..." valor={c.multTesouro} onChange={(v) => set({ multTesouro: v })} passo={0.1} sufixo="×" />
        </div>
        <div>
          <h3 className="mb-1 text-xs uppercase tracking-wider text-pedra-500">Preço próprio (nível máximo, em cobre)</h3>
          <p className="pb-1 text-xs text-pedra-500">Para um encantamento sair do cálculo. Os níveis menores seguem a mesma curva. Ex.: minecraft:swift_sneak = Furtividade Ágil.</p>
          {Object.entries(c.precos).map(([id, v]) => (
            <div key={id} className="flex items-center justify-between gap-2 border-b border-pedra-800 py-1 text-sm">
              <code className="min-w-0 flex-1 truncate">{id}</code>
              <input type="number" step={100} value={v} onChange={(e) => set({ precos: { ...c.precos, [id]: Number(e.target.value) || 0 } })} className={campo} />
              <button onClick={() => { const n = { ...c.precos }; delete n[id]; set({ precos: n }); }} className="text-xs text-red-400 hover:underline">tirar</button>
            </div>
          ))}
          <button onClick={() => { const id = prompt("Id do encantamento (ex.: minecraft:mending)")?.trim(); if (id) set({ precos: { ...c.precos, [id]: 1000 } }); }}
            className="mt-2 text-xs text-ouro hover:underline">+ preço próprio</button>
          <h3 className="mb-1 mt-4 text-xs uppercase tracking-wider text-pedra-500">Experiência e limite</h3>
          <Campo rotulo="Níveis fixos" valor={c.xpBase} onChange={(v) => set({ xpBase: v })} sufixo="níveis" />
          <Campo rotulo="A mais por nível" ajuda="Também multiplicado pelo peso" valor={c.xpPorNivel} onChange={(v) => set({ xpPorNivel: v })} passo={0.5} sufixo="níveis" />
          <Campo rotulo="Máximo" valor={c.xpMax} onChange={(v) => set({ xpMax: v })} sufixo="níveis" />
          <Campo rotulo="Livros por dia" ajuda="Por personagem; renova à meia-noite" valor={c.limiteDiario} onChange={(v) => set({ limiteDiario: v })} sufixo="livros" />
        </div>
      </div>

      <div className="mt-4 rounded-lg border border-ouro/30 bg-ouro/5 p-3 text-sm">
        <p className="mb-1 text-xs uppercase tracking-wider text-pedra-500">Quanto custa</p>
        <div className="grid gap-1 sm:grid-cols-2">
          {EXEMPLOS.map((e) => {
            const k = custo(e.nivel, e.peso(c));
            return (
              <span key={e.nome} className="flex flex-wrap items-center gap-2">
                <b className="w-40">{e.nome}</b> <Moedas cobre={k.moedas} /> <span className="text-pedra-500">· {k.xp} níveis · 1 livro</span>
              </span>
            );
          })}
        </div>
      </div>

      {msg && <p className={`mt-3 text-sm ${msg.ok ? "text-green-400" : "text-red-400"}`}>{msg.t}</p>}
    </section>
  );
}
