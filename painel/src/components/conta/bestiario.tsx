"use client";

import { useMemo, useState } from "react";
import { IconeCriatura, useCriaturas, type Criatura } from "@/components/criaturas";

const normalizar = (s: string) => s.toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/[^a-z0-9]+/g, " ").trim();

/** Chefes derrotados do bestiário pessoal: ícone (ovo do jogo) e, ao clicar, a ficha da criatura com link para ver imagens. */
export function ChefesDerrotados({ nomes }: { nomes: string[] }) {
  const lista = useCriaturas();
  const [aberto, setAberto] = useState<string | null>(null);
  const porNome = useMemo(() => {
    const m = new Map<string, Criatura>();
    for (const c of lista ?? []) {
      m.set(normalizar(c.nome), c);
      m.set(normalizar(c.id.split(":")[1] ?? c.id), c);
    }
    return m;
  }, [lista]);
  const achar = (nome: string) => porNome.get(normalizar(nome.replace(/ · Nv \d+$/, "").replace(/ ✦\d+$/, "")));
  const sel = aberto ? achar(aberto) : undefined;

  return (
    <>
      <p className="mt-3 flex flex-wrap gap-1.5">
        {nomes.map((n) => {
          const c = achar(n);
          return (
            <button key={n} type="button" onClick={() => setAberto(aberto === n ? null : n)}
              className={`flex items-center gap-1.5 rounded-md border px-2 py-0.5 text-xs transition hover:border-ouro hover:text-ouro ${aberto === n ? "border-ouro bg-red-950/70 text-ouro" : "border-red-900 bg-red-950/40 text-red-200"}`}>
              {c ? <IconeCriatura c={c} id={c.id} tam={16} /> : <span aria-hidden="true">☠</span>}
              {n}
            </button>
          );
        })}
      </p>
      {aberto && (
        <div className="frx-surge mt-3 flex items-start gap-4 rounded-xl border border-ouro-escuro/60 bg-pedra-950/70 p-4">
          <span className="grid h-16 w-16 shrink-0 place-items-center rounded-lg border border-pedra-700 bg-pedra-900">
            {sel ? <IconeCriatura c={sel} id={sel.id} tam={48} /> : <span className="text-3xl">☠</span>}
          </span>
          <div className="min-w-0 flex-1">
            <p className="font-titulo text-xl text-ouro">{aberto}</p>
            {sel ? (
              <p className="text-sm text-pergaminho/80">{sel.chefe ? "Chefe" : "Criatura"} do <b>{sel.mod}</b> · {sel.categoria === "monster" ? "hostil" : sel.categoria}</p>
            ) : (
              <p className="text-sm text-pergaminho/80">Chefe do FRX-WORLD (eventos, Guilda ou masmorras).</p>
            )}
            <p className="mt-1 text-xs text-pedra-500">O ícone é o ovo dessa criatura no jogo. Você já derrotou essa criatura.</p>
            <a className="mt-2 inline-block rounded-md border border-pedra-700 px-3 py-1 text-xs hover:border-ouro hover:text-ouro" target="_blank" rel="noreferrer"
              href={`https://www.google.com/search?tbm=isch&q=${encodeURIComponent(`${aberto.replace(/ · Nv \d+$/, "")} ${sel?.mod ?? ""} minecraft`)}`}>
              🖼 Ver imagens de {aberto.replace(/ · Nv \d+$/, "")}
            </a>
          </div>
          <button type="button" onClick={() => setAberto(null)} className="text-pedra-500 hover:text-ouro" aria-label="Fechar">✕</button>
        </div>
      )}
    </>
  );
}
