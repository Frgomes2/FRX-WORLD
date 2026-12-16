"use server";

import { revalidatePath } from "next/cache";
import { auth } from "@/auth";
import { configSchema, lerConfig, salvarConfig } from "@/lib/config-jogo";

export async function salvarEngajamento(c: unknown): Promise<{ ok: boolean; mensagem: string }> {
  if (!(await auth())?.user) return { ok: false, mensagem: "Sessão expirada. Entre de novo." };
  const atual = await lerConfig();
  const dados = configSchema.safeParse({ ...atual, engajamento: c });
  if (!dados.success) {
    const p = dados.error.issues[0];
    return { ok: false, mensagem: `${p.path.slice(1).join(".")}: ${p.message}` };
  }
  await salvarConfig(dados.data);
  revalidatePath("/admin/engajamento");
  return { ok: true, mensagem: "Salvo. O servidor aplica em até 1 minuto, sem reiniciar." };
}
