import { lerBatalhas } from "@/lib/batalhas";

/** Diário das batalhas: as últimas invasões e guerras, com o que aconteceu em cada uma. */
export function Batalhas() {
  const batalhas = lerBatalhas(30);
  return (
    <section className="mb-8 rounded-xl border border-pedra-700 bg-pedra-900 p-4 md:p-5">
      <h2 className="font-titulo text-xl text-ouro">📜 Diário das batalhas</h2>
      <p className="mb-3 text-xs text-pedra-500">As últimas 30 invasões e guerras, da mais nova para a mais antiga. Toque numa batalha para ver a linha do tempo. "Parados" são soldados que ficaram 15 segundos sem sair do lugar: número alto costuma ser soldado preso em alguma coisa.</p>
      {batalhas.length === 0 ? <p className="text-sm text-pedra-500">Nenhuma batalha registrada ainda. O diário começa a gravar na primeira invasão ou guerra.</p> : (
        <div className="flex flex-col gap-2">
          {batalhas.map((b, i) => (
            <details key={`${b.quando}-${b.reino}-${i}`} className="rounded-lg border border-pedra-800 bg-pedra-950/60 p-3 text-sm">
              <summary className="cursor-pointer">
                <span className="font-semibold text-pergaminho">{b.reino}</span>
                <span className="text-pedra-500"> · {b.tipo} · {b.quando}</span>
                <span className={`ml-2 rounded-full px-2 py-0.5 text-xs ${b.fim === null ? "bg-pedra-800 text-pedra-400" : "bg-pedra-800 text-ouro"}`}>{b.fim === null ? "sem fim registrado" : b.fim.split(" · ")[0]}</span>
                {b.maisParados >= 3 && <span className="ml-2 rounded-full bg-red-900/60 px-2 py-0.5 text-xs text-red-200">{b.maisParados} parados</span>}
              </summary>
              <div className="mt-3 grid gap-1 text-xs text-pergaminho/80">
                <p><b>Começo:</b> {b.comeco}</p>
                {b.portaoCaiu && <p><b>Portão:</b> {b.portaoCaiu}</p>}
                {b.destruidas.length > 0 && <p><b>Destruídas ({b.destruidas.length}):</b> {b.destruidas.join(", ")}</p>}
                {b.fim && <p><b>Fim:</b> {b.fim}</p>}
                {b.resultado && <p><b>Resultado:</b> {b.resultado}</p>}
              </div>
              <div className="mt-3 max-h-80 overflow-auto rounded-md border border-pedra-800 bg-pedra-950 p-2 font-mono text-[11px] leading-relaxed text-pedra-400">
                {b.linhas.map((l, k) => <div key={k}><span className="text-pedra-600">{l.hora}</span> {l.texto}</div>)}
              </div>
            </details>
          ))}
        </div>
      )}
    </section>
  );
}
