import "server-only";
import fs from "node:fs";
import path from "node:path";

/**
 * Diário das batalhas da Guerra dos Reinos, que o mod grava em <mundo>/frx_reinos/batalhas.log
 * (guerra/Invasao.registrar). Cada linha: "dd/MM HH:mm:ss [tipo em Reino] texto".
 * Uma batalha vai do "começou" até o "terminou" (a guerra entre reinos tem ainda a linha "resultado").
 */
export type LinhaBatalha = { hora: string; texto: string };
export type Batalha = {
  quando: string;            // dd/MM HH:mm:ss do começo
  tipo: string;              // "guerra", "invasão" ou "invasão do dia"
  reino: string;
  comeco: string;
  fim: string | null;        // texto do "terminou" (null = ainda em andamento ou o servidor parou no meio)
  resultado: string | null;  // só na guerra entre reinos
  portaoCaiu: string | null;
  destruidas: string[];
  maisParados: number;       // o maior número de soldados parados num retrato
  linhas: LinhaBatalha[];
};

function pasta() {
  const servidor = path.resolve(process.cwd(), process.env.SERVIDOR_DIR ?? "../server");
  let props = "";
  try { props = fs.readFileSync(path.join(servidor, "server.properties"), "utf8"); } catch { /* sem arquivo */ }
  return path.join(servidor, props.match(/^level-name=(.*)$/m)?.[1]?.trim() || "world", "frx_reinos");
}

/** As últimas batalhas, da mais nova para a mais antiga. */
export function lerBatalhas(maximo = 30): Batalha[] {
  let texto = "";
  for (const nome of ["batalhas-antigo.log", "batalhas.log"]) {
    try { texto += fs.readFileSync(path.join(pasta(), nome), "utf8"); } catch { /* ainda não existe */ }
  }
  const abertas = new Map<string, Batalha>();
  const todas: Batalha[] = [];
  for (const bruta of texto.split("\n")) {
    const m = bruta.match(/^(\d\d\/\d\d \d\d:\d\d:\d\d) \[(.+?) em (.+?)\] (.*)$/);
    if (!m) continue;
    const [, quando, tipo, reino, resto] = m;
    const chave = `${tipo}|${reino}`;
    if (resto.startsWith("começou")) {
      const b: Batalha = { quando, tipo, reino, comeco: resto.replace(/^começou:\s*/, ""), fim: null, resultado: null, portaoCaiu: null, destruidas: [], maisParados: 0, linhas: [] };
      abertas.set(chave, b);
      todas.push(b);
    }
    const b = abertas.get(chave);
    if (!b) continue;
    b.linhas.push({ hora: quando.slice(6), texto: resto });
    if (resto.startsWith("portão caiu")) b.portaoCaiu = resto;
    else if (resto.includes(" destruída · ")) b.destruidas.push(resto.split(" · ")[0]);
    else if (resto.startsWith("retrato")) {
      const p = resto.match(/parados há 15 s: (\d+)/);
      if (p) b.maisParados = Math.max(b.maisParados, Number(p[1]));
    } else if (resto.startsWith("terminou")) {
      b.fim = resto.replace(/^terminou:\s*/, "");
      if (tipo !== "guerra") abertas.delete(chave);
    } else if (resto.startsWith("resultado")) {
      b.resultado = resto.replace(/^resultado:\s*/, "");
      abertas.delete(chave);
    }
  }
  return todas.reverse().slice(0, maximo);
}
