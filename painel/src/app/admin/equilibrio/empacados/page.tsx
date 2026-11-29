import Link from "next/link";
import { Moedas } from "@/components/itens";
import { lerRegistro } from "@/lib/registro";
import { analisarEmpacados } from "@/lib/empacados";
import { lerConfig, xpParaProximo } from "@/lib/config-jogo";

export const dynamic = "force-dynamic";

const PERIODOS = [1, 7, 30];
const n = (v: number) => Math.round(v).toLocaleString("pt-BR");
const horas = (min: number) => (min < 60 ? `${Math.round(min)} min` : `${(min / 60).toLocaleString("pt-BR", { maximumFractionDigits: 1 })} h`);
const hEst = (h: number | null) => (h === null ? "—" : h < 1 ? `${Math.round(h * 60)} min` : `${h.toLocaleString("pt-BR", { maximumFractionDigits: 1 })} h`);
const NOME_MORTE: Record<string, string> = { jogador: "Outro jogador", fall: "Queda", lava: "Lava", inFire: "Fogo", onFire: "Fogo", drown: "Afogado", outOfWorld: "Vazio", starve: "Fome", magic: "Magia", explosion: "Explosão", generic: "Outros" };
const nomeMorte = (q: string) => NOME_MORTE[q] ?? q.replace(/^minecraft:/, "");

/** Abaixo da média da faixa em mais de 20%: o personagem está mal equipado para o nível. */
function Comparado({ v, ref }: { v: number; ref: number }) {
  const baixo = ref > 0 && v < ref * 0.8;
  return <span className={baixo ? "text-red-400" : ""} title={`média da faixa: ${ref}`}>{v}</span>;
}

export default async function EmpacadosPage({ searchParams }: { searchParams: Promise<{ dias?: string }> }) {
  const pedido = Number((await searchParams).dias ?? 7);
  const dias = PERIODOS.includes(pedido) ? pedido : 7;
  const { linhas } = lerRegistro(dias);
  const config = await lerConfig();
  const r = analisarEmpacados(linhas, (nivel) => xpParaProximo(config, nivel));

  return (
    <>
      <div className="mb-5">
        <p className="text-sm"><Link href={`/admin/equilibrio?dias=${dias}`} className="text-pedra-400 hover:text-ouro">← Equilíbrio</Link></p>
        <h1 className="font-titulo text-3xl">Onde empacam</h1>
        <p className="text-pedra-500">
          Quanto tempo os jogadores levam em cada nível, quanto XP fazem por hora, onde passam o tempo e do que morrem.
          Horas = tempo online se mexendo (quem fica parado um minuto inteiro conta à parte).
          &quot;Horas por nível&quot; é o XP que falta dividido pelo XP por hora; &quot;feito em&quot; é o tempo real de quem já passou do nível.
        </p>
        <div className="mt-3 flex gap-2">
          {PERIODOS.map((d) => (
            <Link key={d} href={`/admin/equilibrio/empacados?dias=${d}`}
              className={`rounded-md border px-3 py-1 text-sm ${d === dias ? "border-ouro text-ouro" : "border-pedra-700 text-pedra-400 hover:border-ouro"}`}>
              {d === 1 ? "24 horas" : `${d} dias`}
            </Link>
          ))}
        </div>
      </div>

      {!r ? (
        <p className="rounded-xl border border-pedra-700 bg-pedra-900 p-4 text-pedra-400">
          Ainda não há tempo de jogo registrado neste período. O servidor começa a contar depois do reinício com a versão 3.0.33.
        </p>
      ) : (
        <>
          <p className="mb-4 text-xs text-pedra-500">
            {r.horasAtivas.toLocaleString("pt-BR")} h de jogo registradas desde {new Date(r.desde).toLocaleString("pt-BR", { timeZone: "America/Sao_Paulo", dateStyle: "short", timeStyle: "short" })}.
            Com poucos dias de dados, os números ainda variam muito.
          </p>

          <h2 className="mb-2 font-titulo text-xl">Jogadores no nível atual</h2>
          <p className="mb-2 text-xs text-pedra-500">
            ⚠️ = 3 h ou mais no mesmo nível, ou mais que o dobro do que a faixa costuma levar. Vida, dano e armadura em vermelho: mais de 20% abaixo da média de quem joga na mesma faixa.
          </p>
          <div className="mb-8 overflow-x-auto rounded-xl border border-pedra-700">
            <table className="w-full text-sm">
              <thead className="bg-pedra-800 text-left text-xs uppercase text-pedra-500">
                <tr><th className="p-2">Personagem</th><th className="p-2">Nível</th><th className="p-2 text-right">No nível há</th><th className="p-2 text-right">XP/h</th><th className="p-2 text-right">Falta p/ subir</th><th className="p-2 text-right">💀</th><th className="p-2">Onde joga</th><th className="p-2 text-right">❤</th><th className="p-2 text-right">⚔</th><th className="p-2 text-right">🛡</th></tr>
              </thead>
              <tbody>
                {r.empacados.map((e) => (
                  <tr key={e.chave} className={`border-t border-pedra-800 ${e.alerta ? "bg-red-950/30" : ""}`}>
                    <td className="p-2">{e.alerta ? "⚠️ " : ""}{e.nome} <span className="text-xs text-pedra-500">{[e.rank, e.classe].filter(Boolean).join(" · ")}</span></td>
                    <td className="p-2 font-mono">{e.nivel}</td>
                    <td className="p-2 text-right font-mono">{horas(e.minNoNivel)}</td>
                    <td className="p-2 text-right font-mono">{n(e.xpHora)}</td>
                    <td className="p-2 text-right font-mono" title={`${n(e.xpFalta)} XP por nível`}>{hEst(e.horasEstimadas)}</td>
                    <td className="p-2 text-right font-mono">{e.mortes || ""}</td>
                    <td className="p-2 text-pedra-400">{e.onde}</td>
                    <td className="p-2 text-right font-mono"><Comparado v={e.vida} ref={e.vidaFaixa} /></td>
                    <td className="p-2 text-right font-mono"><Comparado v={e.dano} ref={e.danoFaixa} /></td>
                    <td className="p-2 text-right font-mono"><Comparado v={e.armadura} ref={e.armaduraFaixa} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <h2 className="mb-2 font-titulo text-xl">Por faixa de nível</h2>
          <p className="mb-2 text-xs text-pedra-500">
            Se as &quot;horas por nível&quot; dão um salto de uma faixa para a outra, é ali que empacam. &quot;Feito em&quot; só aparece quando alguém já passou de um nível da faixa no período.
          </p>
          <div className="mb-8 overflow-x-auto rounded-xl border border-pedra-700">
            <table className="w-full text-sm">
              <thead className="bg-pedra-800 text-left text-xs uppercase text-pedra-500">
                <tr><th className="p-2">Níveis</th><th className="p-2 text-right">Jog.</th><th className="p-2 text-right">Horas</th><th className="p-2 text-right">XP/h</th><th className="p-2 text-right">XP por nível</th><th className="p-2 text-right">Horas por nível</th><th className="p-2 text-right">Feito em</th><th className="p-2">Moedas/h</th><th className="p-2 text-right">💀/h</th><th className="p-2">Onde passam o tempo</th></tr>
              </thead>
              <tbody>
                {r.faixas.map((f) => (
                  <tr key={f.faixa} className="border-t border-pedra-800 align-top">
                    <td className="p-2 font-mono">{f.faixa}</td>
                    <td className="p-2 text-right font-mono">{f.jogadores}</td>
                    <td className="p-2 text-right font-mono" title={`parado: ${f.parado} h`}>{f.horas.toLocaleString("pt-BR")}</td>
                    <td className="p-2 text-right font-mono">{n(f.xpHora)}</td>
                    <td className="p-2 text-right font-mono">{n(f.xpNivel)}</td>
                    <td className="p-2 text-right font-mono text-ouro">{hEst(f.horasEstimadas)}</td>
                    <td className="p-2 text-right font-mono" title={`${f.niveisFeitos} níveis concluídos`}>{f.minPorNivel === null ? "—" : horas(f.minPorNivel)}</td>
                    <td className="p-2">{f.moedasHora ? <Moedas cobre={f.moedasHora} tam={13} /> : "—"}</td>
                    <td className="p-2 text-right font-mono">{f.mortesHora || ""}</td>
                    <td className="p-2 text-xs text-pedra-400">
                      {f.locais.map((l) => <div key={l.local}>{l.local} · {l.pct}% · {n(l.xpHora)} XP/h</div>)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <h2 className="mb-2 font-titulo text-xl">Por lugar</h2>
          <p className="mb-2 text-xs text-pedra-500">Compare o XP por hora com as mortes por hora: lugar que rende pouco e mata muito, ninguém vai querer.</p>
          <div className="mb-8 overflow-x-auto rounded-xl border border-pedra-700">
            <table className="w-full text-sm">
              <thead className="bg-pedra-800 text-left text-xs uppercase text-pedra-500">
                <tr><th className="p-2">Lugar</th><th className="p-2 text-right">Horas</th><th className="p-2 text-right">% do tempo</th><th className="p-2 text-right">Nível médio</th><th className="p-2 text-right">Jog.</th><th className="p-2 text-right">XP/h</th><th className="p-2">Moedas/h</th><th className="p-2 text-right">💀</th><th className="p-2 text-right">💀/h</th></tr>
              </thead>
              <tbody>
                {r.locais.map((l) => (
                  <tr key={l.local} className="border-t border-pedra-800">
                    <td className="p-2">{l.local}</td>
                    <td className="p-2 text-right font-mono">{l.horas.toLocaleString("pt-BR")}</td>
                    <td className="p-2 text-right font-mono">{l.pct}%</td>
                    <td className="p-2 text-right font-mono">{l.nivelMedio || ""}</td>
                    <td className="p-2 text-right font-mono">{l.jogadores}</td>
                    <td className="p-2 text-right font-mono">{n(l.xpHora)}</td>
                    <td className="p-2">{l.moedasHora ? <Moedas cobre={l.moedasHora} tam={13} /> : "—"}</td>
                    <td className="p-2 text-right font-mono">{l.mortes || ""}</td>
                    <td className="p-2 text-right font-mono">{l.mortesHora || ""}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <h2 className="mb-2 font-titulo text-xl">Do que mais morrem</h2>
          {r.assassinos.length === 0 ? <p className="mb-8 text-pedra-500">Nenhuma morte no período.</p> : (
            <div className="mb-8 overflow-x-auto rounded-xl border border-pedra-700">
              <table className="w-full text-sm">
                <thead className="bg-pedra-800 text-left text-xs uppercase text-pedra-500">
                  <tr><th className="p-2">Quem matou</th><th className="p-2">Onde</th><th className="p-2 text-right">Mortes</th><th className="p-2 text-right">Jogadores</th><th className="p-2 text-right">Nível médio</th></tr>
                </thead>
                <tbody>
                  {r.assassinos.map((a) => (
                    <tr key={a.quem + a.local} className="border-t border-pedra-800">
                      <td className="p-2 font-mono text-xs">{nomeMorte(a.quem)}</td>
                      <td className="p-2 text-pedra-400">{a.local}</td>
                      <td className="p-2 text-right font-mono">{a.mortes}</td>
                      <td className="p-2 text-right font-mono">{a.jogadores}</td>
                      <td className="p-2 text-right font-mono">{a.nivelMedio}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </>
  );
}
