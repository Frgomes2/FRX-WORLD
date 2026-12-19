import { z } from "zod";
import { prisma } from "@/lib/prisma";
import { DIMENSOES_PADRAO } from "@/lib/dimensoes";
import type { Prisma } from "@/generated/prisma/client";

/** Configuração de jogo editada no painel e lida pelo servidor Minecraft. */

export const RANKS = ["F", "E", "D", "C", "B", "A", "S"] as const;

const faixaMorte = z.object({
  ate: z.number().int().min(1),             // vale até este nível (inclusive)
  xpPct: z.number().min(0).max(100),        // % da XP do nível perdida
  podePerderNivel: z.boolean(),
  durabilidadePct: z.number().min(0).max(100), // % de durabilidade perdida no equipamento
  feridoMin: z.number().min(0).max(120),    // minutos do efeito Ferido
});

export const FORJA_PADRAO = { anunciarAPartirDe: 7, niveis: [{ moedas: 15, material: "minecraft:iron_ingot", qtd: 2, chance: 100 }, { moedas: 60, material: "minecraft:iron_ingot", qtd: 4, chance: 100 }, { moedas: 135, material: "minecraft:iron_ingot", qtd: 6, chance: 100 }, { moedas: 240, material: "minecraft:diamond", qtd: 1, chance: 90 }, { moedas: 375, material: "minecraft:diamond", qtd: 2, chance: 80 }, { moedas: 540, material: "minecraft:diamond", qtd: 3, chance: 70 }, { moedas: 735, material: "minecraft:diamond", qtd: 4, chance: 55 }, { moedas: 960, material: "minecraft:diamond", qtd: 6, chance: 45 }, { moedas: 1215, material: "minecraft:diamond", qtd: 8, chance: 35 }, { moedas: 1500, material: "minecraft:netherite_scrap", qtd: 2, chance: 25 }], reforja: { moedasBase: 50, material: "minecraft:amethyst_shard", qtdBase: 2, qtdPorRaridade: 2 } };

export const FLORESTA_PADRAO = { ativo: true, reino: "tempest", inicio: 40, largura: 220, maxMonstros: 10, intervaloSeg: 5, chanceForte: 35, escuridao: true, soAPe: true, monstros1: ["minecraft:zombie", "minecraft:spider", "minecraft:cave_spider", "graveyard:ghoul", "born_in_chaos_v1:decaying_zombie", "born_in_chaos_v1:decrepit_skeleton", "born_in_chaos_v1:restless_spirit", "mowziesmobs:foliaath"], monstros2: ["graveyard:revenant", "graveyard:wraith", "born_in_chaos_v1:dread_hound", "born_in_chaos_v1:nightmare_stalker", "born_in_chaos_v1:skeleton_thrasher", "minecraft:witch", "graveyard:nightmare"] };

export const ABERTURA_PADRAO = {
  ativo: true,
  reino: "tempest",
  musica: "frxworld:abertura" as string,
  volume: 1,
  pararAoNascer: true,
  falas: [
    "Você morreu.",
    "…mas a sua história não acabou aqui.",
    "Um mundo de oito reinos abre os olhos com você.",
    "Monstros caminham pelas estradas. Reis procuram heróis.",
    "Eu sou o Sistema. Vou acompanhar cada passo seu daqui em diante.",
    "Antes de nascer, preciso saber quem você é.",
  ],
};

/** Rendimento do cofre (banco): % ao dia, sobe a cada N dias sem sacar; teto em cobre. */
export const BANCO_PADRAO = { ativo: true, taxaInicial: 0.5, aumento: 0.1, aCadaDias: 7, taxaMax: 1, teto: 50000, diasOffline: 7 };

/** Sábio: extrair encantamento para livro. moedas = moedasPorNivel × peso da raridade × nível (cobre). */
export const DESENCANTO_PADRAO = { ativo: true, moedasPorNivel: 2000, multComum: 1, multIncomum: 1.5, multRaro: 2.5, multMuitoRaro: 4, multTesouro: 1.5, xpBase: 5, xpPorNivel: 3, xpMax: 30, chance4: 85, chance5: 70, runa1: 1000, runa2: 2500, runa3: 5000 };

/** Feiticeiro: livros encantados à venda. Preço = moedasPorNivel × peso da raridade × nível ^ expoente (em cobre). */
export const FEITICEIRO_PADRAO = { ativo: true, moedasPorNivel: 250, expoente: 1.5, multComum: 1, multIncomum: 1.5, multRaro: 2.5, multMuitoRaro: 4, multTesouro: 3, xpBase: 5, xpPorNivel: 3, xpMax: 30, limiteDiario: 3,
  /** Preço próprio do nível máximo de um encantamento (cobre); os níveis menores seguem a curva. */
  precos: { "minecraft:swift_sneak": 1000 } as Record<string, number> };

/** Recompensa em moedas (cobre) para cada jogador que derrota o chefão do portal, por rank F, E, D, C, B, A, S. */
export const PORTAIS_PADRAO = { moedasPorRank: [100, 200, 400, 800, 1500, 2500, 4000], intervaloMinutos: 15, chance: 80, chanceVermelho: 20 };

/** Chefões de masmorra (catacumbas e estruturas de outros mods): cobre por nível do chefão, para cada jogador. */
export const MASMORRAS_PADRAO = { moedasPorNivel: 40 };

export const COMPRADOR_PADRAO = {
  precoComum: 2, precoIncomum: 10, precoRaro: 40, precoEpico: 150,
  fracaoVenda: 0.3, bonusEncanto: 0.15, multiplicador: 1,
  limiteBaseOuro: 20, limitePorNivelOuro: 3,
};

/** Guerra dos Reinos: números que o mod lê a cada 10 s (guerra/Ajustes.java). Multiplicadores: 1 = padrão do código. */
export const GUERRA_REINOS_PADRAO = {
  custo: 1, tempoObra: 1, producao: 1, capacidade: 1, tempoTreino: 1,
  vidaPortao: 1, vidaCoracao: 1, inimigos: 1, premioInvasao: 1,
  perdaInvasaoPct: 10, autoMinutos: 5, autoCastelo: 3,
  guerra: "auto" as "auto" | "aberta" | "fechada", guerraTeste: true,
  guerraCastelo: 3, guerraMinutos: 12, saquePct: 15, escudoHoras: 12, escudoPerda: 5000,
  adormeceDias: 60,
  soldoDia: 30, pontosMax: 3, pontoRenda: 1,
  heroiVida: 1, heroiAtaque: 1, rankNoCastelo: true, escudoNovoHoras: 72,
};

/**
 * Ajustes de combate que o mod lê na hora de usar (ConfigJogo.combate): Terras Inexploradas, invocações do Invocador
 * e desafios das fendas. Os valores daqui são os mesmos do código; mudar aqui vale sem reiniciar o servidor.
 */
export const COMBATE_PADRAO = {
  expMonstrosDia: 10, expMonstrosNoite: 16, expPausaSeg: 9,
  invDanoNivelPct: 3, invDanoHabPct: 8, invGolemPct: 65, invMax: 5,
  fendaFogoSeg: 9, fendaRitualSeg: 40, fendaEspectroGolpes: 3, fendaChefeVida: 1,
  armaduraDesgastePct: 35,
};

/**
 * Volta de quem sumiu, evento da semana, desafios de grupo e abertura marcada da Guerra dos Reinos (Admin → Volta e eventos).
 * O servidor lê na hora de usar: salvar vale em até 1 minuto, sem reiniciar.
 */
export const ENGAJAMENTO_PADRAO = {
  voltaAtivo: true, voltaDias: 7, voltaXpPct: 50, voltaMoedasNivel: 30, voltaBencaoMin: 60, voltaBencaoPct: 50,
  eventoAtivo: true, eventoHorarios: "SAB 20:00", eventoDuracaoMin: 120, eventoTemas: "xp,saque,portais",
  grupoAtivo: true, grupoMonstros: 150, grupoPortais: 1, grupoXpPct: 100, grupoMoedasNivel: 40,
  reinosAbertura: "", reinosAbrirSozinho: true,
  expPremiosAtivo: true, expMarcoPontos: 500, expMarcoMoedas: 500, expMarcoXpPct: 2, expPodioMinPontos: 1000,
  expPodioMoedas1: 10000, expPodioMoedas2: 6000, expPodioMoedas3: 3000, expPodioXpPct1: 20, expPodioXpPct2: 12, expPodioXpPct3: 6,
};

/** Missões urgentes da Guilda: de quanto em quanto tempo, prazo e quanto a recompensa cresce. */
export const URGENTES_PADRAO = { ativo: true, intervaloMin: 45, duracaoMin: 20, multiplicador: 2 };

/** Falas da caixa de diálogo, por papel de NPC. {jogador} vira o nick. */
export const DIALOGOS_PADRAO: Record<string, string[]> = {
  rei: [], taverneiro: [], sacerdote: [], sabio: [], cartografo: [],
};

export const configSchema = z.object({
  progressao: z.object({
    nivelMaximo: z.number().int().min(10).max(1000),
    xpBase: z.number().min(1).max(100000),
    xpExpoente: z.number().min(1).max(4),
    xpMultiplicador: z.number().min(0).max(100),
    /** A partir deste nível cada nível custa mais: fator 1 + extra × (nível − este). */
    nivelDificil: z.number().int().min(1).max(1000).default(50),
    xpExtraPorNivel: z.number().min(0).max(10).default(0.3),
  }),
  ranks: z.array(z.object({ rank: z.enum(RANKS), nivelMin: z.number().int().min(1) })).length(7),
  morte: z.array(faixaMorte).min(1).max(10),
  ferido: z.object({
    vidaPct: z.number().min(0).max(90),
    danoPct: z.number().min(0).max(90),
  }),
  zonas: z
    .object({
      blocosPorNivel: z.number().int().min(50).max(5000),   // a cada X blocos do spawn os monstros sobem 1 nível
      nivelMax: z.number().int().min(1).max(200),
      vidaPct: z.number().min(0).max(100),                  // % de vida extra por nível
      danoPct: z.number().min(0).max(100),                  // % de dano extra por nível
      armaduraPorNivel: z.number().min(0).max(5),
      moedaChance: z.number().min(0).max(100),              // % de chance de derrubar moedas
      moedaPorNivel: z.number().min(0).max(100),            // cobre médio por nível da zona
      eliteChance: z.number().min(0).max(50).default(5),       // % de um monstro nascer Elite
      eliteNivelMin: z.number().int().min(1).max(200).default(3),
      campeaoChance: z.number().min(0).max(10).default(0.5),   // % de nascer Campeão
      campeaoNivelMin: z.number().int().min(1).max(200).default(10),
      dimensoes: z.record(z.string().regex(/^[a-z0-9_.-]+:[a-z0-9_./-]+$/), z.tuple([z.number().int().min(1).max(200), z.number().int().min(1).max(200)])).default(DIMENSOES_PADRAO),
    })
    .default({ blocosPorNivel: 250, nivelMax: 60, vidaPct: 10, danoPct: 6, armaduraPorNivel: 0.25, moedaChance: 30, moedaPorNivel: 1,
      eliteChance: 5, eliteNivelMin: 3, campeaoChance: 0.5, campeaoNivelMin: 10, dimensoes: DIMENSOES_PADRAO }),
  invasoes: z
    .object({
      ativo: z.boolean(),
      intervaloMinutos: z.number().int().min(5).max(1440),   // de quanto em quanto tempo sorteia
      chance: z.number().min(0).max(100),                    // % de chance a cada sorteio (precisa de jogador numa capital)
      ondas: z.number().int().min(1).max(10),
      monstrosBase: z.number().int().min(1).max(40),
      monstrosPorJogador: z.number().int().min(0).max(20),
      moedasPorJogador: z.number().int().min(0).max(100000),
      moedasPorAbate: z.number().int().min(0).max(10000),
      repVitoria: z.number().int().min(0).max(10000),
      repPorAbate: z.number().int().min(0).max(1000),
      monstros1: z.array(z.string().min(3).max(80)).min(1).max(30),
      monstros2: z.array(z.string().min(3).max(80)).min(1).max(30),
      monstros3: z.array(z.string().min(3).max(80)).min(1).max(30),
      chefe: z.string().min(3).max(80),
    })
    .default({ ativo: true, intervaloMinutos: 60, chance: 25, ondas: 3, monstrosBase: 6, monstrosPorJogador: 3, moedasPorJogador: 150, moedasPorAbate: 5, repVitoria: 100, repPorAbate: 5, monstros1: ["minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:husk"], monstros2: ["minecraft:zombie", "minecraft:skeleton", "minecraft:vindicator", "minecraft:pillager", "minecraft:witch"], monstros3: ["minecraft:vindicator", "minecraft:pillager", "minecraft:evoker", "minecraft:wither_skeleton"], chefe: "minecraft:ravager" }),
  chefeMundial: z
    .object({
      ativo: z.boolean(),
      horarios: z.array(z.string().regex(/^(SEG|TER|QUA|QUI|SEX|SAB|DOM|TODO) \d{1,2}:\d{2}$/, "use DIA HH:MM, ex.: SAB 20:00")).max(20),
      chefes: z.array(z.string().min(3).max(80)).min(1).max(30),
      vidaMult: z.number().min(1).max(50),
      danoMult: z.number().min(1).max(10),
      moedas: z.number().int().min(0).max(1_000_000),   // pote em cobre repartido pelo dano
      avisoMinutos: z.number().int().min(1).max(60),
      duracaoMinutos: z.number().int().min(5).max(240),
      distanciaMin: z.number().int().min(100).max(20000),
      distanciaMax: z.number().int().min(200).max(30000),
    })
    .default({ ativo: true, horarios: ["SAB 20:00"], chefes: ["mowziesmobs:frostmaw", "mowziesmobs:ferrous_wroughtnaut", "cataclysm:netherite_monstrosity", "cataclysm:ignis", "minecraft:wither"], vidaMult: 4, danoMult: 1.5, moedas: 3000, avisoMinutos: 10, duracaoMinutos: 60, distanciaMin: 400, distanciaMax: 1500 }),
  forja: z
    .object({
      anunciarAPartirDe: z.number().int().min(1).max(11),   // anuncia no chat a partir deste +N
      niveis: z
        .array(z.object({
          moedas: z.number().int().min(0).max(10_000_000),   // cobre
          material: z.string().min(3).max(80),
          qtd: z.number().int().min(0).max(64),
          chance: z.number().int().min(0).max(100),
        }))
        .length(10),
      reforja: z.object({
        moedasBase: z.number().int().min(0).max(1_000_000),  // × (raridade+1)²
        material: z.string().min(3).max(80),
        qtdBase: z.number().int().min(0).max(64),
        qtdPorRaridade: z.number().int().min(0).max(16),
      }),
    })
    .default(FORJA_PADRAO),
  floresta: z
    .object({
      ativo: z.boolean(),
      reino: z.string().min(2).max(40),
      inicio: z.number().int().min(10).max(500),       // blocos depois da borda da capital
      largura: z.number().int().min(30).max(500),
      maxMonstros: z.number().int().min(0).max(40),    // por jogador, num raio de 40 blocos
      intervaloSeg: z.number().int().min(2).max(60),
      chanceForte: z.number().int().min(0).max(100),   // % de vir da lista forte (do primeiro terço para dentro)
      escuridao: z.boolean(),
      soAPe: z.boolean(),
      monstros1: z.array(z.string().min(3).max(80)).min(1).max(30),
      monstros2: z.array(z.string().min(3).max(80)).min(1).max(30),
    })
    .default(FLORESTA_PADRAO),
  abertura: z
    .object({
      ativo: z.boolean(),
      reino: z.string().trim().min(2).max(40),      // capital onde o jogador nasce
      falas: z.array(z.string().trim().min(1).max(120)).min(1).max(12),
      musica: z.string().trim().max(80).regex(/^([a-z0-9_.-]+:[a-z0-9_./-]+)?$/, "id de som inválido").default("frxworld:abertura"),
      volume: z.number().min(0).max(2).default(1),
      pararAoNascer: z.boolean().default(true),
    })
    .default(ABERTURA_PADRAO),
  comprador: z
    .object({
      precoComum: z.number().min(0).max(100000),      // cobre por unidade, item comum
      precoIncomum: z.number().min(0).max(100000),
      precoRaro: z.number().min(0).max(100000),
      precoEpico: z.number().min(0).max(100000),
      fracaoVenda: z.number().min(0).max(1),          // do preço de venda do ferreiro/mercador
      bonusEncanto: z.number().min(0).max(2),         // por nível de encantamento
      multiplicador: z.number().min(0.1).max(10),
      limiteBaseOuro: z.number().min(0).max(100000),  // teto diário no nível 1
      limitePorNivelOuro: z.number().min(0).max(10000),
    })
    .default(COMPRADOR_PADRAO),
  banco: z
    .object({
      ativo: z.boolean(),
      taxaInicial: z.number().min(0).max(10),       // % ao dia
      aumento: z.number().min(0).max(10),           // % a mais a cada aCadaDias sem sacar
      aCadaDias: z.number().int().min(1).max(365),
      taxaMax: z.number().min(0).max(20),
      teto: z.number().int().min(0).max(100_000_000),   // cobre: acima disso não rende
      diasOffline: z.number().int().min(1).max(365),    // dias de ausência que ainda rendem
    })
    .default(BANCO_PADRAO),
  desencanto: z
    .object({
      ativo: z.boolean(),
      moedasPorNivel: z.number().int().min(0).max(10_000_000),
      multComum: z.number().min(0).max(100), multIncomum: z.number().min(0).max(100), multRaro: z.number().min(0).max(100),
      multMuitoRaro: z.number().min(0).max(100), multTesouro: z.number().min(0).max(100),
      xpBase: z.number().int().min(0).max(100), xpPorNivel: z.number().min(0).max(100), xpMax: z.number().int().min(0).max(100),
      chance4: z.number().int().min(1).max(100), chance5: z.number().int().min(1).max(100),
      runa1: z.number().int().min(0).max(10_000_000).default(1000), runa2: z.number().int().min(0).max(10_000_000).default(2500), runa3: z.number().int().min(0).max(10_000_000).default(5000),
    })
    .default(DESENCANTO_PADRAO),
  feiticeiro: z
    .object({
      ativo: z.boolean(),
      moedasPorNivel: z.number().int().min(0).max(10_000_000),
      expoente: z.number().min(1).max(3),
      multComum: z.number().min(0).max(100), multIncomum: z.number().min(0).max(100), multRaro: z.number().min(0).max(100),
      multMuitoRaro: z.number().min(0).max(100), multTesouro: z.number().min(0).max(100),
      xpBase: z.number().int().min(0).max(100), xpPorNivel: z.number().min(0).max(100), xpMax: z.number().int().min(0).max(100),
      limiteDiario: z.number().int().min(1).max(100),
      precos: z.record(z.string().regex(/^[a-z0-9_.-]+:[a-z0-9_./-]+$/, "id de encantamento inválido"), z.number().int().min(0).max(10_000_000)).default({ "minecraft:swift_sneak": 1000 }),
    })
    .default(FEITICEIRO_PADRAO),
  portais: z
    .object({
      moedasPorRank: z.array(z.number().int().min(0).max(10_000_000)).length(7),
      intervaloMinutos: z.number().int().min(1).max(1440).default(15),   // entre tentativas de abrir portal
      chance: z.number().int().min(0).max(100).default(80),              // % de cada tentativa abrir
      chanceVermelho: z.number().int().min(0).max(100).default(20),      // % de o portal sair vermelho (sem saída, paga em dobro)
    })
    .default(PORTAIS_PADRAO),
  masmorras: z.object({ moedasPorNivel: z.number().int().min(0).max(1_000_000) }).default(MASMORRAS_PADRAO),
  dialogos: z.record(z.string(), z.array(z.string().trim().min(1).max(200)).max(12)).default(DIALOGOS_PADRAO),
  urgentes: z
    .object({
      ativo: z.boolean(),
      intervaloMin: z.number().int().min(5).max(1440),
      duracaoMin: z.number().int().min(3).max(240),
      multiplicador: z.number().min(1).max(10),
    })
    .default(URGENTES_PADRAO),
  guerraReinos: z
    .object({
      custo: z.number().min(0.1).max(10), tempoObra: z.number().min(0.01).max(10), producao: z.number().min(0.1).max(20),
      capacidade: z.number().min(0.1).max(20), tempoTreino: z.number().min(0.01).max(10),
      vidaPortao: z.number().min(0.1).max(20), vidaCoracao: z.number().min(0.1).max(20),
      inimigos: z.number().min(0.2).max(5), premioInvasao: z.number().min(0).max(20),
      perdaInvasaoPct: z.number().min(0).max(50), autoMinutos: z.number().int().min(1).max(240), autoCastelo: z.number().int().min(1).max(15),
      guerra: z.enum(["auto", "aberta", "fechada"]), guerraTeste: z.boolean(),
      guerraCastelo: z.number().int().min(1).max(15), guerraMinutos: z.number().int().min(3).max(60),
      saquePct: z.number().min(0).max(50), escudoHoras: z.number().int().min(0).max(168), escudoPerda: z.number().min(0).max(1_000_000_000),
      adormeceDias: z.number().int().min(1).max(3650),
      soldoDia: z.number().min(0).max(1000).default(30), pontosMax: z.number().int().min(0).max(17).default(3), pontoRenda: z.number().min(0).max(50).default(1),
      heroiVida: z.number().min(0.25).max(10).default(1), heroiAtaque: z.number().min(0.25).max(10).default(1),
      rankNoCastelo: z.boolean().default(true), escudoNovoHoras: z.number().int().min(0).max(720).default(72),
    })
    .default(GUERRA_REINOS_PADRAO),
  combate: z
    .object({
      expMonstrosDia: z.number().int().min(0).max(60), expMonstrosNoite: z.number().int().min(0).max(60), expPausaSeg: z.number().min(1).max(120),
      invDanoNivelPct: z.number().min(0).max(15), invDanoHabPct: z.number().min(0).max(30), invGolemPct: z.number().min(10).max(200), invMax: z.number().int().min(1).max(20),
      fendaFogoSeg: z.number().min(3).max(60), fendaRitualSeg: z.number().int().min(10).max(300), fendaEspectroGolpes: z.number().int().min(1).max(10), fendaChefeVida: z.number().min(0.2).max(10),
      armaduraDesgastePct: z.number().min(5).max(100).default(35),
    })
    .default(COMBATE_PADRAO),
  engajamento: z
    .object({
      voltaAtivo: z.boolean(),
      voltaDias: z.number().int().min(2).max(90),
      voltaXpPct: z.number().min(0).max(500),
      voltaMoedasNivel: z.number().min(0).max(10000),
      voltaBencaoMin: z.number().int().min(0).max(600),
      voltaBencaoPct: z.number().min(0).max(300),
      eventoAtivo: z.boolean(),
      eventoHorarios: z.string().trim().regex(/^(SEG|TER|QUA|QUI|SEX|SAB|DOM) \d{1,2}:\d{2}(\s*,\s*(SEG|TER|QUA|QUI|SEX|SAB|DOM) \d{1,2}:\d{2})*$/, "use DIA HH:MM, ex.: SEX 20:00 (vários separados por vírgula)"),
      eventoDuracaoMin: z.number().int().min(30).max(360),
      eventoTemas: z.string().trim().regex(/^(xp|saque|portais)(\s*,\s*(xp|saque|portais))*$/, "use xp, saque e/ou portais, separados por vírgula"),
      grupoAtivo: z.boolean(),
      grupoMonstros: z.number().int().min(10).max(5000),
      grupoPortais: z.number().int().min(1).max(20),
      grupoXpPct: z.number().min(0).max(500),
      grupoMoedasNivel: z.number().min(0).max(10000),
      reinosAbertura: z.string().trim().regex(/^$|^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/, "use AAAA-MM-DD HH:MM, ex.: 2026-12-12 20:00 (vazio = sem data)"),
      reinosAbrirSozinho: z.boolean(),
      expPremiosAtivo: z.boolean().default(true),
      expMarcoPontos: z.number().int().min(50).max(100000).default(500),
      expMarcoMoedas: z.number().int().min(0).max(1000000).default(500),
      expMarcoXpPct: z.number().min(0).max(100).default(2),
      expPodioMinPontos: z.number().int().min(0).max(1000000).default(1000),
      expPodioMoedas1: z.number().int().min(0).max(10000000).default(10000),
      expPodioMoedas2: z.number().int().min(0).max(10000000).default(6000),
      expPodioMoedas3: z.number().int().min(0).max(10000000).default(3000),
      expPodioXpPct1: z.number().min(0).max(500).default(20),
      expPodioXpPct2: z.number().min(0).max(500).default(12),
      expPodioXpPct3: z.number().min(0).max(500).default(6),
    })
    .default(ENGAJAMENTO_PADRAO),
  taverna: z
    .object({
      nome: z.string().trim().min(1).max(32),
      falas: z.array(z.string().trim().min(1).max(160)).min(1).max(12),
    })
    .default({ nome: "Taverneiro", falas: ["Bem-vindo, {jogador}! Dê uma olhada no quadro de missões."] }),
});

export type ConfigJogo = z.infer<typeof configSchema>;

export const CONFIG_PADRAO: ConfigJogo = {
  progressao: { nivelMaximo: 100, xpBase: 100, xpExpoente: 1.5, xpMultiplicador: 1, nivelDificil: 50, xpExtraPorNivel: 0.3 },
  ranks: [
    { rank: "F", nivelMin: 1 },
    { rank: "E", nivelMin: 10 },
    { rank: "D", nivelMin: 20 },
    { rank: "C", nivelMin: 35 },
    { rank: "B", nivelMin: 50 },
    { rank: "A", nivelMin: 70 },
    { rank: "S", nivelMin: 90 },
  ],
  morte: [
    { ate: 10, xpPct: 0, podePerderNivel: false, durabilidadePct: 0, feridoMin: 0 },
    { ate: 30, xpPct: 5, podePerderNivel: false, durabilidadePct: 0, feridoMin: 2 },
    { ate: 60, xpPct: 10, podePerderNivel: false, durabilidadePct: 10, feridoMin: 5 },
    { ate: 90, xpPct: 15, podePerderNivel: true, durabilidadePct: 15, feridoMin: 10 },
    { ate: 1000, xpPct: 20, podePerderNivel: true, durabilidadePct: 20, feridoMin: 15 },
  ],
  ferido: { vidaPct: 20, danoPct: 20 },
  invasoes: { ativo: true, intervaloMinutos: 60, chance: 25, ondas: 3, monstrosBase: 6, monstrosPorJogador: 3, moedasPorJogador: 150, moedasPorAbate: 5, repVitoria: 100, repPorAbate: 5, monstros1: ["minecraft:zombie", "minecraft:skeleton", "minecraft:spider", "minecraft:husk"], monstros2: ["minecraft:zombie", "minecraft:skeleton", "minecraft:vindicator", "minecraft:pillager", "minecraft:witch"], monstros3: ["minecraft:vindicator", "minecraft:pillager", "minecraft:evoker", "minecraft:wither_skeleton"], chefe: "minecraft:ravager" },
  chefeMundial: { ativo: true, horarios: ["SAB 20:00"], chefes: ["mowziesmobs:frostmaw", "mowziesmobs:ferrous_wroughtnaut", "cataclysm:netherite_monstrosity", "cataclysm:ignis", "minecraft:wither"], vidaMult: 4, danoMult: 1.5, moedas: 3000, avisoMinutos: 10, duracaoMinutos: 60, distanciaMin: 400, distanciaMax: 1500 },
  forja: FORJA_PADRAO,
  floresta: FLORESTA_PADRAO,
  zonas: { blocosPorNivel: 250, nivelMax: 60, vidaPct: 6, danoPct: 3.5, armaduraPorNivel: 0.2, moedaChance: 30, moedaPorNivel: 1,
    eliteChance: 5, eliteNivelMin: 3, campeaoChance: 0.5, campeaoNivelMin: 10, dimensoes: DIMENSOES_PADRAO },
  abertura: ABERTURA_PADRAO,
  comprador: COMPRADOR_PADRAO,
  banco: BANCO_PADRAO,
  desencanto: DESENCANTO_PADRAO,
  feiticeiro: FEITICEIRO_PADRAO,
  portais: PORTAIS_PADRAO,
  masmorras: MASMORRAS_PADRAO,
  dialogos: DIALOGOS_PADRAO,
  urgentes: URGENTES_PADRAO,
  guerraReinos: GUERRA_REINOS_PADRAO,
  combate: COMBATE_PADRAO,
  engajamento: ENGAJAMENTO_PADRAO,
  taverna: {
    nome: "Bartolomeu",
    falas: [
      "Bem-vindo, {jogador}! O quadro está cheio de trabalho hoje.",
      "Mais um aventureiro com sede de glória... Dê uma olhada no quadro.",
      "Dizem que os mortos andam pelas estradas à noite. A Guilda paga bem por isso.",
      "Senta, descansa. Mas não esquece de pagar a próxima rodada, {jogador}.",
    ],
  },
};

const CHAVE = "jogo";

export async function lerConfig(): Promise<ConfigJogo> {
  const linha = await prisma.configuracao.findUnique({ where: { chave: CHAVE } });
  const dados = configSchema.safeParse(linha?.valor);
  return dados.success ? dados.data : CONFIG_PADRAO;
}

export async function salvarConfig(config: ConfigJogo) {
  const valor = configSchema.parse(config) as unknown as Prisma.InputJsonValue;
  await prisma.configuracao.upsert({
    where: { chave: CHAVE },
    update: { valor },
    create: { chave: CHAVE, valor },
  });
}

/** XP para passar do nível N ao próximo: base × N ^ expoente, e acima do nível difícil × (1 + extra × (N − nível difícil)). */
export function fatorAlto(p: { nivelDificil?: number; xpExtraPorNivel?: number }, nivel: number) {
  const l = p.nivelDificil ?? 50, extra = p.xpExtraPorNivel ?? 0.3;
  return nivel > l ? 1 + extra * (nivel - l) : 1;
}
export function xpParaProximo(c: ConfigJogo, nivel: number) {
  return Math.max(1, Math.round(c.progressao.xpBase * Math.pow(nivel, c.progressao.xpExpoente) * fatorAlto(c.progressao, nivel)));
}

export function rankDoNivel(c: ConfigJogo, nivel: number) {
  let atual: string = "F";
  for (const r of c.ranks) if (nivel >= r.nivelMin) atual = r.rank;
  return atual;
}
