import type { Metadata } from "next";
import { dadosPublicos } from "@/lib/publico";
import { NOTAS } from "@/lib/notas";
import { lerConfig } from "@/lib/config-jogo";
import { livros } from "@/lib/livros";
import { paginaExpedicoes } from "@/lib/expedicoes";
import { Casca, Miolo } from "@/components/publico/casca";
import { SecaoAgora, SecaoCronicas } from "@/components/publico/blocos";
import { ChamadaEntrar, ExpedicaoAoVivo, Explorar, Heroi, Pilares } from "@/components/publico/inicio";

export const dynamic = "force-dynamic";

export const metadata: Metadata = {
  title: { absolute: "FRX-WORLD · Servidor de Minecraft MMORPG e RPG (modpack Forge 1.20.1)" },
  alternates: { canonical: "/" },
};

/** Dados estruturados (schema.org) para o Google entender que é um jogo/servidor de Minecraft RPG. */
const ESQUEMA = {
  "@context": "https://schema.org",
  "@graph": [
    { "@type": "WebSite", "@id": "https://craft.frgomes.com.br/#site", url: "https://craft.frgomes.com.br", name: "FRX-WORLD", inLanguage: "pt-BR",
      description: "Servidor brasileiro de Minecraft MMORPG e RPG com modpack Forge 1.20.1." },
    { "@type": "VideoGame", name: "FRX-WORLD", url: "https://craft.frgomes.com.br", inLanguage: "pt-BR",
      genre: ["MMORPG", "RPG", "Fantasia"], gamePlatform: "PC", playMode: "MultiPlayer", applicationCategory: "Game",
      description: "Modpack e servidor de Minecraft MMORPG: 13 classes, raças, Guilda com ranks de F a S, reinos com NPCs, chefes, Torre Infinita, duelos X1 e expedições que se renovam.",
      isBasedOn: { "@type": "VideoGame", name: "Minecraft: Java Edition" },
      author: { "@type": "Person", name: "Flavio Gomes", url: "https://frgomes.com.br" } },
  ],
};

const DIAS: Record<string, string> = { SEG: "segunda", TER: "terça", QUA: "quarta", QUI: "quinta", SEX: "sexta", SAB: "sábado", DOM: "domingo" };
const SEMANA = ["domingo", "segunda", "terça", "quarta", "quinta", "sexta", "sábado"];

/** Faixa da agenda: evento fixo da semana e a abertura marcada da Guerra dos Reinos (Admin → Volta e eventos). */
async function Agenda() {
  const c = await lerConfig().catch(() => null);
  const e = c?.engajamento;
  if (!e) return null;
  const itens: string[] = [];
  const m = /^(\d{4})-(\d{2})-(\d{2}) (\d{2}):(\d{2})$/.exec(e.reinosAbertura ?? "");
  if (m) {
    const quando = new Date(`${m[1]}-${m[2]}-${m[3]}T${m[4]}:${m[5]}:00-03:00`);
    if (quando.getTime() > Date.now()) {
      const dia = SEMANA[new Date(`${m[1]}-${m[2]}-${m[3]}T12:00:00-03:00`).getUTCDay()];
      itens.push(`⚔ A Guerra dos Reinos abre ${dia}, ${m[3]}/${m[2]} às ${m[4]}:${m[5]}: cada jogador vai ter o próprio reino.`);
    }
  }
  if (e.eventoAtivo) {
    const horas = e.eventoHorarios.split(",").map((h) => h.trim().split(/\s+/)).filter((p) => DIAS[p[0]]).map((p) => `${DIAS[p[0]]} às ${p[1]}`);
    if (horas.length) itens.push(`🎉 Evento da semana ${/^(sábado|domingo)/.test(horas[0]) ? "todo" : "toda"} ${horas.join(" e ")}: XP em dobro, saque em dobro ou Noite dos Portais, um tema por semana.`);
  }
  if (!itens.length) return null;
  return (
    <section className="rounded-xl border border-ouro-escuro/50 bg-pedra-900/80 px-4 py-3 text-sm text-pergaminho">
      {itens.map((t) => <p key={t} className="py-0.5">{t}</p>)}
    </section>
  );
}

export default async function Inicio() {
  const [dados, biblioteca, exp] = await Promise.all([
    dadosPublicos().catch(() => null),
    livros().catch(() => []),
    paginaExpedicoes().catch(() => null),
  ]);
  return (
    <Casca pagina="inicio" inicial={dados}>
      <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(ESQUEMA) }} />
      <Heroi />
      <Miolo>
        <Agenda />
        <ExpedicaoAoVivo atual={exp?.atual ?? null} agora={exp?.agora ?? Date.now()} />
        <SecaoAgora />
        <Pilares />
        <Explorar ultima={NOTAS[0] ? { versao: NOTAS[0].versao, titulo: NOTAS[0].titulo } : null} livros={biblioteca.length} />
        <div>
          <SecaoCronicas limite={4} />
          <p className="mt-3 text-right"><a href="/aventureiros#cronicas" className="text-sm text-ouro-escuro hover:text-ouro">Ver todas as crônicas →</a></p>
        </div>
        <ChamadaEntrar />
      </Miolo>
    </Casca>
  );
}
