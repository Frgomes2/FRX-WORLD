import { ENGAJAMENTO_PADRAO, lerConfig } from "@/lib/config-jogo";
import { Ajustes } from "./ajustes";

export const dynamic = "force-dynamic";

export default async function PaginaEngajamento() {
  const config = await lerConfig();
  return (
    <>
      <h1 className="mb-1 font-titulo text-3xl text-ouro">Volta e eventos</h1>
      <p className="mb-6 text-sm text-pedra-500">
        O que traz o pessoal de volta e junta todo mundo: presente para quem sumiu, evento fixo da semana, desafios de grupo do dia e a
        data de abertura da Guerra dos Reinos. O servidor lê na hora de usar: salvar aqui vale em até 1 minuto, sem reiniciar.
      </p>
      <Ajustes inicial={config.engajamento} padrao={ENGAJAMENTO_PADRAO} />
    </>
  );
}
