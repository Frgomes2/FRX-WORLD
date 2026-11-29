import "server-only";
import fs from "fs";
import path from "path";

/**
 * Registro da economia e da progressão que o core mod grava em <mundo>/frx_registro/AAAA-MM-DD.jsonl
 * (classe progressao/Registro.java). Cada linha é uma soma de um minuto por personagem, tipo e origem,
 * com a foto do personagem no momento (nível, rank, classe, raça, vida, dano, armadura).
 * Desde a 3.0.33 também há "tempo" (minutos online por lugar) e "morte"; quem usa é lib/empacados.ts.
 */
export type Linha = {
  t: number; u: string; p: string; n: number; r: string; c: string; ra: string; v: number; d: number; a: number;
  tipo: "xp" | "ganho" | "gasto" | "compra" | "venda" | "tempo" | "morte"; o: string; i?: string; q: number; x: number;
  /** lugar no momento (desde a 3.0.33): Superfície 1–10, Terras Inexploradas, Torre Infinita... */
  l?: string;
};

export type Categoria = "criacao" | "gasto" | "transferencia" | "admin";

/** Nome amigável de cada origem (classe do mod) e se ela cria moeda, tira moeda do jogo ou só passa de um lugar a outro. */
const ORIGENS: Record<string, string> = {
  EventosProgressao: "Monstros", Grupos: "Monstros (grupo)", Missoes: "Missões da Guilda", Contratos: "Contratos",
  Masmorras: "Chefes de masmorra", ChefesMasmorra: "Chefes de masmorra", Dungeons: "Dungeons (portais)", Externos: "Chefes de mods",
  Torre: "Torre Infinita", X1: "X1", Corridas: "Corridas", Pesca: "Pesca", Encontros: "Encontros na estrada",
  EventosEstrada: "Eventos de estrada", ChefeMundial: "Chefe mundial", Criaturas: "Códex de criaturas", Tita: "Titã",
  Procurados: "Procurados", Historia: "História", Campanhas: "Campanhas dos reinos", Colecao: "Coleção", FavorReal: "Favor real",
  Contrabando: "Contrabando", Portais: "Portais", Hostilidade: "Hostilidade", Bencao: "Bênção", Forja: "Forja", Desencanto: "Desencanto",
  Costureira: "Costureira", Terrenos: "Terrenos", Clas: "Clãs", MesaCraft: "Mesa de Triagem", Sombras: "Sombras", Despertar: "Despertar",
  Talentos: "Talentos", Noel: "Natal", ItensNatal: "Natal", Ladrao: "Ladrão", Runas: "Runas", Escravos: "Escravos", Dragoes: "Dragões",
  VidaNpc: "NPCs", Pokebola: "Pokébola", Discos: "Discos", MapaJm: "Mapa", ClassesEquip: "Classes", RacasJogador: "Raças",
  Guilda: "Guilda", AcaoHabilidade: "Habilidades", MenusNpc: "Menus de NPC", TrocasMoeda: "Troca de esmeraldas", Mercado: "Mercado (leilão)",
  Banco: "Banco", AjustesAdmin: "Admin", DetalheJogador: "Admin (painel)", Comandos: "Admin (comando)",
};

export function nomeOrigem(o: string): string {
  if (o === "Banco.rendimento") return "Rendimento do banco";
  if (o === "Banco.depositar") return "Banco (depósito)";
  if (o === "Banco.sacar") return "Banco (saque)";
  if (o.startsWith("Loja: ")) return "Loja · " + o.slice(6);
  const classe = o.split(".")[0];
  return ORIGENS[classe] ?? o;
}

export function categoria(o: string): Categoria {
  if (o === "Banco.rendimento") return "criacao";
  const classe = o.split(".")[0];
  if (classe === "Banco" || classe === "Mercado") return "transferencia";
  if (classe === "AjustesAdmin" || classe === "DetalheJogador" || classe.startsWith("Comando")) return "admin";
  return "criacao";
}

function pastaRegistro() {
  const pasta = path.resolve(process.cwd(), process.env.SERVIDOR_DIR ?? "../server");
  let props = "";
  try { props = fs.readFileSync(path.join(pasta, "server.properties"), "utf8"); } catch { /* sem arquivo */ }
  return path.join(pasta, props.match(/^level-name=(.*)$/m)?.[1]?.trim() || "world", "frx_registro");
}

/** Linhas dos últimos `dias` dias (contando hoje). */
export function lerRegistro(dias: number): { linhas: Linha[]; arquivos: number; desde: number } {
  const pasta = pastaRegistro();
  const desde = Date.now() - dias * 24 * 3600_000;
  const limite = new Date(desde).toISOString().slice(0, 10);
  let nomes: string[] = [];
  try { nomes = fs.readdirSync(pasta).filter((n) => n.endsWith(".jsonl") && n.slice(0, 10) >= limite).sort(); } catch { /* ainda não existe */ }
  const linhas: Linha[] = [];
  for (const n of nomes) {
    let texto = "";
    try { texto = fs.readFileSync(path.join(pasta, n), "utf8"); } catch { continue; }
    for (const l of texto.split("\n")) {
      if (!l.trim()) continue;
      try { const o = JSON.parse(l) as Linha; if (o.t >= desde) linhas.push(o); } catch { /* linha quebrada */ }
    }
  }
  return { linhas, arquivos: nomes.length, desde };
}

export type PorOrigem = { origem: string; nome: string; cat: Categoria; xp: number; ganho: number; gasto: number; vezes: number; jogadores: number };
export type PorJogador = {
  chave: string; nome: string; nivelDe: number; nivelAte: number; rank: string; classe: string; raca: string; vida: number; dano: number; armadura: number;
  xp: number; ganho: number; gasto: number; compras: number; vendas: number; principal: string;
};
export type PorFaixa = { faixa: string; xp: number; ganho: number; gasto: number; jogadores: number; vida: number; dano: number; armadura: number };
export type PorItem = { item: string; tipo: "compra" | "venda"; moedas: number; trocas: number; jogadores: number };

export function resumir(todas: Linha[]) {
  const linhas = todas.filter((l) => l.tipo !== "tempo" && l.tipo !== "morte");
  const origens = new Map<string, PorOrigem & { quem: Set<string> }>();
  const jogadores = new Map<string, PorJogador & { porOrigem: Map<string, number>; t: number }>();
  const faixas = new Map<number, { xp: number; ganho: number; gasto: number; quem: Map<string, { v: number; d: number; a: number }> }>();
  const itens = new Map<string, PorItem & { quem: Set<string> }>();
  let xp = 0, criado = 0, gasto = 0, transferido = 0, admin = 0;

  // compras e vendas por último: a linha de gasto/ganho da mesma troca já criou o jogador
  const ordem = [...linhas.filter((l) => l.tipo !== "compra" && l.tipo !== "venda"), ...linhas.filter((l) => l.tipo === "compra" || l.tipo === "venda")];
  for (const l of ordem) {
    const cat = categoria(l.o);
    const quem = l.u + "|" + l.p;
    if (l.tipo === "compra" || l.tipo === "venda") {
      const k = l.tipo + "|" + (l.i ?? "?");
      const it = itens.get(k) ?? { item: l.i ?? "?", tipo: l.tipo, moedas: 0, trocas: 0, jogadores: 0, quem: new Set<string>() };
      it.moedas += l.q; it.trocas += l.x; it.quem.add(quem); itens.set(k, it);
      const j = jogadores.get(quem);
      if (j) { if (l.tipo === "compra") j.compras += l.q; else j.vendas += l.q; }
      continue;
    }
    if (l.tipo === "xp") xp += l.q;
    else if (cat === "transferencia") transferido += l.q;
    else if (cat === "admin") admin += l.q;
    else if (l.tipo === "ganho") criado += l.q;
    else gasto += l.q;

    const o = origens.get(l.o) ?? { origem: l.o, nome: nomeOrigem(l.o), cat, xp: 0, ganho: 0, gasto: 0, vezes: 0, jogadores: 0, quem: new Set<string>() };
    if (l.tipo === "xp") o.xp += l.q; else if (l.tipo === "ganho") o.ganho += l.q; else o.gasto += l.q;
    o.vezes += l.x; o.quem.add(quem); origens.set(l.o, o);

    let j = jogadores.get(quem);
    if (!j) {
      j = { chave: quem, nome: l.p, nivelDe: l.n, nivelAte: l.n, rank: l.r, classe: l.c, raca: l.ra, vida: l.v, dano: l.d, armadura: l.a,
        xp: 0, ganho: 0, gasto: 0, compras: 0, vendas: 0, principal: "", porOrigem: new Map(), t: l.t };
      jogadores.set(quem, j);
    }
    j.nivelDe = Math.min(j.nivelDe, l.n); j.nivelAte = Math.max(j.nivelAte, l.n);
    if (l.t >= j.t) { j.t = l.t; j.rank = l.r; j.classe = l.c; j.raca = l.ra; j.vida = l.v; j.dano = l.d; j.armadura = l.a; }
    if (cat !== "transferencia" && cat !== "admin") {
      if (l.tipo === "xp") { j.xp += l.q; j.porOrigem.set(l.o, (j.porOrigem.get(l.o) ?? 0) + l.q); }
      else if (l.tipo === "ganho") j.ganho += l.q; else j.gasto += l.q;
      const f = Math.floor((Math.max(1, l.n) - 1) / 10);
      const fx = faixas.get(f) ?? { xp: 0, ganho: 0, gasto: 0, quem: new Map() };
      if (l.tipo === "xp") fx.xp += l.q; else if (l.tipo === "ganho") fx.ganho += l.q; else fx.gasto += l.q;
      fx.quem.set(quem, { v: l.v, d: l.d, a: l.a }); faixas.set(f, fx);
    }
  }

  const porOrigem: PorOrigem[] = [...origens.values()].map(({ quem, ...o }) => ({ ...o, jogadores: quem.size }))
    .sort((a, b) => b.xp + b.ganho * 10 + b.gasto * 10 - (a.xp + a.ganho * 10 + a.gasto * 10));
  const porJogador: PorJogador[] = [...jogadores.values()].map(({ porOrigem: po, t: _t, ...j }) => {
    const top = [...po.entries()].sort((a, b) => b[1] - a[1])[0];
    return { ...j, principal: top ? nomeOrigem(top[0]) : "" };
  }).sort((a, b) => b.xp - a.xp);
  const media = (m: Map<string, { v: number; d: number; a: number }>, k: "v" | "d" | "a") => {
    const v = [...m.values()]; return v.length ? Math.round((v.reduce((s, x) => s + x[k], 0) / v.length) * 10) / 10 : 0;
  };
  const porFaixa: PorFaixa[] = [...faixas.entries()].sort((a, b) => a[0] - b[0]).map(([f, x]) => ({
    faixa: `${f * 10 + 1}–${f * 10 + 10}`, xp: x.xp, ganho: x.ganho, gasto: x.gasto, jogadores: x.quem.size,
    vida: media(x.quem, "v"), dano: media(x.quem, "d"), armadura: media(x.quem, "a"),
  }));
  const porItem: PorItem[] = [...itens.values()].map(({ quem, ...i }) => ({ ...i, jogadores: quem.size })).sort((a, b) => b.moedas - a.moedas);

  return { totais: { xp, criado, gasto, transferido, admin }, porOrigem, porJogador, porFaixa, porItem };
}
