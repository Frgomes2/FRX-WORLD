import Link from "next/link";
import { Moedas } from "@/components/itens";
import { lerRegistro, resumir } from "@/lib/registro";
import { TabelaItens } from "./itens";

export const dynamic = "force-dynamic";

const PERIODOS = [1, 7, 30];
const n = (v: number) => Math.round(v).toLocaleString("pt-BR");
const CAT: Record<string, string> = { criacao: "cria", gasto: "tira", transferencia: "passa", admin: "admin" };

function Card({ titulo, children, dica }: { titulo: string; children: React.ReactNode; dica?: string }) {
  return (
    <div className="rounded-xl border border-pedra-700 bg-pedra-900 p-3" title={dica}>
      <p className="text-xs uppercase tracking-wider text-pedra-500">{titulo}</p>
      <div className="mt-1 font-titulo text-xl text-ouro">{children}</div>
    </div>
  );
}

export default async function EquilibrioPage({ searchParams }: { searchParams: Promise<{ dias?: string }> }) {
  const pedido = Number((await searchParams).dias ?? 7);
  const dias = PERIODOS.includes(pedido) ? pedido : 7;
  const { linhas, arquivos } = lerRegistro(dias);
  const r = resumir(linhas);
  const saldo = r.totais.criado - r.totais.gasto;

  return (
    <>
      <div className="mb-5">
        <h1 className="font-titulo text-3xl">Equilíbrio</h1>
        <p className="text-pedra-500">
          Quem ganhou XP e moedas, de onde veio e para onde foi, com o nível, rank, vida, dano e armadura do personagem no momento.
          O servidor grava a cada minuto. Banco (depósito e saque) e Mercado só passam moedas de um lugar a outro e não entram em &quot;criadas&quot; nem &quot;gastas&quot;.
        </p>
        <div className="mt-3 flex gap-2">
          {PERIODOS.map((d) => (
            <Link key={d} href={`/admin/equilibrio?dias=${d}`}
              className={`rounded-md border px-3 py-1 text-sm ${d === dias ? "border-ouro text-ouro" : "border-pedra-700 text-pedra-400 hover:border-ouro"}`}>
              {d === 1 ? "24 horas" : `${d} dias`}
            </Link>
          ))}
          <Link href={`/admin/equilibrio/empacados?dias=${dias}`} className="ml-auto rounded-md border border-ouro/60 px-3 py-1 text-sm text-ouro hover:border-ouro">
            🧗 Onde empacam →
          </Link>
        </div>
      </div>

      {linhas.length === 0 ? (
        <p className="rounded-xl border border-pedra-700 bg-pedra-900 p-4 text-pedra-400">
          Ainda não há registro {arquivos === 0 ? "(o servidor começa a gravar depois do reinício com a versão 3.0.21)" : "neste período"}.
        </p>
      ) : (
        <>
          <div className="mb-6 grid grid-cols-2 gap-3 md:grid-cols-5">
            <Card titulo="✨ XP ganho">{n(r.totais.xp)}</Card>
            <Card titulo="🪙 Moedas criadas" dica="Missões, vendas na loja, chefes, rendimento do banco..."><Moedas cobre={r.totais.criado} /></Card>
            <Card titulo="🔥 Moedas gastas" dica="Compras na loja, serviços (forja, bênção, desencanto...)"><Moedas cobre={r.totais.gasto} /></Card>
            <Card titulo={saldo >= 0 ? "📈 Inflação" : "📉 Saiu do jogo"} dica="Criadas menos gastas: quanto a mais (ou a menos) circula no fim do período">
              <Moedas cobre={Math.abs(saldo)} />
            </Card>
            <Card titulo="🛠️ Admin" dica="Moedas dadas pelo painel ou por comando"><Moedas cobre={r.totais.admin} /></Card>
          </div>

          <h2 className="mb-2 font-titulo text-xl">De onde vem e para onde vai</h2>
          <div className="mb-8 overflow-x-auto rounded-xl border border-pedra-700">
            <table className="w-full text-sm">
              <thead className="bg-pedra-800 text-left text-xs uppercase text-pedra-500">
                <tr><th className="p-2">Origem</th><th className="p-2 text-right">XP</th><th className="p-2 text-right">% do XP</th><th className="p-2">Moedas +</th><th className="p-2">Moedas −</th><th className="p-2 text-right">Vezes</th><th className="p-2 text-right">Jogadores</th></tr>
              </thead>
              <tbody>
                {r.porOrigem.map((o) => (
                  <tr key={o.origem} className="border-t border-pedra-800">
                    <td className="p-2" title={o.origem}>{o.nome} <span className="text-xs text-pedra-500">{CAT[o.cat] === "cria" ? "" : `(${CAT[o.cat]})`}</span></td>
                    <td className="p-2 text-right font-mono">{o.xp ? n(o.xp) : "—"}</td>
                    <td className="p-2 text-right font-mono">{o.xp && r.totais.xp ? `${Math.round((o.xp / r.totais.xp) * 100)}%` : ""}</td>
                    <td className="p-2">{o.ganho ? <Moedas cobre={o.ganho} tam={13} /> : "—"}</td>
                    <td className="p-2">{o.gasto ? <Moedas cobre={o.gasto} tam={13} /> : "—"}</td>
                    <td className="p-2 text-right font-mono">{n(o.vezes)}</td>
                    <td className="p-2 text-right font-mono">{o.jogadores}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <h2 className="mb-2 font-titulo text-xl">Por personagem</h2>
          <p className="mb-2 text-xs text-pedra-500">Rank, classe, vida, dano e armadura são os do último registro. Dano = dano de ataque com a arma na mão.</p>
          <div className="mb-8 overflow-x-auto rounded-xl border border-pedra-700">
            <table className="w-full text-sm">
              <thead className="bg-pedra-800 text-left text-xs uppercase text-pedra-500">
                <tr><th className="p-2">Personagem</th><th className="p-2">Nível</th><th className="p-2">Rank</th><th className="p-2">Classe / raça</th><th className="p-2 text-right">❤ Vida</th><th className="p-2 text-right">⚔ Dano</th><th className="p-2 text-right">🛡 Arm.</th><th className="p-2 text-right">XP</th><th className="p-2">XP vem de</th><th className="p-2">Ganhou</th><th className="p-2">Gastou</th></tr>
              </thead>
              <tbody>
                {r.porJogador.map((j) => (
                  <tr key={j.chave} className="border-t border-pedra-800">
                    <td className="p-2">{j.nome}</td>
                    <td className="p-2 font-mono">{j.nivelDe === j.nivelAte ? j.nivelAte : `${j.nivelDe} → ${j.nivelAte}`}</td>
                    <td className="p-2">{j.rank}</td>
                    <td className="p-2 text-pedra-400">{[j.classe, j.raca].filter(Boolean).join(" · ")}</td>
                    <td className="p-2 text-right font-mono">{j.vida}</td>
                    <td className="p-2 text-right font-mono">{j.dano}</td>
                    <td className="p-2 text-right font-mono">{j.armadura}</td>
                    <td className="p-2 text-right font-mono">{n(j.xp)}</td>
                    <td className="p-2 text-pedra-400">{j.principal}</td>
                    <td className="p-2">{j.ganho ? <Moedas cobre={j.ganho} tam={13} /> : "—"}</td>
                    <td className="p-2">{j.gasto ? <Moedas cobre={j.gasto} tam={13} /> : "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <h2 className="mb-2 font-titulo text-xl">Por faixa de nível</h2>
          <p className="mb-2 text-xs text-pedra-500">Vida, dano e armadura: média de quem jogou na faixa.</p>
          <div className="mb-8 overflow-x-auto rounded-xl border border-pedra-700">
            <table className="w-full text-sm">
              <thead className="bg-pedra-800 text-left text-xs uppercase text-pedra-500">
                <tr><th className="p-2">Níveis</th><th className="p-2 text-right">Jogadores</th><th className="p-2 text-right">❤ Vida</th><th className="p-2 text-right">⚔ Dano</th><th className="p-2 text-right">🛡 Arm.</th><th className="p-2 text-right">XP</th><th className="p-2">Ganhou</th><th className="p-2">Gastou</th></tr>
              </thead>
              <tbody>
                {r.porFaixa.map((f) => (
                  <tr key={f.faixa} className="border-t border-pedra-800">
                    <td className="p-2 font-mono">{f.faixa}</td>
                    <td className="p-2 text-right font-mono">{f.jogadores}</td>
                    <td className="p-2 text-right font-mono">{f.vida}</td>
                    <td className="p-2 text-right font-mono">{f.dano}</td>
                    <td className="p-2 text-right font-mono">{f.armadura}</td>
                    <td className="p-2 text-right font-mono">{n(f.xp)}</td>
                    <td className="p-2">{f.ganho ? <Moedas cobre={f.ganho} tam={13} /> : "—"}</td>
                    <td className="p-2">{f.gasto ? <Moedas cobre={f.gasto} tam={13} /> : "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <h2 className="mb-2 font-titulo text-xl">Lojas: o que mais compram e vendem</h2>
          <TabelaItens itens={r.porItem.slice(0, 60)} />
        </>
      )}
    </>
  );
}
