import { NextResponse } from "next/server";
import { dadosPublicos } from "@/lib/publico";
import { NOTAS } from "@/lib/notas";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

/**
 * Dados da tela inicial do jogo (core mod: cliente/TelaInicialFrx): top 10 "Mais fortes", se o servidor está no ar
 * e a frase amarela (título da última nota de atualização). Só o que o site público já mostra.
 */
export async function GET() {
  try {
    const d = await dadosPublicos();
    const top = d.rankings.fortes.slice(0, 10).map((l) => {
      const m = /^Rank (\S+) · (.+)$/.exec(l.extra);
      return { nome: l.nick, conta: l.conta, nivel: l.valor, rank: m?.[1] ?? "", classe: m?.[2] ?? "" };
    });
    const nota = NOTAS[0];
    return NextResponse.json({
      online: d.online,
      jogadores: d.onlineAgora.length,
      versao: nota?.versao ?? "",
      frase: nota ? `${nota.titulo}!` : "",
      top,
    }, { headers: { "cache-control": "public, max-age=30" } });
  } catch {
    return NextResponse.json({ erro: "indisponível" }, { status: 503 });
  }
}
