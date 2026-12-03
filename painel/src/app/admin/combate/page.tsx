import { COMBATE_PADRAO, lerConfig } from "@/lib/config-jogo";
import { Ajustes } from "./ajustes";

export const dynamic = "force-dynamic";

export default async function PaginaCombate() {
  const config = await lerConfig();
  return (
    <>
      <h1 className="mb-1 font-titulo text-3xl text-ouro">Ajustes de combate</h1>
      <p className="mb-6 text-sm text-pedra-500">
        Desgaste da armadura e números das Terras Inexploradas, das invocações do Invocador e dos desafios das fendas. O servidor lê na hora de usar:
        salvar aqui vale em até 1 minuto, sem reiniciar.
      </p>
      <Ajustes inicial={config.combate} padrao={COMBATE_PADRAO} />
    </>
  );
}
