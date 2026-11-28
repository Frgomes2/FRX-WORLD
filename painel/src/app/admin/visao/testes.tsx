import type { ResultadoTestes } from "@/lib/testes";

/** Cartão da visão geral: resultado dos testes automáticos que o servidor roda 2 minutos depois de ligar. */
export function CartaoTestes({ r }: { r: ResultadoTestes | null }) {
  if (!r) {
    return (
      <div className="mb-6 rounded-xl border border-pedra-700 bg-pedra-900 p-3 text-sm text-pedra-500">
        🧪 Testes automáticos: ainda não rodaram (rodam sozinhos 2 minutos depois de o servidor ligar, ou com <code>/frx teste tudo</code>).
      </div>
    );
  }
  const quando = new Date(r.quando).toLocaleString("pt-BR", { timeZone: "America/Sao_Paulo", dateStyle: "short", timeStyle: "short" });
  const falhas = r.linhas.filter((l) => l.startsWith("❌"));
  const bom = r.falha === 0;
  return (
    <details className={`mb-6 rounded-xl border p-3 text-sm ${bom ? "border-emerald-700/60 bg-emerald-950/30" : "border-red-700/70 bg-red-950/30"}`} open={!bom}>
      <summary className="cursor-pointer select-none">
        <span className="font-titulo text-base">🧪 Testes automáticos: {bom ? "tudo certo" : `${r.falha} com falha`}</span>
        <span className="ml-2 text-pedra-500">{r.ok} ok · versão {r.versao} · {quando}{r.automatico ? " (depois de ligar)" : " (comando)"}</span>
      </summary>
      {falhas.length > 0 && (
        <ul className="mt-2 space-y-0.5 text-red-300">{falhas.map((l, i) => <li key={i}>{l}</li>)}</ul>
      )}
      <pre className="mt-3 max-h-96 overflow-auto whitespace-pre-wrap rounded bg-pedra-950 p-2 text-xs text-pedra-400">{r.linhas.join("\n")}</pre>
    </details>
  );
}
