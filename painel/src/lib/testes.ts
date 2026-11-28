import "server-only";
import fs from "fs";
import path from "path";

/** Último resultado dos testes automáticos do core mod (<mundo>/frx_testes.json, gravado por testes/Testes.java). */
export type ResultadoTestes = { quando: number; versao: string; automatico: boolean; ok: number; falha: number; linhas: string[] };

export function ultimoTeste(): ResultadoTestes | null {
  const pasta = path.resolve(process.cwd(), process.env.SERVIDOR_DIR ?? "../server");
  let props = "";
  try { props = fs.readFileSync(path.join(pasta, "server.properties"), "utf8"); } catch { /* sem arquivo */ }
  const mundo = path.join(pasta, props.match(/^level-name=(.*)$/m)?.[1]?.trim() || "world");
  try { return JSON.parse(fs.readFileSync(path.join(mundo, "frx_testes.json"), "utf8")) as ResultadoTestes; } catch { return null; }
}
