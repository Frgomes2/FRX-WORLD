import type { Metadata } from "next";
import { dadosPublicos } from "@/lib/publico";
import { Casca, CabecaPagina, Miolo } from "@/components/publico/casca";
import { SecaoClas, SecaoRankings } from "@/components/publico/blocos";
import { guerraReinosAtual } from "@/lib/status-servidor";

/** Ranking da Guerra dos Reinos: só aparece quando o sistema está aberto aos jogadores e há reino fundado. */
function ReinosDaGuerra() {
  const g = guerraReinosAtual();
  if (!g?.aberto || g.reinos.length === 0) return null;
  const reinos = [...g.reinos].sort((a, b) => b.prestigio - a.prestigio || b.castelo - a.castelo || a.nome.localeCompare(b.nome));
  const medalhas = ["🥇", "🥈", "🥉"];
  return (
    <div id="guerra" className="mt-10 scroll-mt-20">
      <h2 className="font-titulo text-3xl">Guerra dos Reinos</h2>
      <p className="mb-4 text-sm text-pedra-500">O prestígio de cada reino: sobe defendendo o Castelo das invasões da semana e vencendo guerras no fim de semana.</p>
      <div className="overflow-x-auto rounded-xl border border-pedra-700 bg-pedra-900 p-4">
        <table className="w-full text-sm">
          <thead className="text-left text-xs text-pedra-500">
            <tr><th className="py-1 pr-3">#</th><th className="pr-3">Reino</th><th className="pr-3">Rei</th><th className="pr-3">Castelo</th><th className="pr-3">Prestígio</th><th className="pr-3">Invasões vencidas</th><th>Guerras vencidas</th></tr>
          </thead>
          <tbody>
            {reinos.map((r, i) => (
              <tr key={r.nome} className="border-t border-pedra-800">
                <td className="py-2 pr-3">{medalhas[i] ?? i + 1}</td>
                <td className="pr-3 font-semibold text-pergaminho">{r.nome}{r.escudo && <span title="Protegido por escudo"> 🛡</span>}</td>
                <td className="pr-3">{r.dono}</td>
                <td className="pr-3">{r.castelo}</td>
                <td className="pr-3 font-semibold text-ouro">{r.prestigio}</td>
                <td className="pr-3">{r.defesas}</td>
                <td>{r.vitorias}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export const dynamic = "force-dynamic";
export const metadata: Metadata = {
  title: "Rankings",
  description: "Rankings do FRX-WORLD, servidor de Minecraft RPG: os mais fortes, temporada do mês, Torre Infinita, pesca, corridas, duelos X1 e clãs.",
  alternates: { canonical: "/rankings" },
};

export default async function Rankings() {
  const dados = await dadosPublicos().catch(() => null);
  return (
    <Casca pagina="rankings" inicial={dados}>
      <CabecaPagina icone="🏆" sobre="Quem manda no FRX" titulo="Rankings" texto="Os mais fortes, a temporada do mês, a Torre, a pesca, as corridas, os duelos X1 e os clãs. Tudo atualiza sozinho.">
        <nav className="mt-5 flex flex-wrap justify-center gap-2 text-sm">
          {[["#rankings", "Mais fortes"], ["#temporada", "Temporada"], ["#clas", "Clãs"]].map(([h, r]) => <a key={h} href={h} className="rounded-full border border-pedra-700 bg-pedra-950/60 px-3 py-1 hover:border-ouro hover:text-ouro">{r}</a>)}
        </nav>
      </CabecaPagina>
      <Miolo>
        <SecaoRankings />
        <SecaoClas />
        <ReinosDaGuerra />
      </Miolo>
    </Casca>
  );
}
