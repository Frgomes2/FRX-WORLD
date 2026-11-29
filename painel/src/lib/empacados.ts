import "server-only";
import type { Linha } from "./registro";
import { categoria } from "./registro";

/**
 * "Onde empacam" (Admin → Equilíbrio): cruza o tempo de jogo, o XP, as moedas e as mortes do registro
 * (lib/registro.ts) por faixa de nível, por lugar e por personagem.
 * O tempo vem das linhas "tempo" (1 por minuto online, com o lugar como origem; "Parado" = não se mexeu no minuto).
 * Só entram XP, moedas e mortes registrados depois do primeiro minuto de tempo, para as taxas por hora não inflarem.
 */

export type Faixa = {
  faixa: string; de: number; jogadores: number; horas: number; parado: number; xpHora: number; moedasHora: number;
  mortes: number; mortesHora: number; minPorNivel: number | null; niveisFeitos: number; xpNivel: number; horasEstimadas: number | null;
  vida: number; dano: number; armadura: number; locais: { local: string; pct: number; xpHora: number }[];
};
export type Local = { local: string; horas: number; pct: number; xpHora: number; moedasHora: number; mortes: number; mortesHora: number; jogadores: number; nivelMedio: number };
export type Assassino = { quem: string; local: string; mortes: number; jogadores: number; nivelMedio: number };
export type Empacado = {
  chave: string; nome: string; nivel: number; rank: string; classe: string; minNoNivel: number; xpHora: number; xpFalta: number;
  horasEstimadas: number | null; mortes: number; onde: string; vida: number; dano: number; armadura: number;
  vidaFaixa: number; danoFaixa: number; armaduraFaixa: number; alerta: boolean;
};

const faixaDe = (n: number) => Math.floor((Math.max(1, n) - 1) / 10);
const um = (v: number) => Math.round(v * 10) / 10;

export function analisarEmpacados(linhas: Linha[], xpPara: (nivel: number) => number) {
  const tempos = linhas.filter((l) => l.tipo === "tempo");
  if (!tempos.length) return null;
  const inicio = Math.min(...tempos.map((l) => l.t)) - 60_000;
  const resto = linhas.filter((l) => l.t >= inicio && (l.tipo === "xp" || l.tipo === "ganho" || l.tipo === "morte"));

  type J = {
    nome: string; ultimoT: number; nivel: number; rank: string; classe: string; v: number; d: number; a: number;
    minPorNivel: Map<number, number>; xpPorNivel: Map<number, number>; mortesPorNivel: Map<number, number>;
    lugarNoNivel: Map<number, Map<string, number>>; maxNivel: number;
  };
  const js = new Map<string, J>();
  const jog = (l: Linha) => {
    const k = l.u + "|" + l.p;
    let j = js.get(k);
    if (!j) {
      j = { nome: l.p, ultimoT: 0, nivel: l.n, rank: l.r, classe: l.c, v: l.v, d: l.d, a: l.a, minPorNivel: new Map(), xpPorNivel: new Map(),
        mortesPorNivel: new Map(), lugarNoNivel: new Map(), maxNivel: l.n };
      js.set(k, j);
    }
    if (l.t >= j.ultimoT) { j.ultimoT = l.t; j.nivel = l.n; j.rank = l.r; j.classe = l.c; j.v = l.v; j.d = l.d; j.a = l.a; }
    j.maxNivel = Math.max(j.maxNivel, l.n);
    return j;
  };
  const somaMapa = <K,>(m: Map<K, number>, k: K, q: number) => m.set(k, (m.get(k) ?? 0) + q);

  type F = { quem: Set<string>; min: number; parado: number; xp: number; moedas: number; mortes: number; locMin: Map<string, number>; locXp: Map<string, number>; fotos: Map<string, { v: number; d: number; a: number }> };
  const fs = new Map<number, F>();
  const fx = (n: number) => {
    const k = faixaDe(n);
    let f = fs.get(k);
    if (!f) { f = { quem: new Set(), min: 0, parado: 0, xp: 0, moedas: 0, mortes: 0, locMin: new Map(), locXp: new Map(), fotos: new Map() }; fs.set(k, f); }
    return f;
  };
  type L = { min: number; xp: number; moedas: number; mortes: number; quem: Set<string>; somaNivel: number };
  const ls = new Map<string, L>();
  const lc = (nome: string) => {
    let x = ls.get(nome);
    if (!x) { x = { min: 0, xp: 0, moedas: 0, mortes: 0, quem: new Set(), somaNivel: 0 }; ls.set(nome, x); }
    return x;
  };
  const assassinos = new Map<string, { quem: string; local: string; mortes: number; js: Set<string>; somaNivel: number }>();
  let minAtivos = 0;

  for (const l of tempos) {
    const k = l.u + "|" + l.p, j = jog(l), f = fx(l.n);
    f.quem.add(k); f.fotos.set(k, { v: l.v, d: l.d, a: l.a });
    if (l.o === "Parado") { f.parado += l.q; continue; }
    minAtivos += l.q;
    f.min += l.q; somaMapa(f.locMin, l.o, l.q);
    somaMapa(j.minPorNivel, l.n, l.q);
    const lug = j.lugarNoNivel.get(l.n) ?? new Map<string, number>(); somaMapa(lug, l.o, l.q); j.lugarNoNivel.set(l.n, lug);
    const x = lc(l.o); x.min += l.q; x.quem.add(k); x.somaNivel += l.n * l.q;
  }
  for (const l of resto) {
    const j = jog(l), f = fx(l.n), lugar = l.l ?? "?";
    if (l.tipo === "xp") { f.xp += l.q; somaMapa(f.locXp, lugar, l.q); somaMapa(j.xpPorNivel, l.n, l.q); lc(lugar).xp += l.q; }
    else if (l.tipo === "ganho") { if (categoria(l.o) === "criacao") { f.moedas += l.q; lc(lugar).moedas += l.q; } }
    else {
      f.mortes += l.q; somaMapa(j.mortesPorNivel, l.n, l.q);
      const x = lc(l.o); x.mortes += l.q;
      const ka = (l.i ?? "?") + "|" + l.o;
      const a = assassinos.get(ka) ?? { quem: l.i ?? "?", local: l.o, mortes: 0, js: new Set<string>(), somaNivel: 0 };
      a.mortes += l.q; a.js.add(l.u + "|" + l.p); a.somaNivel += l.n * l.q; assassinos.set(ka, a);
    }
  }

  // minutos por nível CONCLUÍDO (o jogador apareceu depois num nível maior)
  const concluidos = new Map<number, number[]>();
  for (const j of js.values()) {
    for (const [n, m] of j.minPorNivel) if (n < j.maxNivel && m > 0) { const a = concluidos.get(faixaDe(n)) ?? []; a.push(m); concluidos.set(faixaDe(n), a); }
  }
  const media = (a: number[]) => (a.length ? a.reduce((s, x) => s + x, 0) / a.length : 0);

  const faixas: Faixa[] = [...fs.entries()].sort((a, b) => a[0] - b[0]).map(([k, f]) => {
    const h = f.min / 60, de = k * 10 + 1;
    const xpNivel = Math.round(media(Array.from({ length: 10 }, (_, i) => xpPara(de + i))));
    const xpHora = h > 0 ? f.xp / h : 0;
    const feitos = concluidos.get(k) ?? [];
    const fotos = [...f.fotos.values()];
    return {
      faixa: `${de}–${de + 9}`, de, jogadores: f.quem.size, horas: um(h), parado: um(f.parado / 60), xpHora: Math.round(xpHora),
      moedasHora: h > 0 ? Math.round(f.moedas / h) : 0, mortes: f.mortes, mortesHora: h > 0 ? um(f.mortes / h) : 0,
      minPorNivel: feitos.length ? Math.round(media(feitos)) : null, niveisFeitos: feitos.length, xpNivel,
      horasEstimadas: xpHora > 0 ? um(xpNivel / xpHora) : null,
      vida: Math.round(media(fotos.map((x) => x.v))), dano: um(media(fotos.map((x) => x.d))), armadura: um(media(fotos.map((x) => x.a))),
      locais: [...f.locMin.entries()].sort((a, b) => b[1] - a[1]).slice(0, 4).map(([local, m]) => ({
        local, pct: Math.round((m / Math.max(1, f.min)) * 100), xpHora: Math.round((f.locXp.get(local) ?? 0) / (m / 60)),
      })),
    };
  });
  const faixaPorDe = new Map(faixas.map((f) => [f.de, f]));

  const locais: Local[] = [...ls.entries()].filter(([, x]) => x.min > 0 || x.mortes > 0).map(([local, x]) => {
    const h = x.min / 60;
    return {
      local, horas: um(h), pct: Math.round((x.min / Math.max(1, minAtivos)) * 100), xpHora: h > 0 ? Math.round(x.xp / h) : 0,
      moedasHora: h > 0 ? Math.round(x.moedas / h) : 0, mortes: x.mortes, mortesHora: h > 0 ? um(x.mortes / h) : 0,
      jogadores: x.quem.size, nivelMedio: x.min > 0 ? Math.round(x.somaNivel / x.min) : 0,
    };
  }).sort((a, b) => b.horas - a.horas);

  const assas: Assassino[] = [...assassinos.values()].map((a) => ({ quem: a.quem, local: a.local, mortes: a.mortes, jogadores: a.js.size, nivelMedio: Math.round(a.somaNivel / a.mortes) }))
    .sort((a, b) => b.mortes - a.mortes).slice(0, 20);

  const empacados: Empacado[] = [...js.entries()].filter(([, j]) => (j.minPorNivel.get(j.nivel) ?? 0) > 0).map(([chave, j]) => {
    const min = j.minPorNivel.get(j.nivel) ?? 0, h = min / 60;
    const xpHora = h > 0 ? (j.xpPorNivel.get(j.nivel) ?? 0) / h : 0;
    const f = faixaPorDe.get(faixaDe(j.nivel) * 10 + 1);
    const xpFalta = xpPara(j.nivel);
    const lug = [...(j.lugarNoNivel.get(j.nivel) ?? new Map<string, number>()).entries()].sort((a, b) => b[1] - a[1])[0];
    const ref = f?.minPorNivel ?? null;
    return {
      chave, nome: j.nome, nivel: j.nivel, rank: j.rank, classe: j.classe, minNoNivel: min, xpHora: Math.round(xpHora), xpFalta,
      horasEstimadas: xpHora > 0 ? um(xpFalta / xpHora) : null, mortes: j.mortesPorNivel.get(j.nivel) ?? 0, onde: lug ? lug[0] : "",
      vida: j.v, dano: j.d, armadura: j.a, vidaFaixa: f?.vida ?? 0, danoFaixa: f?.dano ?? 0, armaduraFaixa: f?.armadura ?? 0,
      alerta: min >= 180 || (ref !== null && min > ref * 2 && min >= 60),
    };
  }).sort((a, b) => Number(b.alerta) - Number(a.alerta) || b.minNoNivel - a.minNoNivel);

  return { desde: inicio, horasAtivas: um(minAtivos / 60), faixas, locais, assassinos: assas, empacados };
}
