import { NextResponse } from "next/server";
import { lerConfig } from "@/lib/config-jogo";
import { pesos } from "@/lib/expedicoes";
import { naoAutorizado, tokenValido } from "@/lib/servidor";

export const dynamic = "force-dynamic";

/** O servidor Minecraft lê a configuração de jogo ao ligar e a cada minuto. */
export async function GET(req: Request) {
  if (!tokenValido(req)) return naoAutorizado();
  // os pesos do ranking das expedições vão junto: o jogo usa a mesma conta para pagar os prêmios por pontos
  const [config, expedicaoPesos] = await Promise.all([lerConfig(), pesos()]);
  return NextResponse.json({ ...config, expedicaoPesos });
}
