import { NextResponse } from "next/server";
import { auth } from "@/auth";
import { listaCriaturas } from "@/lib/entidades";
import { contaLogada } from "@/lib/conta-site";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export async function GET() {
  if (!(await auth())?.user && !(await contaLogada())) return NextResponse.json({ erro: "não autorizado" }, { status: 401 });
  return NextResponse.json({ criaturas: await listaCriaturas() });
}
