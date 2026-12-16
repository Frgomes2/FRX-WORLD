import { NextResponse } from "next/server";
import { NOTAS } from "@/lib/notas";
import { naoAutorizado, tokenValido } from "@/lib/servidor";

export const dynamic = "force-dynamic";

/**
 * Notas de atualização mais novas que ?desde=<versão>, da mais nova para a mais velha (no máximo 15).
 * O mod mostra no chat as novidades para quem volta ao servidor.
 */
export async function GET(req: Request) {
  if (!tokenValido(req)) return naoAutorizado();
  const desde = new URL(req.url).searchParams.get("desde") ?? "";
  const i = NOTAS.findIndex((n) => n.versao === desde);
  const notas = (i < 0 ? NOTAS.slice(0, 3) : NOTAS.slice(0, i)).slice(0, 15)
    .map((n) => ({ versao: n.versao, data: n.data, titulo: n.titulo, itens: n.itens }));
  return NextResponse.json({ notas });
}
