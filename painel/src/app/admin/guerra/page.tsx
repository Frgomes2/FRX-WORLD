import { GUERRA_REINOS_PADRAO, lerConfig } from "@/lib/config-jogo";
import { guerraReinosAtual } from "@/lib/status-servidor";
import { Ajustes } from "./ajustes";
import { Batalhas } from "./batalhas";

export const dynamic = "force-dynamic";

export default async function GuerraPage() {
  const config = await lerConfig();
  const g = guerraReinosAtual();
  const reinos = [...(g?.reinos ?? [])].sort((a, b) => b.prestigio - a.prestigio || b.castelo - a.castelo);
  return (
    <>
      <div className="mb-5">
        <h1 className="font-titulo text-3xl">Guerra dos Reinos</h1>
        <p className="text-pedra-500">Os números do reino de cada jogador: obras, produção, invasões e guerra. O servidor lê esta tela a cada minuto, sem reiniciar.</p>
      </div>
      <section className="mb-8 rounded-xl border border-pedra-700 bg-pedra-900 p-4 md:p-5">
        <h2 className="font-titulo text-xl text-ouro">Agora no servidor</h2>
        {!g ? <p className="mt-2 text-sm text-pedra-500">Sem dados ainda. O servidor manda o retrato a cada 10 segundos quando está ligado.</p> : (
          <>
            <p className="mt-1 text-sm text-pedra-500">
              {g.aberto ? "Aberta a todos os jogadores" : "Fechada: só admin entra"} · {g.guerraAberta ? (g.guerraTeste ? "guerra aberta (teste, sem saque)" : "guerra aberta") : "guerra fechada"} · {g.adormecidos} reino(s) adormecido(s)
            </p>
            {reinos.length === 0 ? <p className="mt-3 text-sm text-pedra-500">Nenhum reino fundado.</p> : (
              <div className="mt-3 overflow-x-auto">
                <table className="w-full text-sm">
                  <thead className="text-left text-xs text-pedra-500">
                    <tr><th className="py-1 pr-3">Reino</th><th className="pr-3">Dono</th><th className="pr-3">Castelo</th><th className="pr-3">Prestígio</th><th className="pr-3">Invasões</th><th className="pr-3">Guerras</th><th>Sem entrar</th></tr>
                  </thead>
                  <tbody>
                    {reinos.map((r) => (
                      <tr key={r.nome} className="border-t border-pedra-800">
                        <td className="py-1.5 pr-3 font-semibold text-pergaminho">{r.nome}{r.escudo && <span title="Com escudo"> 🛡</span>}</td>
                        <td className="pr-3">{r.dono}</td>
                        <td className="pr-3">{r.castelo}</td>
                        <td className="pr-3 text-ouro">{r.prestigio}</td>
                        <td className="pr-3">{r.defesas} vencidas · {r.quedas} perdidas</td>
                        <td className="pr-3">{r.vitorias} vitórias · {r.resistiu} defesas · {r.derrotas} derrotas</td>
                        <td>{r.diasSemEntrar} d</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </section>
      <Batalhas />
      <Ajustes inicial={config.guerraReinos} padrao={GUERRA_REINOS_PADRAO} />
    </>
  );
}
