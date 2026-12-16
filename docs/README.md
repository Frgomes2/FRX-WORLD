# FRX-WORLD — Documentação (índice principal)

> Modpack MMORPG para **Minecraft 1.20.1 / Forge 47.4.10**, com core mod próprio (`frxworld`) e painel administrativo em Next.js.
> Versão atual do core mod: **4.0.6**. Regra: cada atualização comum soma 1 no último número (0.41.8 → 0.41.9 → 0.42.0); só uma mudança muito grande abre uma versão cheia (1.0.0). As notas do site (`painel/src/lib/notas.ts`) levam o mesmo número.

Este é o ponto de entrada de toda a documentação. Cada arquivo cobre um assunto; comece por aqui e siga os links.

## Mapa da documentação

| # | Documento | Para que serve |
|---|---|---|
| 00 | [Instalação do zero](00-instalacao.md) | Pré-requisitos e passo a passo para montar banco, painel, core mod, servidor e pack |
| 01 | [Visão geral](01-visao-geral.md) | O que é o FRX-WORLD, pilares de design e a cadeia de sistemas |
| 02 | [Arquitetura](02-arquitetura.md) | Pastas do repositório, pacotes do mod, rede, painel, banco e integrações |
| 03 | [Operação](03-operacao.md) | Atalhos de ligar/desligar, compilação, pack (packwiz), versões, sincronização |
| 04 | [Comandos](04-comandos.md) | Todos os comandos de jogador e de admin (`/frx ...`) |
| 05 | [Painel administrativo](05-painel.md) | Menus do painel, o que cada tela faz, rotas de API |
| 06 | [Mods externos](06-mods-externos.md) | Mods do pack, dependências e a Fase 2 (FTB Quests, Apothic, dimensões) |
| 07 | [Changelog](07-changelog.md) | Histórico de versões do core mod |
| 08 | [Jogar com amigos](08-jogar-com-amigos.md) | Servidor no seu PC + túnel playit.gg, kit do amigo, convites e painel para outros admins (Cloudflare Tunnel) |

### Sistemas de jogo (`sistemas/`)

Na ordem da cadeia de progressão:

| Sistema | Documento |
|---|---|
| Raças (16 raças, principal + secundária) | [sistemas/racas.md](sistemas/racas.md) |
| Classes, habilidades, Despertar, Sombras e talentos | [sistemas/classes-habilidades.md](sistemas/classes-habilidades.md) |
| Atributos (Apothic), forja e equipamentos | [sistemas/atributos-forja.md](sistemas/atributos-forja.md) |
| Progressão, zonas, dimensões e monstros com rank | [sistemas/progressao-zonas.md](sistemas/progressao-zonas.md) |
| Volta de quem sumiu, evento da semana, desafios de grupo e abertura marcada dos reinos | [sistemas/engajamento.md](sistemas/engajamento.md) |
| Quests: FTB Quests, marcos, taverna e campanhas | [sistemas/quests.md](sistemas/quests.md) |
| Discos de música e o Mercador de Discos | [sistemas/discos.md](sistemas/discos.md) |
| Até 3 personagens por conta: escolha, troca e o que é da conta | [sistemas/personagens.md](sistemas/personagens.md) |
| Reinos, NPCs, reputação e waystones | [sistemas/reinos.md](sistemas/reinos.md) |
| Dungeons, masmorras e chefes | [sistemas/dungeons-chefes.md](sistemas/dungeons-chefes.md) |
| Economia, moedas, lojas e banco | [sistemas/economia.md](sistemas/economia.md) |
| Imersão: Sistema, Guilda, habilidade única/suprema, nomeação, NPCs reativos, portais e bestiário | [sistemas/imersao.md](sistemas/imersao.md) |
| Aventura: história principal, temporadas, procurados, Torre Infinita, eventos do céu e mapas do tesouro | [sistemas/aventura.md](sistemas/aventura.md) |
| Terras Inexploradas: mundo de expedição renovado a cada 2 dias | [sistemas/expedicao.md](sistemas/expedicao.md) |
| X1: duelo combinado em arena (regras, aposta, plateia, placar) | [sistemas/x1.md](sistemas/x1.md) |
| Guerra dos Reinos: o reino de cada jogador na Terra dos Reinos, com exército, invasões, guerra entre reinos e pontos de recurso (em testes fechados) | [sistemas/guerra-dos-reinos.md](sistemas/guerra-dos-reinos.md) · [o que falta para abrir e material da 4.0.0](sistemas/guerra-dos-reinos-lancamento.md) |
| Códex de Armas: armas únicas criadas no painel, com total no mundo, evolução e aparência própria | [sistemas/codex-armas.md](sistemas/codex-armas.md) |
| Códex de Criaturas: chefes e monstros criados no painel, com golpes, lugares, recompensas e skin própria | [sistemas/codex-criaturas.md](sistemas/codex-criaturas.md) |
| Contratos diários e semanais da Guilda, coleção de criaturas e chefões, clãs (FTB Teams) no site | [sistemas/contratos-colecao-clas.md](sistemas/contratos-colecao-clas.md) |
| Costureira: bolsos na calça (até 12 espaços a mais de inventário) | [sistemas/costureira.md](sistemas/costureira.md) |
| Áreas protegidas, Labirinto do Dragão, reequipar ao pegar o túmulo e limpeza do chão | [sistemas/protecao-labirinto.md](sistemas/protecao-labirinto.md) |
| Terrenos: compra de áreas pelo mapa, com proteção, permissões e limite por rank | [sistemas/terrenos.md](sistemas/terrenos.md) |
| Mercado entre jogadores: Leiloeiro, anúncios a preço fixo, taxa e recebimento no balcão | [sistemas/mercado.md](sistemas/mercado.md) |
| Mesa de Triagem: guardar nos baús certos, buscar, pegar e craftar com o que está guardado | [sistemas/mesa-triagem.md](sistemas/mesa-triagem.md) |
| Testes automáticos com jogadores falsos (rodam sozinhos depois de ligar) | [sistemas/testes-automaticos.md](sistemas/testes-automaticos.md) |

## A cadeia de sistemas

```
Raças → Classes → Atributos → Talentos → Forja → Equipamentos
      → Dimensões → Quests → Reinos → Taverna → Economia / Reputação
```

O **FTB Quests** é a espinha dorsal da campanha. Os reis contam a história política e a taverna fornece os contratos repetíveis.

## Convenções desta documentação

- Idioma: português (pt-BR). Nomes de classes e pacotes Java aparecem como estão no código.
- Pacote base do mod: `br.com.frxcode.frxworld` (caminhos curtos como `racas/DefRacas.java` partem daí).
- Comandos de admin começam com `/frx`. Os de jogador têm nome próprio (`/raca`, `/banco`, `/sombra`...).
- Números de balanceamento citados aqui refletem o código da versão indicada no topo. Ao mudar o código, atualize o documento do sistema e o [changelog](07-changelog.md).
- Documento de design original (visão completa, em PDF): [FRX-WORLD_Documento_de_Design.pdf](FRX-WORLD_Documento_de_Design.pdf).

## Como manter

1. Mudou um sistema → atualize o arquivo dele em `sistemas/`.
2. Criou um comando → adicione em [04-comandos.md](04-comandos.md).
3. Nova tela no painel → [05-painel.md](05-painel.md).
4. Nova versão do mod → linha nova no [07-changelog.md](07-changelog.md) e a versão no topo deste índice.
