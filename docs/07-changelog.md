# 07 — Changelog do core mod

[← Índice](README.md)

Formato: versão, depois o que entrou. A versão do mod fica em `core-mod/gradle.properties`.

> **Situação dos testes (10/11/2026):** a última versão compilada e testada no PC é a **0.33.0** (`pack/mods/frxworld-0.33.0.jar`). As versões **0.34 a 0.40** ainda não rodaram no jogo. O roteiro de teste está no checklist "FRX-WORLD — Checklist de testes".

## 4.1.6 (17/12)

- **Capitais sem estrago**: `Populacao.semEstragoNaCapital` (nega `EntityMobGriefingEvent` na capital + 8 blocos) e `semExplosaoNaCapital` (tira da explosão os blocos da capital); `cataclysm-common.toml` com `ignore_mobgriefing = false` em todos os chefes. Lubelius: ~320 blocos quebrados por chefe hoje restaurados com setblock a partir do backup das 5h (comparando `r.3.2`/`r.3.3`); a waystone do centro volta pelo `frx waystones refazer`.
- **Chefe de masmorra só na altura dela** (`ChefesMasmorra.masmorra(nv,x,y,z)`): o registro de chefe de masmorra (ORIGEM no aparecer, morte no `aoMorrer`) passa a exigir a altura do salão (y da linha de `frx_masmorras` + o 6º campo; vale de 120 abaixo a 30 acima). Chefes testados em 16/12 perto do spawn (y -100 e 191) tinham virado chefes de `lubelius-abismo` e renasciam todo dia no céu de Lubelius; as entradas foram tiradas do `frx_chefes_masmorra.json` e as criaturas removidas.
- **Capital sem bichos da água** (`Populacao.semMonstros`/`limparCidade`): WATER_CREATURE, WATER_AMBIENT e UNDERGROUND_WATER_CREATURE também não nascem e são retirados.
- **Barra do chefe de masmorra só perto** (`ChefesMasmorra.barrasPerto`): para chefes com `frx_origem`, os `ServerBossEvent` achados por reflexão nos campos da entidade só ficam com jogadores a até 64 blocos e 24 de altura (o Ignis embaixo de Lubelius aparecia na praça).
- **Mods novos**: When Dungeons Arise: Seven Seas, Marium's Soulslike Weaponry, Valhelsia Structures (+ Valhelsia Core), Kobolds, Deep Aether, Aether: Lost Content, The Aether: Redux (+ AeroBlender), Galosphere (+ Lithostitched), Hybrid Aquatic 1.5.0 (fixado: a 1.6 pede mundo novo), Rotten Creatures (+ Platform), The Bumblezone, End's Delight 2.5.1 (fixado: a 2.6 quebra a compatibilidade do Fossils and Archeology); AttributeFix e Ranged Weapon API vieram como dependências. Moog's Soaring Structures saiu na hora (pede Moog's Structure Lib 4.1+; a nossa é 3.4.2 e serve aos outros três Moog). Traduções em `frxtraducao`.

## 4.1.5 (17/12)

- **Pokébola perdida volta pelo Treinador** (`criaturas/Pokebola`, `cliente/TelaPokebola`): menu lista as pokébolas (nº, conteúdo, se está com o jogador) e "Pegar de volta" (grátis, `RECUPERAR`) para as que não estão no inventário. Registro `frx_pokebolas.json` espelhado pela pokébola nas mãos do dono (`inventoryTick`, a cada 2 s); `frx_versao` no item invalida a cópia antiga (some no inventário, no chão, em container aberto ou ao usar). Biblioteca e `sistemas/aventura.md` atualizados.

## 4.1.4 (17/12)

- **Chefe mundial órfão** (`eventos/ChefeMundial.aoCarregar`): o estado do evento fica só na memória; com um reinício durante o evento o chefe ficava no mundo sem prazo para fugir (um Ignis Chefe Mundial andou até perto de Lubelius e foi morto à mão em 17/12). Agora qualquer entidade com a tag `frx_chefe_mundial` que não seja o chefe atual é cancelada ao entrar no mundo; `chefe` passa a ser definido antes do `addFreshEntity`.
- **Chefes fora das capitais** (`reinos/Populacao.devolverChefe`, chamado pela limpeza da cidade): fora de invasão, chefe mundial do evento atual volta para onde surgiu (`ChefeMundial.ondeSurgiu`), sobra de evento some; chefe de masmorra com `frx_origem` volta ao salão se subiu > 12 blocos ou se afastou > 64 (a luta na masmorra embaixo da capital segue); chefe de mod solto (tag de chefe, sem `frx_`) some. Eventos do FRX e domados ficam.

## 4.1.3 (16/12)

- **Revanche do Vegeta só se pedir** (`aventura/Vegeta.java`): com só veteranos na arena (`jaVenceu`: `c:vegeta` > 0 ou Saiyajin liberado) a luta não começa; o Vegeta avisa uma vez por visita e a luta começa quando um deles fica agachado 5 s no santuário. Novato na arena inicia a luta para todos. Biblioteca (Templo Karin) e `sistemas/aventura.md` atualizados.

## 4.1.2 (16/12)

- **Queda não tira pontos na expedição** (`lib/expedicoes.ts` `pontuar`, `Expedicao.pontos`): o termo das mortes saiu da conta do ranking e dos prêmios; a linha "Cada queda" saiu da página /expedicoes. As mortes continuam contadas nas fichas. "Bom saber" corrigido para a borda de 2000 blocos para cada lado.
- **Bússola do Explorador no mercador** (`reinos/Lojas.mercador`): 20 ouro (2000 cobre), fixa como o Radar do Dragão, só para nível ≥ `nivelMinDoRank(1)` (Rank E).

## 4.1.1 (16/12)

- **Bússolas** (Explorer's Compass e Nature's Compass; o Compass to Map não existe mais no Modrinth e o packwiz pôs o Map Compass, tirado na hora — `index.toml` e hash do `pack.toml` corrigidos à mão) e **trava por rank** (`aventura/Bussolas.java`): Bússola do Explorador exige Rank E (`RightClickItem` cancelado); a cada segundo, bússola buscando ou apontando para estrutura com `nivelRecomendado` (Chefes de mods, `Externos.nivelEstrutura`) acima do nível máximo do rank volta a parada (`State` 0) com aviso do rank necessário. Estrutura não cadastrada é livre; biomas livres.

## 4.1.0 (16/12)

- **Pódio das expedições** (`Expedicao.premiarFim`): o prêmio de fechamento passou a ser só do 1º, 2º e 3º do ranking (mesma ordem do site: pontos, empate por área; mínimo `expPodioMinPontos` 1000), com `expPodioMoedas1..3` (100, 60 e 30 ouro) e `expPodioXpPct1..3` (20, 12 e 6% da XP do nível). Anúncio no chat e no Discord. Os marcos a cada 500 pontos continuam para todos. Saíram `expFinalMinPontos`, `expFinalMoedas` e `expFinalXpPct`.

## 4.0.9 (16/12)

- **Prêmios das expedições** (`Expedicao.pagarMarcos`, `premiarFim`, `pagarPendente`): pontos com a mesma conta do ranking do site (os pesos de `expedicao_pesos` vão junto na config de jogo como `expedicaoPesos`). A cada `expMarcoPontos` (500) pontos: `expMarcoMoedas` (500 cobre = 5 ouro) e `expMarcoXpPct` (2%) da XP do nível, conferido a cada minuto (`marcos` na ficha). No fechamento, quem tem `expFinalMinPontos` (1000) ou mais ganha `expFinalMoedas` (10000 = 100 ouro) e `expFinalXpPct` (20%); marcos não pagos entram junto. Quem está fora recebe ao entrar (`frx_expedicao_premios.json`). Painel: Engajamento → Prêmios das expedições; site: quadro de prêmios em /expedicoes; Biblioteca: página Prêmios.

## 4.0.8 (16/12)

- **Expedições de 4000 × 4000 por 7 dias** (`Expedicao`): `RAIO_GRANDE` 2000, `DIAS` 7, grade de estruturas extras 12×12, áreas grandes em `BASE_GRANDE` 400000 a cada `ESPACO_GRANDE` 10000, `raio(n)` por área e `grandeDesde` no estado (a #12 antiga, já pré-gerada pequena, foi descartada; a #12 grande foi aberta em 16/12 com `/expedicao trocar`, sem pré-geração, que roda com o servidor vazio). `escolherCentro` amostra pelo raio da área. Textos do site, Biblioteca e docs atualizados.
- **Traduções** (+1.095 linhas em `frxtraducao`): Paraglider, Simply Swords (sem as telas de configuração) e Let's Do Vinery. Ribbits e Immersive Armors já vêm com pt_br.
- **Paraglider sem Recipientes de Coração** (`heartContainers = false`): +20 corações furariam a vida por nível.

## 4.0.7 (16/12)

- **Mods novos** (`pack/pendentes.txt`): Paraglider, Ribbits, Sparse Structures, Simply Swords, Immersive Armors, Let's Do Vinery. Detalhes em `docs/06-mods-externos.md`.

## 4.0.6 (16/12)

- **Chefes dos mods novos nas fendas** (`Fenda.CHEFES_DE_MOD`): grupo F–E + `friendsandfoes:wildfire`, `meetyourfight:bellringer`; D–C + `block_factorys_bosses:yeti`, `block_factorys_bosses:underworld_knight`, `meetyourfight:dame_fortuna`; B+ + `bosses_of_mass_destruction:obsidilith`, `meetyourfight:rosalyne`, `crazysnakes:ender_reaper`. Ficaram fora os que voam, nadam ou cavam (Kraken, Ashlord, Lich, Flor do Vazio, Manopla, Serpente da Areia, Mandíbula do Pântano, Tirano dos Céus, Marti).
- **Traduções** (`frxtraducao/lang/pt_br.json`, +1.261 linhas): Bosses'Rise, Camps. Castles. Carriages., Bosses of Mass Destruction (sem as telas de configuração), Meet Your Fight, Thorm's Bosses e Small Ships. Os outros mods de 16/12 já vêm com pt_br.
- **Biblioteca** (`livros.ts`, Portais e Chefes): lista os chefes novos das fendas.
- **Sugestões de chefes e estruturas** (`painel/src/lib/externos.ts`): 19 chefes e 18 estruturas dos mods de 16/12, com nível pela vida base lida no servidor (`attribute ... max_health base get`): Sirok 150, Skor 250, Helvar 250, Ashlord 250, Nerakyss 500, Manopla 250, Obsidilito 300, Lich 300, Flor do Vazio 350, Mandíbula 100, Sineiro 200, Dama Fortuna 300, Rosalyne 500, Ceifador 240, Thorm XXL 500, Tirano 800, Marti 870, Fogo Selvagem 120. Entram no banco pelo botão de carregar sugestões em **Chefes de mods** (não mexe nos já cadastrados).

## 4.0.5 (16/12)

- **Invasão não mira jogador novo** (`Invasoes.aCadaTick`): o sorteio do alvo (o lugar onde a horda começa) ignora jogadores abaixo do nível 10. Em 15/12 o MrPatrickVrau, nível 1, entrou em Lubelius e um minuto depois a invasão começou no ponto de nascimento dele; morreu 4 vezes em 3 minutos e saiu. Os invasores continuam podendo atacar qualquer um (decisão do Flavio).
- **Mods novos** (`pack/pendentes.txt`, 12): Bosses'Rise, Camps. Castles. Carriages., Bosses of Mass Destruction (Forge), Meet Your Fight, Thorm's Bosses, Friends&Foes, Enderman Overhaul, Upgrade Aquatic, Small Ships, Exposure, Emotecraft. Create: Steam 'n' Rails saiu no mesmo dia: a 1.7.4-beta escolhida pelo packwiz derrubava o início (`NoClassDefFoundError: com/simibubi/create/foundation/utility/Lang`, incompatível com o Create 6.0.8); arquivos guardados em `backups/mods-removidos/`. Lista e cuidados em `docs/06-mods-externos.md`. Caravans ficou de fora por enquanto: só existe no CurseForge e não dá para saber se o download automático é liberado.

## 4.0.4 (10/12)

- **Limpeza não leva item perto de jogador** (`Limpeza`): item no chão a até 24 blocos de um jogador não é apagado. Em 12/12, às 09:15, a limpeza apagou 39 itens enquanto o Flavio recuperava o túmulo (anéis, colar, luva, escudo de energia, mochila e parte do inventário). Itens devolvidos na hora pela ficha da morte do mod Gravestone (`deaths/<uuid>/<id>.dat`, um `give` por item com o NBT original) e a mochila pelo backup do Traveler's Backpack (`/tb restore Frgomes travelersbackpack.standard_12.12.2026-09.08.59.dat`).
- **Fenda: onda do altar travada** (`Fenda`, ondas do altar): monstro vivo da onda a mais de 32 blocos do altar é teleportado para o chão da câmara. Em 10/12, na fenda vermelha Rank D do Flavio, dois Evocadores da onda fugiram para 60 blocos do altar, a onda nunca acabava e a Chave do Selo não aparecia; resolvido na hora com `kill` nos dois.

## 4.0.3 (10/12)

- **NPC Feiticeiro** (`reinos/Feiticeiro.java`, `cliente/TelaFeiticeiro.java`, papel `feiticeiro` em `NpcsReino`, que só nasce onde um admin colocar, como o Arauto): vende livros encantados de todos os encantamentos que cabem em livro, menos maldições, de I ao máximo. Cobra moedas (bolsa e banco), níveis de experiência e um livro comum; limite diário por personagem. Preço = 250 cobre × peso da raridade × nível^1,5 (um quarto do primeiro rascunho, pedido do Flavio), com preço próprio por encantamento (`precos`; Furtividade Ágil III por 10 ouro). Preços e limite no painel (Economia → Feiticeiro, seção `feiticeiro`). Detalhes em `docs/sistemas/economia.md`.

## 4.0.2 (07/12)

- **Montarias de monstro** (`criaturas/CavalosMortos.java`): o `born_in_chaos_v1:riding_felsteed` (o cavalo do cavaleiro de abóbora, que fica sem dono) passa a ter dono no FRX: o primeiro jogador que monta (`EntityMountEvent`) fica gravado em `frx_montaria_dono` (dados persistentes), e a marca `frx_exp_extra` da Expedição sai. Com dono: `Fenda.donoDe` o reconhece (vai junto ao sair da Expedição, da fenda e entre mundos, como bicho domado), a pokébola captura sempre (antes recusava por ser monstro), não mira jogadores e não é mirado por mobs (`LivingChangeTargetEvent`), e os refúgios de `AreasProtegidas` não o apagam. Outro jogador não monta (admin pode). Lista em `MONTARIAS`. Pedido do Flavio em 07/12: achou um Felsteed na Expedição e não conseguia trazer nem capturar.
- **Pokébola na mão** (`Pokebola.guardarNaMao`): clique com a pokébola vazia (do próprio jogador) num bicho dele (`OwnableEntity` com ele de dono, ou montaria de monstro dele) guarda direto, sem projétil. Motivo: os grifos e as borboletas do Mythic Mounts e os hipogrifos domados não eram acertados pela pokébola jogada pelo próprio dono (nenhuma tentativa chegou a `capturar` nos logs). Montado, a pokébola guarda também a montaria de monstro.
- **Uso de habilidade pesado pela recarga** (`Habilidades.pesoDoUso`): cada uso soma `round(recarga / 10 s)` usos, de 1 a 6, em vez de 1. O nível continua `1 + √(usos / 5)` (nível n pede 5 × (n − 1)² usos). Motivo: as invocações do Flavio, de recarga longa, estavam no nível 8 e 9 com 250 a 336 usos, enquanto habilidades rápidas da mesma classe já passavam do 11. Os usos já feitos não foram recalculados.

## 4.0.1 (06/12)

- **Cavalos zumbi e esqueleto domáveis** (`criaturas/CavalosMortos.java`): no jogo normal eles não se domam. Agora o cavalo zumbi adulto aceita carne podre e o esqueleto aceita osso, um por clique (gasta o item fora do criativo): cada um soma 10 de paciência (`modifyTemper`) e doma quando um sorteio de 0 a `getMaxTemper()` sai abaixo da paciência, como a maçã no cavalo comum (em média 4 ou 5 itens). Domado (`tameWithName`), aceita sela. Corações ao domar, fumaça quando falha.
- **Restos de muralha no hexágono reaproveitado** (`/frx reinos apagar`): o primeiro reino fundado depois da abertura (Springfild, do Flavio, Castelo 1, no hexágono 0 onde ficava o HollywooD de Castelo 12) nasceu com muros de pé. O apagar tirava a muralha só no raio atual; agora apaga em todos os raios possíveis, do Castelo 1 ao 15 (`Balanco.lote(1)/2-5` a `Balanco.lote(15)/2-3`). O hexágono 0 foi limpo na hora com `fill ... air` na faixa de 40 a 130 blocos do centro (y 64 a 84, chunks forçados com `forceload` e soltos depois) e `/frx reinos redesenhar` para refazer a borda.

## 4.0.0 (06/12)

- **Guerra dos Reinos aberta a todos** em 06/12/2026, às 07:45, com `/frx reinos abrir` (antes da data marcada de 12/12, a pedido do Flavio, para testar com a galera jogando). Antes de abrir: `/frx reinos apagar Treino` e `/frx reinos apagar Frgomes` (os 2 reinos de teste; 0 de 20 depois), e o diário de testes `frx_reinos/batalhas.log` foi guardado como `batalhas-testes-ate-06-12.log`.
- `ENGAJAMENTO_PADRAO.reinosAbertura` voltou a vazio: a abertura já aconteceu, e a faixa de agenda do site não mostra mais a data.
- Notas do site: a nota da 4.0.0 com o resumo da Guerra dos Reinos para os jogadores.

## 3.0.70 (04/12)

- **Evento da semana no sábado:** o horário padrão (`EventoSemanal`, `ENGAJAMENTO_PADRAO.eventoHorarios`) passou de `SEX 20:00` para `SAB 20:00`, por 2 h, junto com o Chefe mundial. O site e a Biblioteca escrevem "todo sábado" (concordância pelo dia).

## 3.0.69 (04/12)

- **Volta de quem sumiu** (`eventos/Volta.java`, estado em `<mundo>/frx_volta.json`): quem fica `voltaDias` (padrão 7) dias ou mais sem entrar ganha, 4 s depois de entrar, um presente por semana fora (até 4): `voltaXpPct`% da XP do nível (padrão 50), `voltaMoedasNivel` cobre por nível (padrão 30), 16 bifes e 2 maçãs douradas; e a Bênção do Retorno (`voltaBencaoPct`% de XP a mais por `voltaBencaoMin` min, padrão 50% por 60 min, aplicada em `Progressao.ganharXp`). A última saída fica no arquivo; sem registro, vale a data do arquivo do jogador em `playerdata`. Todo jogador cuja última versão vista é mais velha recebe no chat as novidades do site desde então (até 6 itens, sem os de sistemas em testes fechados) e o link para /novidades, lidos da rota nova `GET /api/servidor/notas?desde=` do painel (`PainelApi.lerNotas`).
- **Evento da semana** (`eventos/EventoSemanal.java`): nos horários do painel (padrão `SAB 20:00`, por 120 min; era `SEX 20:00` no primeiro dia, trocado a pedido do Flavio) o servidor ganha o tema da semana, que gira na ordem de `eventoTemas`: `xp` (toda XP ×2, em `Progressao.ganharXp`), `saque` (itens dos monstros ×2, sem equipamento e sem somar com a Lua de Sangue) e `portais` (`Portais.intervaloEfetivo` dividido por 3 e chance de abrir 100%). Avisos 60 e 10 min antes, no começo e no fim; quem entra com o evento no ar ou a menos de 24 h dele é avisado.
- **Desafios de grupo do dia** (`missoes/DesafiosGrupo.java`, estado em `<mundo>/frx_desafios_grupo.json`, renovados à meia-noite de Brasília): Caçada em grupo (`grupoMonstros` monstros, padrão 150, mortos com outro jogador a até 48 blocos; cada um que está perto ganha o ponto) e Portal em grupo (`grupoPortais`, padrão 1, portal de rank vencido com 2+ pessoas, chamado de `Portais.aoVencerDungeon`). Cada um paga uma vez por dia `grupoXpPct`% da XP do nível (padrão 100) e `grupoMoedasNivel` cobre por nível (padrão 40).
- **Abertura marcada da Guerra dos Reinos** (`guerra/AberturaReinos.java`): com `reinosAbertura` (AAAA-MM-DD HH:MM) no painel, o jogo mostra a contagem ao entrar e avisa a 24 h, 6 h, 1 h, 10 min e 1 min; na hora, com `reinosAbrirSozinho`, abre para todos (`GuerraReinos.abrirParaTodos`, agora público) com título, som e aviso do Sistema; desligado, só avisa os admins. Abre uma vez por data (anotada em `frx_reinos/abertura-feita.txt`) e só até 12 h depois da hora marcada.
- Comandos de jogador: `/evento` (evento da semana, abertura dos reinos, Bênção do Retorno) e `/desafios`.
- Painel: seção `engajamento` da configuração e a página Admin → Volta e eventos (`/admin/engajamento`). Site: faixa de agenda no início (abertura dos reinos e evento da semana). Biblioteca: páginas "Desafios de grupo do dia", "Evento da semana" e "Voltando depois de um tempo" no Livro das Missões, com os números do painel.

## 3.0.68 (03/12)

- **Sombras de quem está assistindo** (`Sombras.acao`): no modo observador (caído em batalha, voando no cerco ou no modo Comandante) o jogador não chama sombras, não usa os atalhos delas nem marca alvo. Antes, o Invocador que caía numa guerra continuava chamando sombras voando por cima.
- **Nível dos invasores pelo Castelo** (`GuerraReinos.nivelDosMonstros`, `Zonas.nivel`): na Terra dos Reinos o nível dos monstros passou a ser o nível mínimo do rank da Guilda que o Castelo do reino pede (Castelo 1–3 → rank E, 4–6 → D, 7–9 → C, 10–12 → B, 13–14 → A, 15 → S; níveis do painel, padrão 10, 20, 35, 50, 70, 90). Antes vinha da distância do centro do mapa, como no mundo normal: em 03/12 uma invasão de Castelo 12 trouxe monstros de nível 1 a 8, e um reino mais longe do centro receberia invasores mais fortes com o mesmo Castelo.
- **Quem cai em batalha sai da luta** (`GuerraReinos`, morte na Terra dos Reinos): as sombras voltam e as criaturas das habilidades (Golem, Matilha...) somem; o exército e as torres continuam.
- **Torre Infinita: ninguém é carregado para fora da sala** (`Torre.tickCorrida`): quem é montado por um monstro é solto na hora, e quem vai parar fora da sala (até 25 blocos dela, na altura dos andares) volta para perto do centro em vez de ser tirado da subida. O besouro-pinça (`twilightforest:pinch_beetle`), que agarra e carrega o jogador, saiu dos monstros do andar Floresta. Em 03/12 ele tirou um jogador de dentro da Torre.

## 3.0.67 (03/12)

- **Guerra dos Reinos: onde está o inimigo** (`Invasao.guiar`, `marcarNoMapa`). Em batalha, quem está no reino vê, a cada segundo, na linha acima dos itens: quantos inimigos restam, a distância e o rumo do mais perto (norte, sudeste...) e uma seta relativa a para onde ele olha; quem está no modo Comandante ou no cerco não recebe (essa linha já é usada lá). A cada 5 s o centro do grupo inimigo vai para o JourneyMap como o ponto vermelho "⚔ Inimigos (n)", tirado quando a batalha acaba. O aviso de portão caído diz qual portão caiu.
- `MarcadorMapa`: aceita `dim` (dimensão do ponto) e `cor`; antes todo ponto ia para o mundo normal.
- **Radar da batalha** (`cliente/RadarBatalha.java`, pacote `radar` enviado por `Invasao.guiar` a cada segundo a quem está no reino): quadro no lado esquerdo da tela com o reino visto de cima (terreno, muralha, portões, Castelo), o jogador (seta branca que gira com a câmera), todos os inimigos (vermelho) e todas as tropas da casa (azul), com as contagens embaixo. Para o atacante de uma guerra, os papéis se invertem. Mostra o reino inteiro, ao contrário do JourneyMap, que só enxerga as criaturas perto do jogador. A tecla "Reino: radar da batalha" (padrão I) troca o que aparece: tudo, só inimigos, só tropas, desligado; a escolha fica em `config/frxworld-radar.txt` no cliente. Some sozinho 5 s depois da batalha.

## 3.0.66 (02/12)

- **Guerra dos Reinos: batalha travada longe do jogador** (`Invasao.segurarArea`). Monstros e soldados a mais de 128 blocos do jogador (a distância de simulação do servidor) ficavam parados, sem andar nem lutar, e o cliente nem os mostrava. Em 02/12, na invasão do dia das 22:02, 4 saqueadores e 5 defensores ficaram 10 minutos assim do lado de fora do portão leste, até o teto de tempo. Agora, enquanto há batalha, um ticket de região (`frx_batalha`) mantém ativos todos os chunks do terreno e da faixa de fora (metade do terreno + 60 blocos); ele é solto quando a batalha termina.

## 3.0.65 (02/12)

- **Desgaste da armadura** (`progressao/DesgasteArmadura.java`): o jogo tira de cada peça um quarto do dano do golpe, e no FRX esse dano já vem multiplicado pelo nível do monstro (`Zonas.aplicarNivel`), pelo perigo da zona (`Zonas.perigo`, até ×2,2) e pelas fendas, enquanto o jogador tem muito mais vida e aguenta muito mais golpes. Agora o desgaste de cada golpe fica em 35% do normal (nunca menos de 1 ponto): o mod guarda o desgaste das peças antes de a armadura absorver o golpe (`LivingHurtEvent`, prioridade mais baixa) e devolve a parte cortada logo depois (`LivingDamageEvent`). Peça que quebrou no golpe não volta.
- Painel, Ajustes de combate: grupo "Equipamento" com o "Desgaste da armadura" (5 a 100%; 100 é o desgaste do jogo sem corte).
- Biblioteca, livro Guerra dos Reinos: invocações das habilidades entram no reino (o texto ainda dizia que não).
- `docs/sistemas/guerra-dos-reinos-lancamento.md` revisado: o que bloqueia a abertura, o que já foi testado e o material da 4.0.0.

## 3.0.64 (02/12)

- Menu do reino, outras abas no estilo da aba Reino (`cliente/TelaReino.java`, `cliente/BotaoReino.java`): textos claros e cinzas em tons frios (`CLARO`, `CINZA`); listas de Estruturas e Loja com o ícone de cada estrutura, e o item escolhido fica dourado em vez de apagado (`BotaoReino.marcado` vale para qualquer botão); ícone ao lado do nome no detalhe; Exército com ícone e faixa de cor por tropa e a quantidade em dourado; minérios em número grande na Economia. Botões com cor pelo que fazem: Melhorar, Consertar, Vender e Conquistar em dourado; Coletar, Construir e Treinar em verde; Demolir, Dispensar, Cancelar a fila e Atacar em vermelho.
- Cabeçalho: a silhueta do castelo começa depois do nome e do "Castelo nível · Território", e não passa da borda da janela.

## 3.0.63 (01/12)

- **Ajustes de combate pelo painel** (Admin → Ajustes de combate; seção `combate` de `config-jogo.ts`; `ConfigJogo.combate` no mod, lido na hora de usar, sem reiniciar):
  - Terras Inexploradas: monstros de dia (10), de noite ou em caverna (16) e intervalo da reposição (9 s).
  - Invocações: dano por nível do jogador (3%), por nível da habilidade (8%), dano do Golem (65%) e máximo de criaturas (5).
  - Fendas: braseiro aceso (9 s), tempo do ritual (40 s), golpes no espectro (3) e multiplicador da vida mínima do chefão (1).
  - Os valores entre parênteses são os padrões, iguais aos que estavam fixos no código.
- Menu do reino, cores (`cliente/TelaReino.java`, `cliente/BotaoReino.java`): o fundo deixou de ser marrom e virou cinza-azulado escuro, para o dourado, o verde e o vermelho se destacarem; quadros em cinza mais claro com faixa de cor à esquerda (verde em População, vermelho em Situação militar); botões comuns em cinza-azulado com letra branca; textos secundários em cinza frio. O marrom ficou só no céu do cabeçalho.
- Biblioteca, livro Guerra dos Reinos: portão em batalha, ordem de seguir, invasão do dia proporcional ao exército e o teto de dano no Coração.

## 3.0.62 (01/12)

- **Criaturas com dono na Torre e na Expedição** (`Fenda.donoDe`, `criaturasDe`, `levar`): a Torre apagava tudo que não era jogador ao limpar a sala (`Torre.limparSala`), inclusive Ghouling de cajado e bicho domado; agora quem tem dono fica, vai junto para o centro na troca de andar e sai com o dono (`Torre.sair`). Na Expedição, as criaturas a até 48 blocos acompanham o dono em toda entrada e saída (`Expedicao.teleportar`), inclusive na volta por morte.
- **Ordem "seguir"** (`/reino seguir`, tecla "Reino: tropas, seguir você", ordem 3 em `Invasao`): as tropas da casa acompanham o dono; as que estão a até 14 blocos atravessam o portão fechado junto com ele, nos dois sentidos. Soldado que fica do lado de fora com os portões fechados, sem a ordem de seguir, volta para dentro.
- **Invasão do dia acompanha o exército** (`Balanco.forcaAuto(castelo, vagas)`, `Invasao.onda`): a força do Castelo virou teto, e cada 6 vagas de tropa ocupadas liberam um ponto; com força abaixo do teto, cada onda traz menos saqueadores (até 35% + 65% × força ÷ teto). Antes, Castelo 12 com 1 Guerreiro em casa recebia a invasão cheia.
- Tela de Habilidades: tecla que é botão do mouse aparece como ME, MD, MM, M4, M5... (`Teclas.curto`); o nome inteiro cortado ficava "Bot" em todos.
- Teste automático: a força da invasão do dia.

## 3.0.61 (01/12)

- Menu do reino, terceira passada (`cliente/TelaReino.java`): faixa de cima mais alta (28 px acima do miolo), com céu de entardecer, estrelas, silhueta de castelo maior com janelas e bandeiras na cor do reino, escudo grande com ponta e nome em tamanho 1,8; ícone de População trocado (cabeça de jogador); "trabalhando" e "⚒ n/n livres" não se sobrepõem mais; faixa escura atrás do aviso do rank; ícones em Castelo e Comandante.
- Guerra dos Reinos: com os portões fechados em batalha, **o dono do reino atravessa clicando num portão** (`Invasao.atravessarPortao`): sai para lutar do lado de fora e volta do mesmo jeito. O portão continua fechado para os outros. O dono recebe o aviso quando os portões fecham.
- **Terras Inexploradas com menos monstros** (`Expedicao.povoarMonstros`): o alvo em volta de cada jogador caiu de 30 (a qualquer hora) para 10 de dia na superfície e 16 de noite ou em caverna; nasce 1 por vez, no máximo a cada 9 s por jogador (eram até 3 a cada 3 s), e a 30–46 blocos (eram 20–40).
- Mapa: `/frx mapa apagarponto <nome>` apaga do servidor um ponto global do JourneyMap pelo nome. Ponto global apagado só no mapa do jogador volta sempre, porque fica guardado no servidor.

## 3.0.60 (01/12)

- **Menu do reino, segunda passada** (`cliente/TelaReino.java`, `cliente/BotaoReino.java`), a partir da crítica do Flavio (menos caixas, mais espaço, números grandes, hierarquia): moldura da janela com um fio só; recursos numa faixa única (ícone e número, com um fio mostrando o armazém); abas sem caixa, só a aberta tem corpo dourado e uma seta embaixo; quadros sem moldura (fundo escuro leve) e sem o painel escuro por trás; População e Situação militar com ícone e número em dobro, e o resto em cinza; Construções e Treino de defesa viraram linhas separadas por um fio; botões com um contorno só, "Ir para a Loja" dourado, "Iniciar treino" verde e "Sair" vermelho (`BotaoReino`: estilos destaque, verde, vermelho e aba).
- **Tela de Habilidades**: as habilidades de invocar mostram, depois da descrição, quantas criaturas vêm, por quanto tempo, e a vida e o dano por golpe de cada uma, já com o talento de Invocação, o nível da habilidade e o nível do jogador (`Habilidades.fichaDaInvocacao`, enviada dentro da descrição). O aviso "Mais espaços: suba de rank na Guilda" não fica mais por cima de "Sua barra".
- **Invocações do Invocador, ajuste de força** (`Habilidades.invocar`, `Talentos`). Motivo: a comparação de 01/12 deu mais de 200 de dano por segundo no papel para um Invocador nível 35, contra 50 a 60 de um Assassino nível 36.
  - O **dano** da criatura passou para a régua das habilidades de dano: +8% por nível da habilidade (+3% depois do 10) e +3% por nível do jogador. A **vida** continua na régua antiga (+10%/+4% e +4% por nível).
  - Golem de ferro entra com 65% do dano (o de fábrica é 15, muito acima das outras criaturas).
  - Talentos do ramo Convocação pela metade: Elo 3%, Vínculo 3%, Legião 4% por ponto e Senhor das Hordas 20%.
  - Limite de 5 criaturas invocadas por jogador (as sombras do Exército não contam): a mais antiga sai para a nova entrar.
- **Medidor de dano** (`habilidades/MedidorDano.java`): `/dano` mostra a luta em andamento ou a última (dano total, por segundo, separado entre o jogador e as invocações dele, e o maior golpe); `/dano zerar` limpa. A luta fecha depois de 8 s sem dano. Conta o dano que entrou no monstro, depois da armadura, sem passar da vida que ele tinha.
- **Fenda: criaturas com dono saem junto** (`Fenda.donoDe`, `resgatar`): bicho domado e lacaio de mod com dono (o Ghouling dos cajados de osso do Graveyard) a até 64 blocos saem com o jogador quando ele deixa a fenda, e os que sobrarem saem pelo portal quando ela fecha, em vez de serem apagados. Apagar o Ghouling deixava o cajado preso a uma criatura que não existia mais. As invocações de habilidade (`frx_invocado`) continuam sumindo.
- **Moradores fora do mundo normal** (`reinos/Populacao.java`): morador ou guarda de capital (`frx_cidadao`) em qualquer dimensão que não seja o mundo normal é retirado ao carregar (`moradorForaDoMundo`), e `aoRedor` não povoa fora do mundo normal. Havia vários no Nether, junto a um portal; a causa da travessia não foi achada (o `NpcsReino.semPortal` já cancela a viagem pelo portal comum).

## 3.0.59 (01/12)

Primeira rodada de ajustes depois do teste em jogo da Guerra dos Reinos.

- **Menu do reino redesenhado** (`cliente/TelaReino.java`, `cliente/BotaoReino.java`): faixa de cima com escudo na cor do reino, nome grande, silhueta de castelo e a situação (no reino, sob ataque, escudo); recursos em quadros com barra do armazém; abas com ícone (a aberta fica dourada); aba Reino em quadros (População, Situação militar, Construções, Treino de defesa); as outras abas ganharam quadros de fundo. Todos os botões do menu usam `BotaoReino` (madeira e dourado) no lugar do botão cinza. A linha da janela de guerra foi para o rodapé (antes saía da janela).
- **Cerco com posicionamento** (`Invasao.atacar`, `soltar`, `teclaDoCerco`, `GuerraReinos.vigiarCerco`): ao atacar, o dono chega voando (modo observador, marca `frx_reino_cerco`), afastado do reino, e tem 45 s para posicionar. Olhando para o chão do lado de fora (faixa de 3 a 50 blocos da borda do terreno, dentro do hexágono; círculo verde ou vermelho), a 1ª tecla de habilidade solta o próximo grupo da reserva, a 2ª solta todas e a 3ª desce o dono ali. O primeiro grupo solto decide o portão atacado e dá início à batalha. Tropa que fica na reserva não entra em campo e volta inteira. Se o tempo acabar sem nenhum grupo, a reserva inteira entra pelo lado sorteado.
- **Vigias da Torre de Arqueiros** (`GuerraReinos.porVigias`, `arsenalVigia`, `Modelos.torre`): 1 vigia até o nível 5, 2 até o 10, 3 acima, parados no topo; a torre ganhou escada por dentro (modelos na versão 3: tudo é redesenhado). O tiro sai do vigia da vez. Clicando num vigia, o dono entrega armadura e arco (uma peça por vigia, até a classe do Castelo) e flechas com efeito ou espectrais (estoque único das torres, 256 por vigia, uma por tiro). Arco: +15% de dano por nível de Força, e Chama põe fogo no alvo. Armadura: +2% de vida no coração da torre na guerra por ponto de armadura, até o dobro. Ninguém toma o vigia como alvo.
- **Coração do Castelo com teto de dano** (`Invasao.ferirCoracao`): no máximo 1/60 da vida por segundo, ou seja, pelo menos 60 s para cair do cheio ao zero. No teste, 12 saqueadores tiraram 577 de 1200 em 15 s.
- **Invocações no reino** (`Terra.intruso`, `GuerraReinos.alvoDaInvocacao`, `Invasao.lado`): sombras e invocações das habilidades passaram a entrar na Terra dos Reinos (o filtro de intrusos apagava). Só atacam o lado contrário ao do dono e entram na lista de alvos do inimigo.
- **Teclas de ordem** (`cliente/Teclas.REINO`, ação `ORDEM`): seis teclas em Controles → FRX-WORLD, sem tecla definida de início: Grito de Guerra, Cura do Campo, Guarda Real, reunir, defender o Castelo e atacar à vontade. As três ordens também viraram comando: `/reino reunir`, `/reino defender`, `/reino avancar`, e valem do chão.
- `/frx reinos tempo` passou a adiantar também a fila de treino.
- **Procurados** (`aventura/Procurados.java`, `cliente/MarcadorMapa.java`): o ponto do Procurado é posto no JourneyMap pelo mod, num grupo próprio (`frxworld_procurado`), e tirado quando ele morre, o contrato expira ou o servidor para; quem entra recebe o ponto da vez ou tem o antigo retirado. O chat não traz mais as coordenadas clicáveis (o clique criava um ponto pessoal que ninguém apagava).
- **Fenda** (`aventura/Fenda.java`): o aviso "O chefão caiu" traz o botão **[Sair agora]** no chat (roda `/portal sair`), para quem não quer esperar os 60 s. **Piso de vida do chefão de mod**: ele nunca fica abaixo do que um chefão próprio do FRX teria no mesmo rank, nível e grupo (120 de base, com os multiplicadores de `Chefes.montar`). Motivo: em 01/12 um Forgotten Guardian de fenda Rank D caiu em 10 s para 2 jogadores; chefe de mod só levava ×1,5 de vida, e os próprios levam ×6. O log passou a registrar a vida do chefão ao nascer e em quantos segundos ele caiu.
- **Fenda: quatro desafios novos de chave** (`FendaGerador.montarDesafio`, `Fenda.prepararDesafio`, `clicarPeca`, `tickDesafio`, `golpeNoEspectro`): Relógio, Braseiros, Ritual e Espectro, além de Guardião, Altar e Escondida. Detalhes em `docs/sistemas/aventura.md`. Tudo no servidor, com blocos e criaturas do jogo.
- Fenda: nada nasce sozinho na dimensão das fendas (`Fenda.semNaturais`). O escuro das câmaras gerava monstros comuns com o nível da posição (esqueletos Nv 3 e Nv 7 numa fenda Rank D).
- **Prova de rank da Guilda** (`progressao/Guilda.java`): as invocações do dono da prova (sombras, golens, lobos) passaram a ferir o Examinador; antes só o golpe do próprio jogador valia. O Examinador, que é um esqueleto, não foge mais de lobo (a fuga de fábrica foi tirada dele).
- Diário das batalhas: o retrato da guerra não mostra mais "onda"; registra cada grupo solto pelo atacante.
- Testes automáticos: vigias por nível, escada da torre em todos os níveis, reforço e flechas, faixa do cerco.

## 3.0.58 (01/12)

- Biblioteca: o livro "Guerra dos Reinos" passou a aparecer sempre, como prévia. Enquanto o sistema está fechado, a primeira página leva o aviso "Em breve"; o aviso some sozinho quando o sistema abre (`reinosAberto` em `lib/livros.ts`).

## 3.0.57 (01/12)

- Guerra dos Reinos, modo Comandante: dá para **construir e mudar estruturas de lugar pela visão de cima**. No modo Comandante, "Mudar de lugar" e a compra na loja não dão planta: o pedido fica pendente (`PENDENTE`), o contorno aparece no chão onde o dono olha (`contorno` com alcance de 200 blocos) e a 1ª tecla de habilidade confirma (`colocarEm`); a 2ª cancela. A 4ª tecla abre o menu do reino, porque o observador não abre o inventário.

## 3.0.56 (01/12)

- Painel, Guerra dos Reinos:
  - **Diário das batalhas** em Admin → Guerra dos Reinos (`lib/batalhas.ts`, `admin/guerra/batalhas.tsx`): lê `<mundo>/frx_reinos/batalhas.log` e mostra as últimas 30 invasões e guerras, com começo, queda do portão, estruturas destruídas, fim, resultado, aviso de soldados parados e a linha do tempo inteira.
  - **Livro "Guerra dos Reinos"** na Biblioteca (`lib/livros.ts`), em 7 páginas. Só aparece quando o sistema está aberto aos jogadores (o mod informa no retrato do servidor).

## 3.0.55 (01/12)

- Guerra dos Reinos: o rank do equipamento das tropas passou a ser a **classe de equipamento que o jogo já tem** (`ClassesEquip.classe`, a que aparece na descrição de cada item e vale para todos os mods), em vez de uma régua própria do reino. `rankDoItem` só repassa. O equipamento de fábrica das tropas é o melhor conjunto do jogo que cabe na classe do Castelo (`faixaArmadura`, `faixaArma`), com encantamento quando o Castelo passa da classe do netherite (`encantoDeFabrica`). Saiu a régua das espadas da 3.0.53.

## 3.0.54 (01/12)

- Guerra dos Reinos, equilíbrio depois da simulação do Castelo 1 ao 15 (cerca de 300 dias para quem joga bem, 330 para quem coleta duas vezes por dia; nenhum custo passa da capacidade do Armazém):
  - Invasão automática só a partir do Castelo 3 (no 2 não há tropa, torre nem muralha). Padrão novo de `autoCastelo`.
  - Soldo de 3 para 30 FRX-Coin por vaga por dia (padrão novo de `soldoDia`).
  - Obras também custam comida do nível 2 em diante (30% da madeira + pedra) e mais FRX-Coin do nível 3 em diante (60%, era 20%): moeda e comida sobravam em todos os níveis (`Balanco.COMIDA_NA_OBRA`, `COIN_NA_OBRA`).
  - Casas: 2 até o Castelo 2 e 3 + Castelo/2 depois (máximo de 8). Faltava aldeão nos níveis 1, 3, 4, 6 e 7 e a produção rodava pela metade.
  - Soldados em batalha: de 24 fixos para 16 + 3 por nível de Castelo, até 60 (`Balanco.maxSoldados`).

## 3.0.53 (01/12)

- Guerra dos Reinos: o rank das armas saía um acima do certo, porque neste pack as espadas têm 1 de dano a mais que no jogo puro (achado pelo teste automático novo). `rankDoItem` agora mede as cinco espadas do jogo no próprio servidor (`reguaDasEspadas`) e usa esses valores como régua.

## 3.0.52 (01/12)

- Guerra dos Reinos:
  - **Diário das batalhas** (`Invasao.registrar`, `retrato`): `<mundo>/frx_reinos/batalhas.log` recebe o começo de cada invasão e guerra (lado, tropas, portão, Coração), a queda do portão, cada onda, cada estrutura destruída, um retrato a cada 15 s (quantos de cada lado, portão, Coração, placar e quem está parado, com a posição a partir do Castelo) e o fim (resultado, duração, saque, tropas que restam, decoração aberta). Passou de 4 MB, vira `batalhas-antigo.log`.
  - **Testes automáticos** (`guerra/Conferencia`, `/frx teste reino`, na rodada ao ligar): mapa de hexágonos, custos e tempos, tabelas das tropas, rank do Castelo e dos itens, equipamento de fábrica dentro do rank, gravar e ler um reino, conserto sem subir nível, soldo e comida, fator de saque e placar da guerra.
  - **Reino novo protegido**: escudo de 72 horas na fundação (`escudoNovoHoras` no painel).
  - **Alvo fraco rende pouco** (`Balanco.fatorSaque`): o saque cai 20% por nível de Castelo que o defensor tem a menos (mínimo de 10%) e sobe 10% por nível a mais (máximo de 150%). O Mapa mostra o percentual antes do ataque.

## 3.0.51 (01/12)

- Guerra dos Reinos, Fatia 3 (parte 1) e pendências:
  - **Guerra entre reinos** (`Invasao.atacar`, mesmo motor da invasão com `Estado.atacante`): pelo Mapa ("Atacar este reino", `ATACAR = 20`) ou `/reino atacar <reino>`. O dono e até 24 soldados vão para o cerco, fora do portão atacado; 20 s de aviso. Os soldados dos dois lados lutam por `Invasao.lutar` (alvo mais próximo, dano direto; arqueiro atira de longe). Acaba com o Coração zerado, com o atacante sem ninguém, saindo do reino, ou no teto de tempo. Saque = `saque` × parte do Coração destruída, de cada recurso; 50% ou mais é vitória. Prestígio: +3 (vitória), +5 (total), +2 para quem segura. Escudo de 12 h para quem perde feio ou acumula saque; atacar derruba o próprio escudo. Tropa que saiu não defende (`FORA`). Janela: sábado e domingo, ou `/frx reinos guerra abrir|fechar|painel`. Começa em **guerra de teste** (sem saque e sem escudo).
  - `/frx reinos boneco`: cria o "Reino de Treino" (Castelo 3, muralha, torres, tropas) para testar ataque sem outro jogador.
  - **Prestígio à vista**: aba Reino e Mapa do menu; `StatusPainel` manda `guerraReinos` (sem UUID nem posição); ranking em `/rankings` (só com o sistema aberto) e tabela em Admin → Guerra dos Reinos.
  - **Reino adormecido**: depois de `adormeceDias` (60) sem o dono entrar, o reino sai do mapa (`adormecer`): estruturas apagadas, decoração guardada em `frx_reinos/adormecidos/<dono>.dat`, dados em `reinos.dat` (`dormindo`). Acorda quando o dono abre o menu (`acordar`), num hexágono livre, com escudo. `/frx reinos adormecer <dono>` força.
  - **Estruturas danificadas** (`Estrutura.danificada/conserto`, `Modelos.danificar`): na vitória do atacante, cerca de 40% × estrago das estruturas param até o conserto (20% do custo, 10% do tempo, um construtor).
  - **Soldo** (`Ajustes.soldoDia`, `ReinoJogador.moral`): FRX-Coin por vaga de tropa por dia; sem pagar, tropa a 70%.
  - **Pontos de recurso** (`GuerraReinos.PONTOS`, `conquistar`, `renderPontos`, `PONTO = 21`): disputa resolvida na hora pelo Mapa, guarnição, renda por minuto, até 3 por reino.
  - **Modo Comandante** (`COMANDANTE = 22`, `/reino comandante`): observador preso ao próprio terreno, para ver o reino de cima.
  - **Personagem inteiro no reino**: acabou o inventário separado; o jogador entra com itens, acessórios, raça, talentos e habilidades (`Terra.entrar` guarda só o lugar). Fica só a trava de voo (`Heroi.ajustar`) e o Totem não é gasto.
  - **Rank da Guilda no Castelo** (`travaRank`, `Personagens.maiorRank`): o Castelo só sobe com o rank que o nível pede (F, E, D, C, B, A, S).
  - **Arsenal das tropas** (`arsenal`, `vestir`): o dono entrega peças de armadura às tropas clicando num soldado com a peça na mão; uma peça veste um soldado.
  - **Rank do equipamento** (`rankDoCastelo`, `rankDoItem`): Castelo 1–3 E, 4–6 D, 7–9 C, 10–12 B, 13–14 A, 15 S. As tropas nascem com o equipamento do rank e só aceitam do dono peças do mesmo rank ou menor; o arsenal passou a aceitar arma.
  - **Placar da guerra** (`Invasao.destruido`, `coracoes`, `baterNoMaisProximo`): cada estrutura tem um coração; a porcentagem destruída soma Castelo (40), estruturas (35), tropas mortas (15) e líder derrubado (10) e aparece na barra da batalha. Vitória com 50% ou com o Coração do Castelo destruído.
  - A loja de decoração saiu do menu do reino.
  - **Tropas novas**: Druida, Mago, Assassino e Engenheiro (Quartel 6, 8, 10 e 12), com papéis no combate (`Invasao.curar`, `magia`, bônus do Engenheiro no portão e no Coração). A aba Exército ganhou páginas (3 por página).
  - **Habilidades de comando** (`Invasao.habilidade`): `/reino grito`, `/reino cura` e `/reino guarda` (Castelo 3, 7 e 9), só em batalha.
  - **Ordens do Comandante** (`ordemDoComandante`): no modo Comandante, as teclas da barra de habilidades mandam as tropas reunir num ponto, defender o Castelo ou atacar à vontade.
  - **Números pelo painel**: `guerra/Ajustes.java` + seção `guerraReinos` da config (Admin → Guerra dos Reinos): multiplicadores de custo, tempo, produção, capacidade, treino, portão, Coração, saqueadores e prêmio; perda da invasão; invasão automática; janela e regras da guerra; dias para adormecer. O mod relê a cada 10 s.

## 3.0.50 (30/11)

- Guerra dos Reinos, resto da Fatia 2:
  - Invasão automática: de segunda a sexta, uma por dia e por reino, 5 minutos depois de o dono entrar no próprio reino (Castelo 2+). Força `1 + (castelo − 1) / 3`. Não paga FRX-Coin: vitória soma prestígio (`prestigio`, `defesas`, `quedas` no reino). Se o reino esvaziar ela é anulada e volta na próxima entrada (`autoDia` só é marcado com vitória ou derrota). `/frx reinos auto` chama na hora.
  - Portão caído fica caído (`portoesQuebrados`, um bit por lado) até o conserto pago: 15% do preço do nível da Muralha por portão, em madeira e pedra, botão na aba Estruturas (`CONSERTAR = 19`). Lado com portão caído não segura a próxima invasão.
  - Decoração não é defesa: saqueador ou soldado parado sem chegar ao alvo abre caminho pelos blocos de decoração (`Invasao.abrirCaminho`); os blocos (e o conteúdo de baús) voltam no fim (`devolverDecoracao`), inclusive se o servidor desligar no meio (`encerrarTudo(nivel)` anula as invasões antes de gravar).
  - Cavaleiro luta montado: cavalo selado com armadura da era do Quartel (`Invasao.montar`); some no fim da invasão.

## 3.0.49 (30/11)

- Guerra dos Reinos, invasão (retorno do primeiro teste): portão bem mais resistente (`vidaPortao` 600 + 300 por nível, era 150 + 100); durante a luta o dono quebra qualquer bloco do próprio lote acima do chão (o que é de estrutura ou muralha some sem item e é redesenhado no fim); quem cai em batalha não volta mais: vira espectador sobre o Castelo (`frx_reino_caido` guarda o modo de jogo) e `levantarCaidos` devolve o modo e o leva ao Castelo quando a invasão acaba, se sair do reino ou ao reentrar.

## 3.0.48 (30/11)

- `TelaInicialFrx.jogar`, terceira e última parte do mapa escuro: as entradas de quem usa "Conexão direta" ficam escondidas no `servers.dat` e `ServerList.size()/get(int)` não as enxerga, então o botão continuava caindo no nome fixo. Agora o nome padrão é o do Minecraft (`selectServer.defaultName`, "Servidor de Minecraft", o mesmo da conexão direta), a entrada é procurada com `ServerList.get(ip)` (visíveis e escondidas) e o dono do servidor entra por `localhost` quando já entrou assim alguma vez e a porta local responde.

## 3.0.47 (30/11)

- `protecao/TumuloDoDono` (novo): nos primeiros 5 minutos depois da morte, só o dono (e admin) quebra o túmulo do mod GraveStone; depois disso qualquer jogador pode saquear. Lê dono e hora do próprio túmulo (`Death.PlayerUuid` e `Death.Timestamp`).
- `TelaInicialFrx.jogar`: sem entrada do playit na lista, usa a entrada `localhost`/`127.0.0.1` (com o nome dela) se a porta 25565 local responder em 400 ms. O dono do servidor volta a entrar direto e a ver o mapa antigo do JourneyMap.

## 3.0.46 (30/11)

- **Correção do mapa escuro:** o botão Jogar da tela inicial (`TelaInicialFrx`, desde a 3.0.39) entrava com o nome fixo "FRX-WORLD", e o JourneyMap guarda o mapa explorado numa pasta com o nome do servidor; quem tinha o servidor salvo com outro nome via o mapa vazio. Agora o botão usa o nome que está na lista de servidores do jogador (só usa "FRX-WORLD" quando não há entrada). Na 3.0.47: quem não tem entrada do playit mas tem uma `localhost` (o dono do servidor) entra por ela, se a porta 25565 local responder; era o caso do Flavio, e por isso a 3.0.46 não bastou para ele.
- **Correção nas fendas:** `FendaGerador.gerar` confere no fim se o baú da chave de cada câmara escondida é alcançável (com selos e paredes rachadas abertos). Se não for, a câmara vira de guardião e o caso vai para o log com a semente. O teste automático tinha acusado duas vezes na Caverna de Cristal.
- **Guerra dos Reinos, Fatia 2 (parte 2: defesas e invasões)**, ainda fechada.
  - `TORRE` (Torre de Arqueiros, 5×5): atira a cada 2 s no saqueador mais próximo; alcance 14 + nível, dano 3 + 1,5 × nível. Limite 2, 4, 6 e 8 nos Castelos 3, 6, 9 e 12.
  - `MURALHA`: uma só, comprada sem planta; cerca o reino no raio `lote / 2 − 4`, com portão de 3 blocos em cada lado (`Modelos.desenharMuralha`). Acompanha o crescimento do terreno. Os portões só fecham durante uma invasão.
  - `Invasao` (novo): 30 s de aviso, 3 ondas de saqueadores (husks, pillagers, vindicators e um ravager na última onda a partir do Castelo 6) por um dos lados. Com muralha, batem no portão daquele lado até cair. Perto do Castelo tiram vida do Coração. As tropas saem de verdade para lutar (até 24) e quem morre é perdido; as torres atiram; o jogador leva dano e, se cair, volta ao Castelo sem perder nada. Vitória paga 40 × Castelo × força em FRX-Coin (só nas 2 primeiras invasões de treino do dia); derrota leva 10% dos recursos. Reino vazio anula a invasão.
  - Botão "Treino de defesa" na aba Reino; admin: `/frx reinos invasao [força 1 a 5]`.
  - Na Terra dos Reinos nada deixa item nem XP, mobs não estragam blocos e ninguém morre.
  - Loja em duas páginas.

## 3.0.45 (30/11)

- Guerra dos Reinos (fechada): `HudReino` no ar (faixa de recursos no topo da tela); texto das tropas não passa mais por baixo dos botões.
- A Terra dos Reinos voltou ao bioma de planície: lá chove junto com o mundo principal (decisão do Flavio). O bioma `frxworld:terra_reinos` e `GuerraReinos.acertarBioma` ficaram no código, sem uso.

## 3.0.44 (30/11)

- **Correção:** `Costureira.arrumar` não despeja mais os bolsos da calça enquanto o jogador está na Terra dos Reinos (a calça fica guardada lá, e o conteúdo dos bolsos, que mora no personagem, ia parar no inventário do reino).
- **Guerra dos Reinos, Fatia 2 (parte 1: exército)**, ainda fechada.
  - Estruturas novas: `QUARTEL` e `ACAMPAMENTO` (Castelo 3). Quartel: 1, ou 2 no Castelo 9. Acampamento: 1, 2, 3 e 4 nos Castelos 3, 6, 10 e 13; cada um abriga 4 + 2 × nível vagas.
  - `Balanco.Tropa`: Guerreiro (Quartel 1), Arqueiro (Quartel 2) e Cavaleiro (Quartel 4, 2 vagas), com custo, tempo de treino e fila de até 20. Cada vaga ocupada come 2 de comida por hora.
  - Aba Exército no menu: treinar 1 ou 5, dispensar, cancelar a fila (devolve o que foi pago).
  - Soldados à vista no Acampamento (até 8, guardas do Guard Villagers), com equipamento pela era do Quartel.
  - Ainda sem combate: muralhas, torres e invasões vêm na parte 2.
  - `cliente/HudReino` (novo): faixa no topo da tela, só dentro da Terra dos Reinos, com nome, nível do Castelo, os quatro recursos, aldeões, construtores livres e tropas. O servidor manda os números a cada 2 segundos (`AbrirMenu` tipo `reinohud`).

## 3.0.43 (30/11)

- `TelaStatus.ABAS`: saiu a aba "Reinos" (reputação com as capitais; o jogador acompanha pelo capítulo Reinos do FTB Quests e por `/reputacao`) e entrou "Meu reino" (estandarte), que abre o menu da Guerra dos Reinos. Enquanto o sistema está fechado, a aba só aparece para admin.
- `TelaReino`: a mesma fileira de abas no topo do menu do reino. Aviso de melhoria travada com texto curto ("Melhore o Castelo primeiro").

## 3.0.42 (30/11)

- **Guerra dos Reinos, Fatia 1 (parte 2)**, ainda fechada para jogadores.
  - `Modelos` refeito: cinco eras de material (a cada 3 níveis), telhados de degraus, estandartes de verdade e um acréscimo por nível no Castelo. `MODELOS = 2` em `reinos.dat` faz os reinos já desenhados serem redesenhados.
  - Mudar de lugar (grátis, com a planta "Mudança") e demolir (devolve metade do custo de construção) no menu da estrutura.
  - Aldeões e construtores à vista (figurantes, até 14 por reino, só com alguém no reino); ninguém negocia com eles.
  - Aba Mapa no menu: os 37 hexágonos, com visita ao reino escolhido.
  - NPC `arauto` (Arauto dos Reinos) nas capitais: só nasce onde um admin colocar com `/frx npc aqui arauto`; abre o menu do reino.
  - Bioma próprio sem chuva; letreiros no tamanho 5 (`/frx reinos letreiro <n>` para testar); letreiros e figurantes que sobram de antes de ligar somem ao carregar.
  - Admin: `/frx reinos vitrine` (todos os modelos no hexágono do centro) e `/frx reinos ir`.

## 3.0.41 (30/11)

- **Guerra dos Reinos, Fatia 1 (parte 1)** — pacote novo `guerra/`, fechado para jogadores (só admin) até `/frx reinos abrir`. Documento: [sistemas/guerra-dos-reinos.md](sistemas/guerra-dos-reinos.md).
  - `Terra`: dimensão `frxworld:terra_reinos` (plana, sempre dia), entrada e saída com troca de inventário (o do mundo principal fica em `frx_reinos/jogadores/<conta>.dat`, com cópia `.bak`).
  - `Hex`: mapa de 37 hexágonos (20 de reino, 17 de recurso), 400 blocos entre centros.
  - `ReinoJogador` + `Balanco`: reino por conta, estruturas com nível, obras por relógio real, produção acumulada, aldeões alocados, limites pelo Castelo.
  - `Modelos`: modelos das 9 estruturas gerados por código (um visual por nível no Castelo).
  - `GuerraReinos`: `/reino`, fundação, loja com planta, coleta, melhoria, venda de minérios, conversão de ouro, decoração, proteção da dimensão, letreiros e comandos de admin.
  - Cliente: `TelaReino` e `TelaFundarReino`. Rede: tipo de menu `reino` e `AcaoHabilidade.FUNDAR_REINO` (sem pacote novo).

## 3.0.40 (29/11)

- `TelaInicialFrx`: cabeças com a mesma skin do site (baixada de `/api/publico/skin?nick=`, pela conta; enquanto não chega, a padrão), também no botão "Um jogador". Painel "Mais fortes" mais largo, nome e classe cortados com "..." para não encostar no nível; texto do "Jogar" sem encostar no ícone; frase amarela mais para dentro.

## 3.0.39 (29/11)

- `cliente/TelaInicialFrx` (novo): tela inicial própria no lugar da do Minecraft e da do Ice and Fire (ScreenEvent.Opening, LOWEST). Fundo do castelo ao luar e logo FRX-WORLD (`textures/gui/menu/fundo.png` e `logo.png`), botões em pixel (Jogar no FRX-WORLD entra direto no servidor do playit da lista de servidores, Shift abre a lista; Um jogador, Mods, Opções, Sair) e o painel "Mais fortes" com o top 10, cabeça da skin, classe, nível e rank. Área virtual 1280×720 escalada para a janela. Se der erro, volta para a tela normal até fechar o jogo.
- Painel: `GET /api/publico/menu` (top 10 de "Mais fortes", servidor online, jogadores e a frase amarela = título da última nota).

## 3.0.38 (29/11)

- `Portais.aoVencerDungeon`: recompensa do chefão da fenda ×1,5 (XP 450 × nível, moedas do rank × 1,5), ainda ×2 no vermelho. Compensa as 10 etapas.

## 3.0.37 (29/11)

- `FendaGerador`: toda fenda tem 9 câmaras + a arena (10 etapas); a vermelha, 11 + arena (12). Antes eram de 3 a 6 pelo rank.
- `Fenda.bonusEtapa`: os monstros de cada câmara sobem de +0 a +6 níveis até a última antes da arena; mais monstros por câmara (+índice/2, teto 22) e por onda (+índice/3, teto 16); chance da lista forte +6% por etapa; guardião nível + 3 + bônus. Chefão: nível + 7 (+ 9 no vermelho), antes + 2 (+ 4). Tempo: azul 75 min (era 40), vermelho 60 (era 30). Aviso "Etapa X de N".
- `Habilidades.domado`: invocado de mod com dono que não é OwnableEntity (método público `getOwnerUuid`/`getOwnerUUID`/`getOwnerId` devolvendo UUID, ex. Ghoulings dos cajados de osso do Graveyard) também não leva dano de habilidade.

## 3.0.36 (28/11)

- `Fenda`: o nível da fenda é a média dos níveis de quem já entrou, menos 2, nunca abaixo do mínimo do rank do portal (antes era só o mínimo do rank: um portal E dava nível 10 para jogadores de nível 30). Barra e aviso mostram o nível.
- `Portais.intervaloEfetivo`: com até 2 jogadores online o tempo entre tentativas dobra; com 3 ou 4, ×1,5.
- `Zonas.zonaFraca`: quem mata monstro 10+ níveis abaixo (XP a 40% ou 10%) recebe, a cada 5 min no máximo, um aviso com o XP reduzido e a distância do centro onde ficam os monstros do seu nível.
- `PreGeracao`: o mundo normal só gera de madrugada (1h–7h de Brasília) com o servidor vazio; as outras dimensões continuam gerando com o servidor vazio a qualquer hora. Tarefa do mundo normal reativada (`cancelled=false`).
- `Registro.local`: "Templo Karin" ganhou nome próprio.

- `FendaGerador`: passagem escondida que encosta em outro vão (o baú da chave dava para alcançar sem quebrar a parede) vira câmara de guardião, e o baú vira tesouro comum. Achado pelo teste automático.

## 3.0.35 (28/11)

- `protecao/BarreiraMontaria` (novo): onde não se anda montado (Templo Karin, Floresta Sombria), a montaria volta para onde estava uns 3 s antes, com o jogador em cima, e aparece o aviso (antes derrubava; um dragão ficava parado no ar).
- `Pokebola`: depois de capturar, a pokébola fica presa ao bicho. Clique direito solta na frente; clique de novo chama de volta (até 96 blocos, carregado); agachado desfaz o vínculo. Bicho morto libera a pokébola do dono. Bicho solto de pokébola não pode ser capturado por outra pessoa.
- `aventura/LapideSegura` (novo): quem morre no topo do Templo Karin (arena do Vegeta) tem a lápide na entrada sul do santuário, ao lado da waystone.
- Discos do painel nos toca-discos das mochilas: `musica/DiscosArmazem` registra um tratador de disco no Sophisticated Core (mochilas e baús; todos por perto ouvem). Mochila do Viajante por mixin (`mixin/MochilaViajanteDisco`, `MochilaViajanteTelaDisco`, `frxworld.mixins.json`; só quem usa ouve). Primeiro mixin do mod: `MixinConfigs` no manifest do jar (build.gradle).
- `FendaGerador`: a área livre do portal de saída vai até a chegada (numa fenda rara a chegada caía dentro da rocha e deixava um buraco na casca; achado pelo teste automático).

## 3.0.34 (28/11) — Chefões de mod na Fenda

- `Fenda.chefeDeMod`: o chefão da arena é um chefe de mod pouco enfrentado, pelo rank (lista em `CHEFES_DE_MOD`), sem repetir os 3 últimos. Arena maior (raio 20 a 24, altura 18 a 22).
- `protecao/MochilaLigada` (novo): mochila ou baú ligado pelo Ender Linker (Sophisticated Core) não abre na Fenda, na Torre, nas Terras Inexploradas nem no X1 (a tela fecha no mesmo tick, com aviso).
- `Terrenos.aoClicarNoBloco`: qualquer um usa waystone dentro de terreno comprado (quebrar e colocar continuam protegidos).
- `FendaGerador.casca`: a casca também cobre em volta dos selos e paredes rachadas (abrir um selo deixava buraco para o vazio); `conferir` acusa buraco na casca.

## 3.0.33 (28/11) — Fenda nova e Onde empacam

- **Fenda nova** (`aventura/Fenda` reescrita, `aventura/FendaGerador` novo): dimensão `frxworld:fenda` com 6 biomas de tema (`data/frxworld/worldgen/biome/fenda_*`), cavernas geradas a cada portal, selos com chaves (guardião, altar, escondida), arena do chefão, portais azul (sai e volta) e vermelho (sem saída, paga em dobro; `portais.chanceVermelho`, padrão 20%). Blocos `fenda_portal_azul`/`_vermelho` (véu animado) e item `chave_fenda`. `Portais`: moldura 6×7, entrada pelo véu, `aoVencerDungeon(..., vermelha)`, `/frx portal aqui [rank] [azul|vermelho]`. `Masmorras.porBau` e `TABELA` públicos. `/frx fenda lista|ir`, `/frx teste fenda` (entra no "tudo").

### Onde empacam

- `Registro`: grava `tempo` (1 por minuto por jogador online, origem = lugar ou "Parado"), `morte` (lugar e quem matou) e o lugar `l` em toda linha (`Registro.local`: X1, Torre Infinita, Fenda, Dungeon, Terras Inexploradas, Masmorra de mod, Superfície em faixas de 10 níveis de zona, ou o nome da dimensão).
- Painel: `lib/empacados.ts` e `/admin/equilibrio/empacados` (botão "Onde empacam" no Equilíbrio). `resumir` do Equilíbrio ignora as linhas novas.

## 3.0.32 (28/11) — Masmorra com cara de masmorra e proteção do Create

- `Expedicao.pareceMasmorra`: no sorteio da masmorra, primeiro as estruturas com torre, castelo, cripta, catacumba, fortaleza, templo, covil e parecidos no nome; as pequenas (small, tiny, mini, covas) ficam no fim. `/expedicao masmorra` sorteia outra a cada vez (antes repetia a mesma).
- `acesso/CarrinhosCreate` (novo): evita a queda do Create 6.0.8 (`MinecartController.getWorld` nulo) segurando os carrinhos de mina durante o tick do Create. Queda de 28/11 12:23, durante a pré-geração.
- Chunky: tarefa do Mundo Normal parada em ~67%.

## 3.0.31 (28/11) — Expedição: masmorra garantida e mais monstros

- `Expedicao.colocarMasmorra`: uma estrutura de mod de masmorra por área, diferente das últimas 12, marcada no mapa (`expedicao_masmorra`) e anunciada a quem entra; `/expedicao masmorra`.
- `Expedicao.povoarMonstros`: até 30 monstros em volta de cada jogador, sorteados entre todos os mods.
- `Zonas`: dureza `frxworld:expedicao` = +100% de vida e de dano.

## 3.0.30 (27/11) — Mesa de Triagem com inventário

- `blocos/MenuMesa` (menu registrado `frxworld:mesa_triagem`): a tela da mesa virou tela de inventário (`TelaMesa extends AbstractContainerScreen`), aberta por `NetworkHooks.openScreen` em `MesaTela.abrir`; os dados dos baús continuam chegando pelo pacote "mesa" (`TelaMesa.pendente` se chegarem antes da tela). Inventário do jogador embaixo e um espaço "Arraste para cá": o item solto nele (ou Shift+clique no inventário) vai na hora para o baú certo (`MesaTela.depositar` → `Triagem.guardarHandler`); o que não couber volta. Moedas, mochilas e caixas ficam com o jogador. A tela é atualizada até 4 vezes por segundo (`MesaTela.tick`, chamado por `TriagemEventos`). Grade dos baús com 4 linhas; tela com 306 de altura; botões de craftar na linha do resultado. Digitando na busca, a tecla do inventário não fecha a tela.

## 3.0.29 (27/11) — Mesa de Triagem: categorias, baú cheio, outros itens e capacidade; reinício mais rápido

- `TriagemEventos.armazem`: o botão "▦ Triagem" aparece também clicando na metade direita do baú duplo (antes só na esquerda, porque a mesa usa uma metade só).
- `desligar-frx.bat`: num reinício (`controle/estado.txt` = reiniciando), o zip do mundo é pulado se já existe um de hoje; o reinício ficava uns 5 min parado compactando 11 GB.
- Triagem, categorias: placa pode ter várias categorias ("Livros e Poções"); quando um nome está dentro de outro maior vale o maior ("Armadura de cavalo" = Montaria, não Armaduras, que antes puxava todas as armaduras). Categoria nova `montaria` (armadura de cavalo, sela, laço; aba Outros). Livros: também livro de conhecimento, tomos do FRX e itens de mod com book/tome/tomo/scroll no nome. Moldura com item sem categoria própria (ia para "diversos" e o baú virava Diversos, pegando tudo) agora faz o baú ser só daquele item. Teste `/frx teste mesa` confere placas e as categorias novas.
- Triagem, itens de mod que não herdam das classes do jogo: escudo pelo `ToolActions.SHIELD_BLOCK`; armadura pelo espaço do corpo (`getEquipmentSlotForItem`); espada, picareta, machado, pá e enxada pelas `ToolActions`; arma de unidade com dano de ataque = "Outras armas" (`armas_outras`, grupo Armas); tridente = "Lanças e tridentes" (`lancas`, grupo Armas); élitro = Peitorais; vara de pesca, tesoura, isqueiro, bússola, relógio, luneta e pincel = Ferramentas. O teste da mesa lista quantos itens do jogo caem em cada categoria e os itens de unidade que ainda ficam sem categoria.
- Triagem, sobras: o que não tem baú certo (nem Diversos) vai para o baú vazio e sem placa mais perto da mesa, que fica marcado (`frx_triagem_outros` nos dados do baú) e passa a valer como Diversos nas próximas vezes; cheio, usa o próximo vazio. Placa ou moldura no baú tem prioridade sobre a marca.
- Triagem, baú cheio: se o item tinha baú certo (do item ou da categoria) e ele encheu, o baú vazio e sem placa mais perto da mesa ganha a mesma classificação (`frx_triagem_item` ou `frx_triagem_cat` nos dados do baú) antes de ir para Diversos. Ordem: item, categoria, baú novo igual, baú que já tem o item, Diversos, baú novo de outros itens.
- Tela da mesa: no cabeçalho, total de itens guardados e espaços livres (casas vazias) nos baús do alcance, com barra de ocupação (verde até 70%, amarela até 90%, vermelha acima) e dica com os números e o aviso "ponha mais baús". `MesaTela` manda `totalItens`, `espacos` e `livres`.
- `ClienteTriagem`: se o aviso do servidor chega depois de a tela abrir (servidor lento), a tela é montada de novo para o botão aparecer; janela de espera 2 s → 5 s.

## 3.0.28 (27/11) — Mesa de Triagem automática

- `BlocoTriagem`: tick agendado (ao colocar a mesa, e quando muda o bloco de cima). `Triagem.automatico`: se há mochila ou baú em cima com itens, guarda tudo nos baús que o dono do terreno da mesa pode usar (`Terrenos.podeUsarComo`), com rastro de luz e som baixo; olha de novo em 1 s (com itens), 2 s (sem bloco), 10 s (nada coube ou fora de terreno). O que não volta para a mochila cai em cima dela. Mesa já colocada antes desta versão: começa quando o bloco de cima muda (tirar e pôr a mochila).
- `Triagem.guardarDe`: o laço de guardar ficou comum ao manual e ao automático.
- Acesso: a mesa segue a regra dos baús do terreno (`Terrenos.podeUsar`, USAR): o clique já era barrado pelo terreno; agora a tela, o guardar e o craftar também conferem (inclusive se o acesso cair com a tela aberta).
- `TelaMesa` (visual): cabeçalho com o ícone da mesa, sem os quatro quadrados coloridos; abas com ícone de item (nome no tooltip e ao lado: "Armas · 64 tipos"), a escolhida com moldura dourada; busca larga; botão de atualizar com ícone de relógio; barra "Guardar nos baús:" embaixo com Inventário, Mochila e Mochila da mesa; dica curta embaixo da grade; tela com 262 de altura.

### Pokébola (3.0.28)

- `Pokebola.principal`: a bola que acerta uma parte do corpo (dragões em várias partes: `PartEntity` do Forge ou `getParent` do mod) captura o bicho inteiro.
- Montado no próprio bicho domado: clicar com a pokébola vazia guarda a montaria direto, sem jogar (o projétil não acerta a própria montaria).
- Recusa vai para o log (`Pokébola: X não capturou <tipo> (<classe>): motivo`).

## 3.0.27 (27/11) — Mesa de Triagem: três jeitos de guardar

- `Triagem.triar(p, mesa, modo)`: `INVENTARIO` (inventário sem a barra rápida), `MOCHILA` (a mochila usada: Traveler's Backpack pelas `CapabilityUtils` do mod, por reflexão; Sophisticated Backpacks no Curios, no peito ou na mão, pela capability do item) e `MOCHILA_MESA` (bloco em cima da mesa com inventário: mochila posta ou baú; fora baú de tesouro, Lootr e Ender; esse bloco sai da lista de destinos). Tira da origem antes e devolve o que sobra (nada duplica). Saiu a opção "Barra: sim/não".
- Tela: botões Inventário, Mochila e Da mesa. Shift+clique na mesa = Inventário. Biblioteca atualizada.

## 3.0.26 (27/11) — Trava contra brecha nas lojas

- `Lojas.limitarCompra`: o comprador nunca paga por unidade mais que 90% do menor preço do item em qualquer loja com o desconto máximo (50%): mercador, pedreiro, ferreiro, armeiro e o catálogo inteiro do estoque do dia (guardado 10 min). Oferta que ficaria abaixo de 1 cobre sai da lista. Achado pelo `/frx teste lojas`: com reputação máxima, bacalhau (0,5 no cozinheiro × 1,0 no comprador) e pérola do Ender (10 × 12) davam lucro.

## 3.0.25 (27/11) — Mais testes automáticos

- `testes/TestesJogo.java`: habilidades (manual), brechas nas lojas (sem desconto e com 50%/+50%: comprar e vender o mesmo item, e craftar ou fundir com ingredientes comprados para vender o resultado; usa o catálogo inteiro do estoque do dia), raças (cada raça sozinha e puro-sangue: vida, ataque, armadura, velocidade e bônus de XP batem com o configurado, e nada absurdo) e missões (catálogo: alvos, recompensas e pré-requisitos existem; aceitar, cumprir, entregar, pagamento certo, itens tirados, não pagar duas vezes).
- Ganchos: `Habilidades.testarHabilidade/esquecerTeste`, `RacasJogador.testarRaca/esquecerTeste` (o `aplicar` foi dividido: `aplicarAtributos` + aviso aos clientes), `Missoes.catalogoTeste/disponiveisTeste`.

## 3.0.24 (27/11) — Testes automáticos e X1 com kit igual

- `testes/Testes.java`: `/frx teste tudo|xp|economia|classes|mesa|terrenos|raiox`. Roda tudo sozinho 2 minutos depois de ligar e grava `<mundo>/frx_testes.json`. XP: curva (com o nível difícil) e subida exata. Economia: dar, cobrar (troco não conta), recusa, mochila cheia, compra/venda/câmbio na loja (`TradeWithVillagerEvent`) e o registro. Classes: arma e escudo acima do rank, Superior Shields, liberação no X1 com kit e no rank máximo. Mesa: categorias, baú comum/com saque/Lootr/Ender, dentro/fora de terreno e no Nether, crafting pela mochila. Terrenos: estranho não usa nem quebra; dono pode. Raio-X: atributos e modificadores de cada jogador salvo.
- Bonecos nunca vão ao painel (`Progressao.enviarAoPainel` ignora `FakePlayer`) nem ao registro de equilíbrio (`Registro.TESTE` recebe o que geraria).
- Pontes: `blocos/TriagemTeste`, `Terrenos.podeQuebrar/donoNoPonto/loteDeTeste`.
- X1 com kit: `reajustarKit` deixa ataque, armadura e dureza só os do kit (multiplicador `MULTIPLY_TOTAL` recalculado a cada tick; só mexe quando muda). O teste confere "kit igual para os dois".
- Painel: cartão "Testes automáticos" na Visão geral (`lib/testes.ts`, `admin/visao/testes.tsx`).

## 3.0.23 (27/11) — Teste do X1 com cópias de jogadores

- `/frx teste x1 <a> <b>`: bonecos carregados do arquivo salvo de dois jogadores (`PlayerList.load`: inventário, capabilities, atributos guardados); nunca são salvos. Itens próprios = inventário salvo.
- `Boneco.atualizarEquipamento`: aplica os atributos de arma e armadura (no jogador real isso acontece no tick). Escuta também `AttackEntityEvent` (golpe:HIGHEST/NORMAL/LOWEST). No golpe com a mão que passa, mostra dano, arma, ataque e armadura do alvo.

## 3.0.22 (27/11) — Teste do X1

- `Testes.Boneco`: tira a proteção de chegada (`spawnInvulnerableTime`, 60 ticks, só cai no tick, que o boneco não tem) ao nascer e antes de cada golpe. Sem isso nenhum golpe chegava aos eventos de dano.

## 3.0.21 (27/11) — Desempenho, registro de equilíbrio e teste do X1

- `PreGeracao`: ao entrar um jogador manda `chunky pause` sempre (antes, se já estava marcado como pausado e uma tarefa nova da Expedição tinha começado, ela seguia rodando com gente online).
- `server.properties`: `view-distance` 10 → 8.
- `progressao/Registro.java`: registro de equilíbrio. `Progressao.ganharXp` (XP final, depois dos bônus), `Moedas.dar/darSemDerrubar` (ganho), `Moedas.cobrar` (gasto; o troco não conta), rendimento do banco e `TradeWithVillagerEvent` (compra = moedas por item, venda = item por moedas; câmbio de moedas não conta). A origem é a classe e o método que chamou (`StackWalker`). Soma por personagem, tipo e origem (e item nas lojas) com a foto do personagem (nível, rank, classe, raça, vida máxima, dano de ataque, armadura) e grava a cada minuto e ao parar em `<mundo>/frx_registro/AAAA-MM-DD.jsonl`.
- Painel: `lib/registro.ts` e `/admin/equilibrio` (menu Economia e itens → Equilíbrio).
- `testes/Testes.java`: `/frx teste x1` com jogadores falsos (`Boneco`, um `FakePlayer` que leva dano e fere como jogador: o do Forge é invulnerável e não fere). Escuta as etapas do dano (ataque em cada prioridade, ferida, dano) só para os bonecos. `X1`: `Duelo.teste` (o tick ignora), `lugarDeTeste`, `nomesDosKits`, `iniciarTeste`, `encerrarTeste`.

## 3.0.20 (27/11) — Mesa de Triagem só em terreno; XP acima do 50

- Curva de XP: `Progressao.xpParaProximo` multiplica por `1 + xpExtraPorNivel × (nível − nivelDificil)` acima de `nivelDificil`. Padrões 50 e 0,3 (`ConfigJogo.nivelDificil/xpExtraPorNivel`, seção progressao do painel, editáveis em Admin → Progressão). Ex.: nível 51 = 47 mil, 57 = 133 mil (antes 43 mil), 70 = 410 mil, 99 = 1,55 milhão.

- `Triagem.noTerreno`: a mesa só é posta (`BlockEvent.EntityPlaceEvent` em `TriagemEventos`) e só funciona (guardar, tela, craftar) dentro de um terreno comprado no mundo normal, de qualquer dono (quem coloca precisa poder construir ali). `baus0` só usa baús dentro de terrenos.
- `Triagem.temSaqueGuardado`: baú de estrutura que ainda tem tabela de saque (nunca aberto) fica de fora (ler o baú geraria o tesouro); baús do Lootr (um por jogador) e do Ender já ficavam.

## 3.0.19 (27/11) — Pesquisar e pegar pela Mesa de Triagem

- `blocos/MesaTela.java` + `cliente/TelaMesa.java`: clique na mesa abre a tela (guardar a mochila, com ou sem a barra; busca; abas de categoria; grade com tudo que há nos baús do alcance, somado por item e dados, até 1500 tipos; dica com até 3 baús onde está). Pegar: clique = uma pilha, Shift+clique = tudo que couber; o servidor tira dos baús (`extractItem`) e devolve o que não couber. Lê os baús só ao abrir e depois de cada ação. Shift+clique na mesa: guarda direto. Busca usa todos os baús do alcance (marcados ou não).
- Aba Craftar (`blocos/MesaCraft.java`, pacote `rede/AcaoCraft`): receitas `minecraft:crafting` (não especiais) do jogo e dos mods; a lista vem do gerenciador de receitas do cliente. Situação: ingredientes agrupados, quanto tem (baús + mochila sem a barra) e quanto precisa, máximo possível. Craftar: cada unidade monta uma grade 3×3 de verdade (`TransientCraftingContainer`), confere com `matches` e monta com `assemble` (receitas que passam dados adiante funcionam), entrega as sobras (`getRemainingItems`); ingrediente com opções usa o item que há em maior quantidade; se faltar, devolve o que tirou. Sem crafting em cadeia: ingrediente que falta e tem receita vira atalho para escolher a receita dele.

## 3.0.18 (27/11) — Mesa de Triagem

- Bloco `frxworld:mesa_triagem` (`blocos/BlocoTriagem.java`, `blocos/Triagem.java`, texturas próprias, receita: funil / tábua-mesa-tábua / tábua-baú-tábua). Clique: guarda a mochila (fora a barra rápida; com Shift, a barra menos a mão) nos baús, barris e armazéns do Sophisticated Storage em até 48 blocos para cada lado (8 abaixo, 16 acima; até 400 baús), só onde o jogador pode mexer (`Terrenos.podeUsar`). Rótulo do baú: placa colada (categorias e grupos), moldura (item de exemplo: empilhável = só aquele item, senão a categoria) ou o conteúdo (um tipo só = baú daquele item; 60% de uma categoria = baú da categoria). Ordem: item, categoria/grupo, baú que já tem o item, Diversos. Ficam: moedas, mochilas e shulkers. Lootr nunca recebe.
- Botão "Triagem" no alto dos baús e barris (`cliente/ClienteTriagem.java`, `blocos/TriagemEventos.java`): marca o baú (`frx_triagem` nos dados do bloco, nas duas metades do baú duplo). Com pelo menos um baú marcado no alcance, a mesa usa só os marcados. Armazéns do Sophisticated Storage não têm o botão (entram quando nenhum baú está marcado).
- Biblioteca: página "Mesa de Triagem" no livro Terras, Clãs e Comércio (e o botão Barrar monstros no de terrenos).

## 3.0.17 (27/11) — Minha conta melhor

- `Missoes.emAndamentoJson` + `DetalheJogador`: a ficha manda as missões aceitas e não entregues (`missoes`: título, rank, objetivo, progresso, pronta, urgente, recompensa).
- Site `/conta`: bloco "Missões em andamento" e contratos da Guilda (do `detalhe`, só para o dono), atalhos para as seções, títulos com ícone.
- `/api/painel/skin`: usa primeiro a skin do SkinRestorer (`skinDoSkinRestorer` em `lib/publico.ts`); antes caía no Steve com contas offline.
- Bestiário pessoal: `components/conta/bestiario.tsx` com o ovo da criatura (lista de entidades do mod) e ficha ao clicar (mod, tipo, link para imagens). `/api/painel/entidades` e `/api/painel/textura` liberados também para quem está logado na conta do site.

## 3.0.16 (27/11) — Código do site pelo admin

- `acesso/CodigoSiteAdmin.java`: `/frx site codigo <nick>` gera o código da conta do site para qualquer jogador que já entrou no servidor (vale 30 min), pela mesma rota do F9 (`/api/servidor/codigo-site`).

## 3.0.15 (27/11) — Escudos na progressão e prêmio de participação

- `ClassesEquip.ESCUDOS_SUPERIORES`: classe dos escudos de energia do Superior Shields (Curios). `AneisUnicos` barra equipar acima do rank (`CurioEquipEvent`) e devolve à mochila os já postos (espaço `superior_shield`, a cada 2 s).
- `Lojas.ESCUDOS`: escudos de mod no Armeiro, por patamar do nível (atual e anterior), filtrados pelo rank como o resto.
- Loot: `chests/masmorra` ganha um sorteio de escudo (60 em 113 de não vir nada); `chests/masmorra_chefe` ganha um sorteio de escudo raro.
- `Masmorras.colocarBauDoChefe`: quem fez 5% do dano ou mais ganha 500 cobre e 500 XP vezes (1 + geração).
- `/chefes`: nome padrão de cada masmorra (`NOMES_PADRAO`) quando não há registro.

## 3.0.14 (27/11) — Chefes voltam todo dia

- `ChefesMasmorra.ESPERA` e `ChefesCrepusculo.ESPERA`: 24 h (eram 7 e 3 dias). Mortes já registradas passam a valer a regra nova. Site `/chefes` e textos atualizados.
- Geração que cai: chefe vivo há 3 dias sem ser derrotado perde uma geração (`_vivo|<masmorra>|<tipo>` com `geracao` e `desde`; no Twilight, `colocadoEm`). O chefe carregado é reajustado na hora (`ChefesMasmorra.reajustar`).
- Prêmio: um baú do Lootr só (cada jogador abre o seu); os extras da geração (N/2, até 5) vão direto para a mochila de quem mais feriu (`frx_danos` no chefe). `Masmorras.chefeDerrotado` usa `ChefesMasmorra.ehChefe` (agora o Wroughtnaut e o Lich também deixam baú).
- `/chefes` (jogadores): situação dos chefes dos reinos e do Twilight. Aviso no chat 10 min antes de um chefe voltar.
- `ReinicioDiario`: pede `reiniciar` em `controle/pedido.txt` às 05:00 (config `manutencao.reinicioDiario`), só com o servidor vazio, ligado há 3 h ou mais, uma vez por dia (`<mundo>/frx_reinicio_diario.txt`).

## 3.0.13 (27/11) — Página dos Chefes, terreno sem monstros e baú de chefe protegido

- `Terrenos`: opção do dono `semMonstros` (botão "Barrar monstros" em Meus terrenos; `MONSTROS = 9`). `MobSpawnEvent.FinalizeSpawn` cancela monstro comum nascido por NATURAL, PATROL, REINFORCEMENT, EVENT e CHUNK_GENERATION; a cada 5 s some quem entrou andando (fora chefes, com nome, domados e tags `frx_`). `TelaTerrenos`: quatro botões na aba Meus terrenos.
- `Masmorras`: o baú de prêmio do chefe espera o corpo sumir + 3 s (no máximo 30 s) e fica 2 min protegido de explosão (`ExplosionEvent.Detonate`).
- `Masmorras.colocarBauDoChefe`: chefe da geração ✦N deixa 1 + N/2 baús (Lootr), sem encostar um no outro.
- `ChefesMasmorra`: conta a luta a partir do primeiro golpe de jogador (`frx_luta_ini`) e grava a última queda em `_ultimo|<masmorra>|<tipo>` (geração, matador, duração, quando); `ChefesCrepusculo` grava matador e duração no registro. Log com duração e golpe final.
- `ChefesCrepusculo`: `/frx crepusculo registrar <chefe>` registra, onde o admin está, um chefe do Twilight morto antes da regra (volta já na ✦1).
- `ClassesEquip`: escudo acima do rank não defende (`ShieldBlockEvent`).
- `acesso/Discord.java` + `discord.webhook` em `frxworld-common.toml`: avisos de invasão, Titã, chefe mundial, expedição nova e chefes que voltam (vazio = desligado; mesmo aviso no máximo a cada 10 min).
- Site: página `/chefes` (`lib/chefes.ts`, `components/publico/chefes.tsx`), no menu e no sitemap.
- `aventura/X1Diag.java`: diagnóstico temporário do "X1 sem dano" (registra cada etapa do golpe entre duelistas com `[X1DIAG]`). Remover depois de achar a causa.

## 3.0.12 (27/11) — Escudos em português

- `frxtraducao/lang/pt_br.json`: +256 linhas dos quatro mods de escudos (nomes, encantamentos, dicas, sons). Textos do livro do Botania ficam em inglês.

## 3.0.11 (27/11) — Escudos novos

- Pack: Spartan Shields, New Shield Variants, Forti Shields e Superior Shields (+ MonoLib e Kotlin for Forge; Curios atualizado).

## 3.0.10 (26/11) — Titã, chefes que voltam mais fortes e correções

- `Tita`/`TitaEntidade`: anda mais rápido, cabeça segue o jogador, passos com poeira; golpes novos com aviso (varrida, pedra arremessada com círculo de fogo, rugido abaixo de 50%).
- `ChefesMasmorra`: gerações (`frx_geracao`, até 10): +25% de vida, +15% de dano, +2 de armadura e +5% de firmeza por geração; nome com "✦N"; aviso e barra mostram a geração.
- `reinos/ChefesCrepusculo.java`: chefes do Twilight Forest renascem 3 dias depois de mortos (recoloca o invocador e reativa a construção), com as mesmas gerações. Admin: `/frx crepusculo chefes|renascer`.
- `Invasoes`: onda só acaba com mortes de verdade (`mortos`), quem foge além de 70 blocos volta, a horda vai embora sem defensor por 2 min, e invasores de outra invasão (marca `frx_inv_<início>`) somem ao carregar e numa varredura a cada 30 s.
- `Codex.descrever` devolve as linhas de runa (`Runas.reescreverLore`) e de bênção (`Bencao.reescreverLore`); reparo único por item (`frx_lore2`).
- `Expedicao`: Pedra de Teleporte e pergaminhos de waystone saem da Expedição; estruturas extras carregam os pedaços antes do `/place` (antes falhavam com "not loaded").
- Site: vaga-lumes, anéis rúnicos, reflexo dourado, cartões com brilho e blocos que aparecem ao rolar; página Minha conta renovada (expedições e habilidades).

## 3.0.9 (26/11) — Tudo em português e site novo

- `frxtraducao` (namespace próprio, porque o pt_br do Mowzie's Mobs está quebrado): mais de 7 mil textos de mods traduzidos.
- `Expedicao`: estruturas só de mods de exploração, sem repetir na área e com as famílias das últimas 6 expedições no fim da fila (`usadas`).
- Site reorganizado em páginas (`casca.tsx`, `blocos.tsx`, `inicio.tsx`): rankings, aventureiros, mundo, biblioteca, novidades, mods, entrar; expedição em destaque no início.
- `Pokebola`: bicho domado pelo próprio jogador (inclusive dragão) sempre cabe; NPC "Treinador de Criaturas" com skin no painel. `Populacao` não apaga feras domadas nas capitais.

## 3.0.8 (26/11) — Expedições em terra firme

- `Expedicao.centro`: o centro de cada área é escolhido (uma vez, com o mundo carregado) até 1000 blocos em volta do centro de fábrica, pela maior fração de terra numa grade de 9×9 amostras e com o centro em terra, pelos biomas do gerador (sem gerar terreno). Guardado em `centros` no estado; histórico atualizado. A limpeza guarda +1000 blocos de folga para áreas ainda sem centro. Pórtico de volta antigo é desfeito quando o centro muda. Admin: `/expedicao novocentro`.
- `MapaJm.mostrarEm` + `AreasMapa` com campo `dim`: desenhos do JourneyMap em outras dimensões. Na expedição: pórtico de volta (`expedicao_volta`, verde) e contorno da área (`expedicao_area`), ao entrar e ao logar lá dentro.
- Estruturas extras na expedição: depois de pré-gerar a área (servidor vazio), uma grade 6×6 com sorteio recebe estruturas de mods de exploração (`/place structure`, uma a cada 2 s, só com o servidor vazio; até 5 tentativas por lugar quando o bioma não combina). Lista montada do registro, filtrando mods (`MODS_EXPLORACAO`) e nomes (oceano, Nether, End, mina, portal em ruínas...). Estado `povoada`. Admin: `/expedicao estruturas`.
- `reiniciar-painel.bat` com fim de linha do Windows (CRLF; com LF o cmd se perdia nos rótulos e travava no meio) e registro de cada passo em `logs/reiniciar-painel.log`.
- Site: `/expedicoes` quebrava com expedição aberta (formatação de data importada de um componente de cliente); as funções foram para `app/expedicoes/visual.tsx`.
- `HudSistema`: a caixa do Sistema fica de 5 a 14 s conforme o tamanho do texto.

## 3.0.7 (26/11) — SEO do site

- `layout.tsx`: `metadataBase` (craft.frgomes.com.br), título padrão com modelo, descrição e palavras-chave (Minecraft RPG, MMO, MMORPG, modpack), Open Graph e Twitter em pt-BR, canônico.
- Início: título "Servidor de Minecraft MMORPG e RPG (modpack Forge 1.20.1)", dados estruturados schema.org (WebSite + VideoGame) e subtítulo visível no topo.
- `robots.ts` (bloqueia /admin, /api, /login, /conta), `sitemap.ts` (início, /expedicoes e cada expedição) e `opengraph-image.tsx` (imagem de prévia 1200×630 gerada).
- Painel, login e conta com `noindex`; expedições com título, descrição e canônico próprios.

## 3.0.6 (26/11) — Pontos públicos no mapa

- Docs: `README.md` virou a vitrine do projeto (o que tem no mundo, como entrar, pastas); o passo a passo de instalação foi para `docs/00-instalacao.md`.
- `protecao/PontosMapa.java`: a cada 10 s lê pela API de servidor do JourneyMap os pontos de cada jogador online que estão no grupo "Público" (criado pelo mod para cada um) ou com nome começando por "*", só no mundo normal; desenha para os outros (`MapaJm`, id `pub_<dono>_<guid>`) e tira quando o dono apaga. Limite por rank (F 3, E 4, D 5, C 6, B 7, A 8, S 10). Guardado em `<mundo>/frx_pontos_mapa.json`. Admin: `/frx mapa publicos`, `/frx mapa apagarpublico <n>`.

## 3.0.5 (26/11) — Armaduras samurai, Paladino com escudo e reinos no mapa

- `LaminasSamurai.armaduras`: bônus por peça nas armaduras do Samurai Dynasty pelo material (comum: +1 armadura e 0,5 resistência; joia: +2, +1,5, +meio coração; suprema — netherite, Battlemage, Warden: +3, +2,5, +1 coração, +5% contra repulsão).
- `habilidades/EscudoPaladino.java`: Paladino com escudo na mão leva 15% menos dano; bloqueio devolve 30% do golpe corpo a corpo e cura meio coração (até 2 por segundo).
- `protecao/PontosMapa.java`: `/frx mapa pontos` e `/frx mapa limparpontos` (apaga no servidor os pontos globais do JourneyMap de reino, de teste e repetidos).
- Biblioteca (`painel/src/lib/livros.ts`): livro "Terras Inexploradas"; páginas Anéis (Guilda), Bênção da Capitã Hinata (Economia), Treinador de Criaturas (Terras), Equipamento samurai (Depois do Netherite), Sala do Tempo (Raças), Titã, caderno negro e Duelos X1 (Eventos); masmorras dos reinos com pórticos e renascimento. Migração `20261126140000_descricoes_assassino` (Passo Fantasma e Mil Cortes).
- `EntradasMasmorra.marcarReinos`: contorno e nome de cada capital no JourneyMap de todos (`MapaJm`, id `reino_<id>`), uma vez por sessão.

## 3.0.4 (26/11) — Anéis, habilidades e Assassino

- `Habilidades.domado`: habilidades (e o Despertar) não acertam TamableAnimal domado, cavalo/lhama domados, OwnableEntity com dono nem NPCs (`frx_npc`, `frx_cidadao`).
- Assassino (`Especiais`): `atordoar` (o alvo não ataca por ~1 s); Passo Fantasma atordoa; Mil Cortes (código `mil_cortes`) virou 6 golpes em volta do alvo (atrás, lados, frente), dividindo o dano; Dança da Morte com um salto a cada 6 ticks, rastro de sombra, partículas e volta com rastro; erros agora vão para o log.

- Anel de Vida: `ringHealthHearts = 0` no `ringsofascension-common.toml`; `AneisUnicos.vidaDoAnel` dá a vida pelo rank da Guilda (F 2, E 3, D 4, C 5, B 6, A 8, S 10 corações), conferido a cada 2 s.

- Tabela `frxworld:chests/labirinto_salao` (a de chefe de masmorra com o Anel de Voo), usada pelos 2 baús Lootr de chefe do salão seguro do Labirinto (1304, 65, 1783 e 1785).
- `frxworld:chests/masmorra_chefe` sem o Anel de Voo.
- `server/kubejs/data/ringsofascension/loot_modifiers/mythic/flight.json`: desliga a chance de 1% do anel nos baús das cidades do End.

## 3.0.3 (26/11) — Anéis por rank e voo com fôlego

- X1: em duelo sem kit, os anéis (espaço `ring` do Curios) saem na foto (`aneis`) e voltam no fim; com kit sorteado continuam saindo todos os acessórios.
- `protecao/VooAnel.java`: fôlego de voo igual para todas as classes (90 s de voo, recarga em 45 s no chão, volta a voar com 25%); combate (bater ou apanhar de criatura/jogador) corta o voo por 5 s; sem voo na Torre, em X1, na Fenda e com chefão a até 48 blocos. Só derruba o voo em andamento (o anel reativa o "pode voar" a cada tick). Voo de outra fonte (forma de ave do Druida) não é afetado.

- `ring.json` do Curios: 27 espaços (todos os anéis do Rings of Ascension).
- `AneisUnicos`: modificador permanente de espaços por rank da Guilda (F 2, E 4, D 7, C 11, B 15, A 20, S 27; admin no criativo 27). Ajusta ao entrar e a cada 2 s (subiu de rank, libera na hora); ao diminuir, junta os anéis nos primeiros espaços e devolve o resto à mochila antes de o Curios encolher.

## 3.0.2 (26/11) — Katanas mais fortes

- `armas/LaminasSamurai.java`: dano a mais na mão principal para as lâminas do Samurai Dynasty (Epic Samurais): katana +3, katana de netherite +4, katanas de yokai +5, wakizashi +2/+3, odachi +3/+4. Raridade e forja seguem calculadas sobre o dano original.

## 3.0.1 (26/11) — Expedições no site

- Mod: estatísticas por conta em cada expedição (tempo, chunks diferentes, estruturas descobertas, chefes, baús Lootr, quedas), guardadas em `frx_expedicao_stats.json` e enviadas ao painel (`POST /api/servidor/expedicoes`) a cada minuto com gente lá e no fechamento da troca.
- Banco: `Expedicao` (com tipo, nome, descrição, modificadores e regras para expedições especiais) e `ParticipacaoExpedicao` (ligada ao uuid do `Jogador`).
- Site: `/expedicoes` (atual, contagem pelo relógio do servidor, quem está lá, ranking, números gerais, histórico) e `/expedicoes/[numero]` (detalhes, destaques, ranking). Ficha do jogador com a seção Expedições. Pesos do MVP na Configuracao `expedicao_pesos`.

## 3.0.0 (26/11) — Terras Inexploradas

- Mundo `frxworld:expedicao` (geração do Mundo Normal) e `aventura/Expedicao.java`: área nova de 2000 × 2000 a cada 2 dias às 05:00, troca ao vivo ou ao ligar, limpeza das regiões velhas ao ligar, pré-geração com o Chunky.
- Pórtico de entrada (Rank D+) e de volta; morte lá volta com os itens e bloqueia 30 min; portais, waystones, camas e âncoras bloqueados lá.
- Comando `/expedicao` (info, sair, portal, ir, abrir, fechar, trocar, historico). Começa fechada.

## 2.0.16 (26/11) — Pré-geração com o servidor vazio

- Tarefa do Chunky no Mundo Normal: quadrado de raio 5000 centrado em 0,0 (todos os reinos e a volta). Os ±3000 já estavam gerados.
- Mods novos: Fossils and Archeology: Revival (com TerraBlender e More Hitboxes). O Jurassic Saga chegou a entrar, mas derrubou o servidor ao gerar terreno ("Feature order cycle" com os biomas do Terralith) e foi retirado. A pré-geração foi retomada depois deles, para os fósseis aparecerem na faixa nova.
- `acesso/PreGeracao.java`: `chunky pause` quando alguém entra; `chunky continue` depois de 2 minutos com o servidor vazio.

## 2.0.15 (26/11) — Reiniciar só o painel

- `reiniciar-painel.bat` (novo): confere o código do painel (`tsc`; com erro, cancela e o painel atual fica no ar), avisa a sentinela, fecha só os processos do painel (porta 3000 e `npm run start`/`next start`, nunca o Java), compila se o código mudou, sobe o painel, que assume o jogo, e liga uma sentinela nova. Registra em `logs/agente-eventos.log`.
- Botão "Reiniciar só o painel" na aba Servidor (`acao: "reiniciarPainel"` em `/api/painel/servidor`, `reiniciarSoPainel()` em `lib/servidor-mc.ts`, que roda o .bat separado do painel).
- Comando `/frx painel reiniciar` (`acesso/ComandosArquivo`): roda o mesmo .bat a partir do servidor. Pelo arquivo `server/frx_comandos.txt` funciona mesmo com o painel travado.

## 2.0.14 (26/11) — Jogo separado do painel

- Causa das quedas "silenciosas": o Java era filho do `next start`; no Windows, o node coloca os filhos num job que é encerrado junto com ele. Quando o painel morria, o Minecraft morria no mesmo segundo, sem log.
- `painel/src/lib/servidor-mc.ts`: o Java nasce com `detached` (fora do job do node). Painel novo com a porta 25565 ocupada **adota** o servidor: console pelo `server/logs/latest.log` e comandos por `server/frx_comandos.txt`; detecta o fim pela porta fechando.
- `acesso/ComandosArquivo.java` (novo): o servidor lê `frx_comandos.txt` a cada 0,5 s, apaga e executa as linhas como console.
- `controle/sentinela.ps1`: se só o painel morreu, pede `ligar` (sobe só o painel) em vez de `reiniciar`; a foto da queda inclui `logs/painel-saida.log`.
- `iniciar-frx.bat`: com o Minecraft no ar e o painel fora, não mexe nos mods do servidor (`SOPAINEL`).
- `desligar-frx.bat`: servidor sem painel recebe `stop` pelo arquivo e tem até 2 min para salvar antes de qualquer encerramento à força.
- `painel/src/instrumentation.ts` (novo): `logs/painel-saida.log` com a memória do painel a cada minuto, quem chamou `process.exit` (com a pilha), o código de saída e exceções não tratadas. Sem nada ali numa queda = o painel foi encerrado por outro programa.

## 2.0.13 (26/11) — Suporte de armadura protegido e Anel de Voo no rank B

- `Terrenos.aoMexerNoSuporte` (`EntityInteractSpecific`, permissão USAR, como os baús): o clique no suporte de armadura não passava pelo `EntityInteract`.
- `AneisUnicos`: Anel de Voo (`ringsofascension:ring_flight`) só com rank B da Guilda. Barra no `CurioEquipEvent` e, a cada 2 s (`conferirVoo`), tira o anel de quem está abaixo, devolve à mochila, corta o voo e dá Queda Lenta por 10 s.
- `Terrenos.aoAcertarDecoracao` (`ProjectileImpactEvent`), `aoFerirSuporte` (`LivingAttackEvent`) e `aoExplodir` (agora também tira das entidades atingidas suportes, molduras e quadros dentro de lote).

## 2.0.12 (26/11) — Bênção da Capitã Hinata e Pokébola

- `reinos/Bencao.java` e `cliente/TelaBencao.java` (novos): a sábia de Lubelius (papel `sabio`, reino `lubelius`) abençoa peças de armadura vestidas. Tag `frx_bencao` {classe, grau} no item e uma linha de descrição. O bônus entra em `Talentos.bonus` (somado ao dos talentos) e `Talentos.aplicar` é refeito quando uma peça abençoada é vestida ou tirada (`LivingEquipmentChangeEvent`).
- `Dialogos`: opção "Pedir a bênção para a minha armadura" (só em Lubelius); `AcaoMenu` tipo `bencao`; `ClienteMenus` abre a tela.
- **Pokébola** (`criaturas/Pokebola.java`, `cliente/TelaPokebola.java`, novos): item `frxworld:pokebola` e projétil `frxworld:pokebola` (desenho com `ThrownItemRenderer`). Captura (`recusa` + chance) e solta com `EntityType.loadEntityRecursive` (UUID novo). Treinador: aldeão sem IA com a marca `frx_treinador`, criado por `/frx pokebola treinador`; tela pelo `AbrirMenu`/`AcaoMenu` tipo `pokebola`. Contador de compras em `frx_pokebolas` (dados persistentes). `Terrenos.podeUsar` (novo, público).
- Esfera Portátil de Pets aposentada: `Pokebola.esferaAposentada` cancela a captura (`AttackEntityEvent`) e `server/kubejs/server_scripts/frx_esfera_aposentada.js` tira a receita. O mod continua instalado só para quem ainda tem bicho dentro poder soltar.
- Mods novos no pack (ver [06-mods-externos.md](06-mods-externos.md)).

## 2.0.11 (25/11) — Pórtico menor para capital apertada

- `EntradasMasmorra.lugar`: tenta, nesta ordem, 7×7, 5×5 e 3×3 a céu aberto e depois 5×5 e 3×3 em rua coberta (piso procurado até 14 blocos acima ou abaixo do chão do reino). `porticoMenor` constrói as versões de 5×5 (quatro pilares) e 3×3 (só o portal).

## 2.0.10 (25/11) — Contador do chefe e ajuste dos pórticos

- `ChefesMasmorra.barras`: uma `ServerBossEvent` roxa por chefe morto, com "☠ <nome> foi derrotado · volta em 6d 23h 14min 05s", atualizada a cada segundo, para quem está na masmorra (a até 90 blocos do salão do chefe ou dentro do raio da masmorra, e a até 45 blocos de altura dele).
- `EntradasMasmorra`: estrutura descida de propósito conta como enterrada (a `demonios-forja` tinha virado "de superfície"); `lugarNoReino` aceita qualquer altura de chão na superfície (7×7 com até 1 bloco de desnível, no máximo 3 acima do ponto mais baixo em volta) e procura até a borda da capital; falha de lugar não fica gravada e é tentada de novo a cada início; `refazer` também refaz o pórtico do reino.

## 2.0.9 (25/11) — Pórtico de masmorra em toda capital, masmorras novas e chefes

- `EntradasMasmorra`: cada masmorra ganha um pórtico **dentro do reino dela** (`ligarAoReino`, registro em `<mundo>/frx_portais_reino.txt`). O lugar é escolhido sozinho (`lugarNoReino`: espiral a partir da praça até um 7×7 plano e livre, longe dos NPCs). Masmorra enterrada: o pórtico leva à primeira sala. De superfície: leva ao marco ao lado da construção, que virou portal de volta. A saída devolve ao pórtico por onde o jogador entrou (`ORIGEM`).
- Masmorra embaixo de capital sem entrada marcada: `montar` escolhe o lugar do pórtico sozinho (antes pedia `/frx masmorra portal`).
- Mapa: `marcarNoMapa` pinta cada pórtico de reino no JourneyMap (`MapaJm`, id `masmorra_<id>`), uma vez por sessão do jogador.
- `ChefesMasmorra`: `graveyard:lich` conta como chefe; primeiro chefe automático (`garantirInicial`, salão achado por `EntradasMasmorra.salaGrande`) para `leste-mosteiro` (Ancient Remnant), `sakura-gorgona` (Lich) e para as masmorras `oeste-*` e `demonios-*` (pelo tipo da estrutura colocada).
- Painel: `api/servidor/masmorras` semeia uma vez `oeste-cidadela` e `demonios-forja` (chave `masmorras_reinos_2_0_9` em Configuracao).

## 2.0.8 (24/11) — Chefes de masmorra renascem, Titã em partes e NPCs sem portal

- `aventura/TitaParte.java` (novo, `PartEntity`): tronco e cabeça como partes; `TitaEntidade` virou multipartes (`isMultipartEntity`, `getParts`, ids consecutivos em `setId`) e a caixa própria cobre só as pernas (`sized(9, 13.5)`). Motivo: o jogo só procura entidades perto do bloco dos pés, então a caixa única de 35 blocos não era atingida no alto.
- Vida fixa de 5.000 (`Tita.VIDA`), no lugar de 4.000 por jogador.
- `NpcsReino.semPortal` (`EntityTravelToDimensionEvent`): cancela a troca de dimensão de entidades com as marcas `frx_npc` ou `frx_cidadao` e das do mod `easy_npc`.
- `reinos/ChefesMasmorra.java` (novo): chefe (`forge:bosses` + Ferrous Wroughtnaut) morto a até 110 blocos de uma masmorra do `frx_masmorras.txt` renasce 7 dias depois, no lugar onde apareceu (`frx_origem`), com o mesmo nível. Estado em `<mundo>/frx_chefes_masmorra.json`. Comandos `/frx masmorra chefes|renascer|chefe <tipo>`.

## 2.0.7 (24/11) — Titã maior e no mapa, reputação e regras do X1

- `Tita.vencer`: `Reputacao.ganhar(p, "lubelius", 150 ou 300, false, false)` para quem causou dano (sem mexer no reino rival).
- XP da vitória: 10% do nível (era 25%).
- Titã 3x maior: `sized(10, 35)`, `RenderTita.ESCALA = 18`; pisão com aviso a 20 blocos, anel e dano a 14, 2,5 s para sair; nuca a partir de +20; marcações do mapa 3x maiores.
- **X1:** com kit, `equipar` chama `guardarAcessorios` (Curios por reflexão, `getEquippedCurios`), que guarda tudo na foto (`curios`) e esvazia os espaços; `restaurar` devolve nos mesmos espaços. Regra nova `vidaIgual` (bit 64 das regras empacotadas): `igualarVida` no "Lute!" põe um modificador transitório em MAX_HEALTH (40 com kit; a menor das duas sem kit); sai em `restaurar`. `TelaX1` ganhou o botão "Vida" (7 regras, passo de 14 px).
- `Tita.mapa`: usa `protecao/MapaJm` para pintar o Titã (`tita`) e a rota (`tita_rota0..15`) no JourneyMap de todos; `encerrar` remove.

## 2.0.6 (24/11) — Titã à solta

- **Titã** (`aventura/Tita.java`, `aventura/TitaEntidade.java`, `cliente/RenderTita.java`, novos): entidade `frxworld:tita` (corpo de jogador em escala 6, sem IA); a marcha, o pisão, o cambaleio, a barra e as recompensas ficam em `Tita.tick`. Estado em `<mundo>/frx_tita.json` (`dia`, `lojasAte`).
- Sorteio: 1 vez por dia real, 3+ jogadores online, 4% por minuto. O corpo só existe onde o mundo está carregado; fora disso a marcha continua só nos números.
- `NpcsReino.aoInteragir` consulta `Tita.lojasFechadas` para os NPCs de Lubelius (menos o papel `rei`).
- Painel: papel de skin `tita` em `lib/npcs.ts` (chave `papel:tita`); música pelo disco de código `luta_tita`.
- Comandos `/frx tita iniciar|parar|abrirlojas`.

## 2.0.5 (24/11) — Sala do Tempo: saída

- `SalaTempo.tick`: a saída (agachar no círculo do centro) é conferida antes do atalho do criativo, que antes prendia o jogador; não exige mais estar no chão. Barra de ação sempre lembra a saída.
- `SalaTempo.construir` cria um `text_display` "SAÍDA" sobre o círculo (tag `frx_sala_txt`); rodar `/frx sala construir` de novo depois de atualizar.

## 2.0.4 (24/11) — Death Note invoca a Morte

- `aventura/DeathNote.java` refeito: sai a contagem de 40 s; `cacar(alvo)` cria uma `Cacada` (mapa `CACADAS`) e invoca a Morte (`born_in_chaos_v1:lifestealer`, depois `lifestealer_true_form`; 1.000 de vida por fase, tag `frx_morte`, barra de chefe).
- `perseguir` roda a cada 10 ticks: mantém o alvo, refaz a Morte perto dele se ele se afastar mais de 48 blocos ou trocar de dimensão, guarda a vida quando o alvo sai do jogo ou entra em X1, e adota a entidade nova quando o mod troca a forma sozinho.
- Golpe da Morte no alvo: no mínimo 12% da vida máxima. Morte do alvo durante a caçada entra em `semPena` (sem custo). Morte marcada sem caçada (depois de reinício) é barrada em `EntityJoinLevelEvent`.

## 2.0.3 (24/11) — Death Note, Sala do Tempo, X1 no site e Vegeta com mais vida

- **Death Note** (`aventura/DeathNote.java`, `cliente/TelaDeathNote.java`, novos): item `death_note`; sorteio a cada hora (15%, 2+ jogadores no mundo normal); `AcaoHabilidade.DEATH_NOTE = 10` (texto = nome do alvo); nesta versão o alvo morria após 40 s (mudou na 2.0.4); morte sem custo via `DeathNote.semPena`, que entra em `Esferas.imortal`. Comandos `/frx deathnote soltar|dar`.
- **Sala do Tempo** (`aventura/SalaTempo.java`, novo): sala em 26000, 200, 26000 (área `sala_tempo` no `frx_protegidas.txt`), passagem no salão do Templo Karin (`SalaTempo.porta`, chamada também por `Karin.construir`); rank B, 30 min por dia (`frx_sala_dia`/`frx_sala_seg` nos dados persistentes); XP ×2 em `Progressao.ganharXp`; dano ×2; monstros de treino com `Zonas.aplicarNivel`. Comandos `/frx sala construir|ir`.
- `Vegeta.VIDA_BASE` 700 → 1000 (por participante).
- `X1.registrar` grava também `historico` em `frx_x1.json` (últimos 60 duelos: quando, nomes, vencedor, placar, melhor de 3, kit, habilidades, arena).
- Site público: `lib/publico.ts` lê `frx_x1.json` (`x1.ranking` com os 10 que mais venceram e `x1.lutas` com as 15 últimas) e `components/publico/site.tsx` ganhou os cartões "X1 — quem mais venceu" e "X1 — últimas lutas".

## 2.0.2 (23/11) — X1, Saiyajin visível e proteção contra monstros

- **X1** (`aventura/X1.java`, `cliente/TelaX1.java`, novos): duelo combinado em arena pela aba X1 do inventário; arenas e placar em `frx_x1.json`; comandos `/x1` e `/frx arena`. Ganchos em `AcaoMenu` (tipo `x1`), `TelaStatus` (aba), `Habilidades`, `Sombras`, `Despertar`, `Suprema`, `ClassesEquip`, `Torre`, `Fenda`, `Corridas`, `Dungeons` e `AreasProtegidas.noLabirinto`. Detalhes em [sistemas/x1.md](sistemas/x1.md).
- `Esferas.entregar`: título na tela e som para todos os jogadores online, além da mensagem no chat.
- Curios: espaços de anel de 10 para 15 (`server/kubejs/data/frxworld/curios/slots/ring.json`).
- `RacasJogador.disfarcada`: a raça Saiyajin não se disfarça (aparece no nome e no TAB).
- `AreasProtegidas`: `LivingDestroyBlockEvent` e `EntityMobGriefingEvent` barrados dentro das áreas não livres; baldes não despejam (`RightClickBlock`). A waystone do Templo Karin já estava coberta: a área impede quebrar e o Waystones está com `restrictRenameToOwner = true` (waystone sem dono: só admin no criativo edita).

## 2.0.1 (23/11) — Santuário maior e skin do Vegeta pelo painel

- `Karin`: `RAIO_ARENA` 13 → 30 e `RAIO_AREA` 35 → 45; topo refeito (plataforma de raio 30 com bojo em meia esfera, templo de cúpulas douradas ao norte, 4 mirantes, fileiras de ciprestes, círculo de duelo dourado de raio 11, alçapão na chegada da escada). Área `karin` do `frx_protegidas.txt` ampliada para (2015..2105, 1595..1685). `Vegeta` segura o chefão a `RAIO_ARENA − 2,5` do centro. Waystone "Templo Karin" na ponta sul do santuário (API do Waystones por reflexão, como nos reinos).
- Painel → NPCs e skins: papéis `vegeta` e `vegeta_ssj` (chaves `papel:vegeta` e `papel:vegeta_ssj`); `RenderVegeta` usa a skin do painel quando existe (`SkinsNpcCliente.porChave`). Sem a skin transformada, a fase dourada usa a mesma skin normal do painel.

- Radar do Dragão: além da lista no chat, `Esferas.radar` manda `AbrirMenu "radar"` (pontos desta dimensão e as linhas) e a `cliente/TelaRadar` desenha o visor redondo com grade, pontos e 4 alcances (250, 1.000, 4.000 e 16.000 blocos).

## 2.0.0 (22/11) — Raça Saiyajin, Templo Karin e Príncipe Vegeta

- Raça lendária **Saiyajin** (`racas/DefRacas.java`, efeito `saiyajin`): +15% dano, +2 corações, fome +50%. Liberada só por `RacasJogador.liberarRaca` (vitória contra o Vegeta).
- `racas/Saiyajin.java` (novo): transformações Super Saiyajin 1/2/3 (tecla U, `AcaoRaca.TRANSFORMAR`), animação de 2 s, bônus por forma, choque nas formas 2 e 3, fome extra, limite e cansaço da forma 3, Zenkai (`frx_zenkai`). Visual pelo campo `aura` do `SyncRacaVisivel` ("saiyajin:N"); `CamadaRaca.cabeloSuper` desenha o cabelo.
- `aventura/Karin.java` (novo): Templo Karin em (2060, 1640), construído por `/frx karin construir`; regras da área (sem élitro, voo, montaria, pérola, coro; subida sem apoio cortada; ventania acima de 160; sem monstros naturais). Área `karin` em `frx_protegidas.txt`.
- `aventura/Vegeta.java` e `VegetaEntidade.java` (novos): entidade `frxworld:principe_vegeta` com renderizador `cliente/RenderVegeta` e texturas originais; luta com escala por participantes, ataques avisados, fases, barra de chefe, música pelo disco `luta_vegeta` e liberação da raça.
- `musica/Discos`: `def(codigo)` e `som(codigo)` públicos; discos `luta_...` fora da loja.
- Livro "Raças" (`painel/src/lib/livros.ts`): Saiyajin, transformações e Templo Karin.
- **Esferas do Dragão** (`aventura/Esferas.java`, novo): itens `esfera_1..7` e `radar_dragao` (mercador, 50 ouro), estado em `frx_esferas.json`, queda na morte fora do túmulo, Shenlong em `block_display` (tag `frx_shenlong`), 8 desejos pela `cliente/TelaShenlong` (`AbrirMenu "shenlong"`, `AcaoHabilidade.SHENLONG`). Ganchos: `Progressao.ganharXp` (XP em dobro do clã), `EventosMorte` (Imortalidade), `Clas.idsDe`, `Lojas.mercador`. Comandos `/frx esferas ver|espalhar`.
- `armas/Reliquias`: material Alvorecer com durabilidade 0 (inquebrável; as peças gastas deixam de ter barra).

## 1.4.5 (22/11) — Mariposas e estabilidade do painel

- Alex's Caves, Cavernas Desoladas (`alexscaves:forlorn_hollows`): biome modifiers do core mod `data/frxworld/forge/biome_modifier/forlorn_menos_morcegos.json` (tira o morcego, que vinha com peso 10 em bando de 8 e enchia o limite de ambiente) e `forlorn_spawns_ajustados.json` (morcego peso 4 em 1–2; Gloomoth +25 de peso em 4–6, somando ao 20 original).

- Quedas: em 22/11 16:33 o painel (node) travou com WerFault e o Minecraft, que estava `detached`, ficou órfão (rodando sem painel; comandos davam 409). A causa das quedas é o node travar, não Ctrl+C. Voltou o spawn sem `detached` (se o painel cai, o jogo cai junto e a sentinela religa os dois).
- `iniciar-frx.bat` sobe o painel com `NODE_OPTIONS=--report-on-fatalerror --report-uncaught-exception --report-directory=logs\node`, para o próximo travamento deixar um relatório com a causa.

## 1.4.4 (22/11) — NPCs com espaço próprio

- `reinos/NpcsReino.espaco` (a cada 100 ticks, NPCs a até 48 blocos de algum jogador, menos guardas): NPC a menos de 1 bloco (horizontal) de outro anda para o bloco livre mais próximo (`blocoLivre`, raio 1 a 3, chão firme, pés e cabeça sem colisão, sem líquido, longe de outros NPCs) e o log registra a troca.
- Distrito Sakura (`leste-sakura`): Leiloeiro, Mercador de Escravos, Costureira e Mercador de Discos estavam no mesmo bloco de Cozinheiro, Cambista, Mestre do Jardim e Armeiro Samurai; movidos pelo console.
- Gaiola do Supplementaries: tag `data/supplementaries/tags/entity_types/cage_catchable.json` no core mod (tartaruga, `naturalist:tortoise`, `alexsmobs:terrapin`) e `cage_allow_all_babies = true` em `server/config/supplementaries-common.toml`.
- Tradução nova: `assets/petcapturetool/lang/pt_br.json` (Esfera Portátil de Pets).
- Labirinto do Dragão: geradores enfraquecidos pelo console (ver `docs/sistemas/protecao-labirinto.md`).

## 1.4.3 (22/11) — Invocações no PvP e quedas pelo painel

- `Habilidades.inimigo(p, e)`: invocação de outro jogador vale como alvo quando o dono dela tem `Sombras.pvp` ligado e o PvP do servidor está ativo; `Despertar.inimigo(p, e)`/`hostil` seguem a mesma regra. Antes as magias passavam direto pelas invocações.
- `Sombras.SeguirDono`: com alvo marcado (`frx_foco`) e alvo atual, a sombra não volta para o dono enquanto estiver a menos de 48 blocos dele.
- Painel (`lib/servidor-mc.ts`): o Java sobe com `detached: true` (grupo de processos próprio) e o painel ignora SIGINT/SIGBREAK/SIGHUP, registrando no log. As quedas "silenciosas" eram Ctrl+C/Ctrl+Break na janela do painel: morria tudo abaixo do `cmd /k`, que ficava vivo.
- `aventura/Enigma.bloqueado` sempre falso: vencer um enigma do grupo não impede mais os outros (o progresso de quem estava bloqueado continua de onde parou).
- Tradução: `assets/artifacts/lang/pt_br.json` do core mod ganhou 44 chaves do Artifacts 9.5.19 que faltavam no pt_br do próprio mod (5 itens, dicas, teclas, conquista e níveis de ferramenta). Regras de jogo e tela de configuração ficaram em inglês (só admin vê).

## 1.4.2 (22/11) — Armaduras lendárias, forja até +15, corrida em grupo e mais runas por rank

- `habilidades/Sombras.marcarAlvo`: marcar um jogador agora depende só de `pvp(p)` ("Dano em jogadores" do Exército). Ligado, a tropa ataca o marcado mesmo sendo do mesmo clã (saiu o bloqueio `Clas.mesmoCla`); desligado, avisa para ligar a opção.
- **Habilidades em jogadores**: `Habilidades.pvp(p)` (NBT persistente `frx_hab_pvp`, desligado por padrão) e `alternarPvp`, pela ação `AcaoHabilidade.PVP` e botão "Dano em jogadores" na `TelaHabilidades` (`SyncHabilidades` ganhou o campo `pvp`). `Habilidades.inimigo(p, e)` passa a aceitar jogador quando o dono ligou e `isPvpAllowed()`, sem olhar clã; o Despertar usa `Despertar.inimigo(p, e)`/`hostil` (Chuva de Luz, Explosão, Estandarte e Cúpula). O roubo do Ladino segue só em criaturas.

- **Armaduras lendárias** (`armas/Lendarias.java`, `aventura/ConjuntosLendarios.java`, novos): Draconiana (B), Abissal (A) e Celestial (S) pela mesa de ferraria a partir do netherite; materiais Escama Draconiana, Essência Abissal e Fragmento Celestial (dragões do Ice and Fire, `Externos`, chefes da Torre, Dragão do Fim); bônus de conjunto; texturas próprias.
- **Forja +11 a +15** (`Armas.NIVEL_MAX` 15, `Forja`): só Rank A/S, custos fixos com Essência/Fragmento; tela da forja mostra o aviso de rank.
- Livro "Depois do Netherite" (`livros.ts`) e falas novas do armeiro.

- `aventura/Runas.java`: vagas de runa por item pelo rank de quem encaixa na bigorna (`vagas`: 2 até D, 3 C, 4 B, 5 A/S; antes 2 fixo), com aviso quando não cabe.

- `aventura/Corridas.java`: ao clicar em Iniciar, todos os jogadores do jeito certo a até `raio + 1` da largada (e fora de outra corrida) largam juntos (`Grupo`); na chegada, colocação para o grupo, 5 ouro para o 1º de uma largada com 2 ou mais e, quando o último chega ou desiste, o resultado vai para o chat. Placar gigante mostra todos que estão correndo.
- Volta mais rápida (pistas de 2+ voltas): cada volta é cronometrada; a melhor fica em `voltaRapida` da pista (aviso no chat ao bater), em destaque no placar gigante e no cartão Corridas do site. Zerar recordes, mudar o traçado ou as voltas apaga a volta mais rápida.

## 1.4.1 (22/11) — Corridas com largada, fogos e placar gigante

- `aventura/Corridas.java`: na largada, do jeito certo, aparece no chat o botão [Iniciar corrida] (`/corrida iniciar <id>`); contagem de 5 s com a montaria travada (lentidão e volta à posição) e fogos no "Vai!" e na chegada; uma corrida por vez por pista (aviso de pista ocupada); limite por pista (`/frx corrida limite <id> <min>`, padrão 15); placar gigante em texto flutuante (`/frx corrida placar <id> [tamanho]`) com os 10 melhores tempos e quem está correndo, refeito a cada largada, chegada e cancelamento. Pista de voltas fecha na largada: depois do último ponto, o alvo é a linha (a menos que o último ponto já esteja sobre ela).

## 1.4.0 (22/11) — Torneio de pesca, corridas, cidades mais seguras e livro vazio no sábio

- **Torneio de pesca** (`eventos/Pesca.java`, novo): peso e estrelas em cada peixe, placar semanal pela porcentagem da faixa da espécie, prêmios 30/15/8 ouro no domingo à meia-noite, recordes por espécie, Peixe-Rei Dourado (0,4% à noite/chuva). `/pesca`, `/frx pesca encerrar`. `<mundo>/frx_pesca.json`.
- **Corridas** (`aventura/Corridas.java`, novo): pistas a pé, a cavalo, de barco ou de élitro, largada parada no anel de fogo, pontos com coluna de luz, 10 melhores tempos, prêmio diário e de recorde. `/corridas`, `/frx corrida criar|ponto|desfazer|raio|zerar|remover`. `<mundo>/frx_corridas.json`.
- Conquistas novas: Pescador, Mestre Pescador, Rei da Pesca, Na Pista, Piloto, Recordista. `AjustesAdmin.pendente` (entrega a offline usada pelo torneio) e ação `contador`.
- `protecao/AreasProtegidas`: refúgio também impede monstros de nascer (exceto comando e ovo); o anúncio de primeira chegada só vale para áreas `labirinto*`. Linhas terminadas em `;livre` liberam construir (só explosões e monstros barrados). Área nova `hipodromo` (livre) em `frx_protegidas.txt`.
- Site: cartões "Torneio de pesca" e "Corridas" na seção Rankings (`lib/publico.ts` lê os dois arquivos do mundo).

- `reinos/Populacao.limparCidade`: a cada 10 s, fora de invasão (`Invasoes.emAndamento`), monstros comuns dentro da capital (perto de jogadores) são removidos; ficam chefes, nomeados, persistentes e os com tag `frx_`.
- `reinos/Invasoes.java`: padrão `intervaloMinutos` 60 e `chance` 25 (antes 30 e 35); a mesma capital só depois de 3 h (antes 1 h); migração `20261122090000_menos_invasoes` grava na configuração salva.

- `reinos/MenuDesencanto.livroBranco`: o espaço do livro da bancada aceita livro em branco ou livro encantado sem nenhum encantamento guardado (colocar, shift-clique, checagem do servidor e botões da tela).

## 1.3.9 (22/11) — Ferramentas, escudos e élitros com classe

- `progressao/ClassesEquip.java`: ferramentas (picareta, pá, enxada) ganham classe pelo nível do material (≤1 F, ferro E, diamante D, netherite C, acima B) ou pelo dano, o que for maior; acima do rank `BreakSpeed` e `BreakEvent` são cancelados no servidor. Espadas e machados também consideram o dano do item (reforja). Escudo pela durabilidade; élitros = A; item com armadura por atributo (sem ser ArmorItem) pela armadura; qualquer item com 3+ de dano pelo dano.
- **Menos ouro fácil**: `portais.moedasPorRank` padrão 100/200/400/800/1500/2500/4000 cobre (antes 500 … 15000); `masmorras.moedasPorNivel` 40 (antes 150); migração `20261122010000_menos_ouro` grava os dois na configuração salva. `Externos`: prêmio inteiro (moedas, XP, loot) só fora da recarga; moedas por `Recompensa.chefaoExterno(nivel)` (< 40: 20×n; 40–54: 50×n; ≥ 55: 3×n²), sem somar o nível do jogador.
- `habilidades/Sombras.java`: marcar como alvo um jogador do mesmo clã avisa que as invocações não atacam companheiros de clã (antes caía no "mandar para o ponto olhado").

- `progressao/Elitros.java` (novo): quem planar com élitros abaixo do Rank A da Guilda tem o voo cortado (`stopFallFlying`) com aviso na barra; criativo e espectador passam.

## 1.3.8 (21/11) — Correção na Torre Infinita

- `aventura/Torre.java`: ao vencer um andar de chefe, a sala do andar seguro (tema novo, raio pode ser menor) é montada com o grupo já levado para perto do centro (3 blocos ao sul da obsidiana, para não disparar a subida); em `tickCorrida`, quem cair por baixo da sala (até 60 blocos, dentro da área da vaga) volta para dentro em vez de sair da corrida e ser posto na porta.

## 1.3.7 (21/11) — Chefes de outros mods pagam melhor

- `dungeon/Externos.java` + `Recompensa.chefaoExterno`: moedas em toda vitória = `masmorras.moedasPorNivel` × (nível do chefe + nível do jogador); XP = XP do painel × (1 + nível do jogador / 50); XP e loot continuam com a recarga por jogador.
- `progressao/AjustesAdmin.java`: `/frx ajustar <nick>` ganhou `moedas <cobre>` (soma com o que já estava pendente), `item <id> <qtd>`, `chefe <nome>` (coleção) e `aviso <texto>`; offline, entram no próximo login.

## 1.3.6 (21/11) — Papai Noel, Nether e End mais difíceis, chefões de outros mods na coleção

- **Nether e End viram as fases depois da superfície** (`progressao/Zonas.java`): Nether 55–80 (antes 22–40) e Rank C (antes D); End 75–100 (antes 30–50), Rank A (antes C) e dureza nova +250% de vida e +150% de dano. Painel `lib/dimensoes.ts` com os novos padrões e migração `20261121200000_nether_end_dificil` gravando as faixas na configuração salva.
- **Dragão do Fim de Rank A** (`aventura/DragaoFim.java`, novo): nível fixo 80 (`Zonas.marcarNivel`, sem os bônus da zona), 2500 de vida, +12 de armadura, dano ×2 contra jogadores; jogador abaixo do nível mínimo do Rank A causa 20% do dano. A cada 25 s, com o dragão vivo e jogadores a até 180 blocos do centro, 2–3 lacaios por jogador (Códex local `fim`, ou enderman/fantasma/vex/endermite), teto 4 por jogador e 16 no total, e 20% de chance de um chefão de Rank A nível 85. Quem causar dano fica anotado no próprio dragão (`frx_dragao_ajudantes`, sobrevive a reinícios); na morte, cada ajudante online ganha 5 000 000 cobre (50 mil ouro) no banco e a conquista `dragao_end` (descrição agora "Ajude a derrotar o Dragão do Fim"), aviso no chat e os lacaios somem.

- **Papai Noel** (`eventos/Noel.java`, novo): evento raro igual ao Ronaldinho (4 em 1000 por minuto por jogador, `frx_noel.txt`). 70% **trenó**: Noel (guarda com papel de skin `noel`, tag `frx_noel`) num carrinho sem gravidade puxado por 4 renas (`twilightforest:deer`, cabra se faltar) passa voando, pousa, confere a "lista" (`Reputacao.piorHostilidade >= 2` → carvão, senão Caixa de Presente) e solta presentes na partida. 30% **perdido**: 3 renas brilhando a 15–35 blocos; tocar nas 3 (2,5 blocos) em 5 min dá 3 presentes + 2000 cobre; acaba se o jogador se afastar 90 blocos. `/frx noel [treno|perdido|<jogador>]` força; `/frx noel chance <0-1000>` ajusta.
- `eventos/ItensNatal.java` (novo): `frxworld:presente` (abre com sorteio: 40% 5–30 ouro, 25% comida, 15% fogos, 10% frascos de XP, 10% raro: runa nível ≤ 2, Tomo Arcano, tesouro ou gorro) e `frxworld:gorro_natal` (capacete sem defesa, material `frxworld:natal`). Texturas e modelos próprios.
- `npc/SkinsNpc.java`: tag `frx_noel` usa o papel `noel`; painel `lib/npcs.ts` ganhou o card "Papai Noel (evento raro)".

- `progressao/Colecao.java`: conta como chefão também quem está na tag `forge:bosses` ou tem 200+ de vida máxima (antes só os chefões do servidor, `Chefes.ehChefao`). Comando de admin `/frx colecao chefe <jogador> <nome>` para registrar um chefão derrotado antes da correção.

## 1.3.5 (21/11) — Correção na dungeon dos portais

- `aventura/Fenda.java`: antes de montar cada câmara (o tema muda e a sala pode encolher), todos vão ao centro (`aoCentro`); quem estiver sobre a área da sala abaixo do piso volta ao centro em vez de sair da lista de membros (antes caía da altura 200, a dungeon acabava e a proteção da zona mandava o jogador ao spawn do mundo).

## 1.3.4 (21/11) — Mais portais, chefões que pagam e runas que saem

- `reinos/Portais.java`: tentativa a cada `portais.intervaloMinutos` (padrão 15, antes 40 fixo) com `portais.chance` % (padrão 80, antes 50); primeira tentativa 5 min depois de ligar.
- `dungeon/Recompensa.java` (novo): moedas dos chefões de masmorra = `masmorras.moedasPorNivel` (padrão 150 cobre) × nível do chefão; guardião de andar = 20% disso por andar. Usado em `Dungeons` (chefão e guardiões) e `Externos`.
- `progressao/TetoAtributos.java` (novo): o máximo do atributo armadura sobe de 30 para 100 (servidor e cliente), no setup comum. Com a fórmula do Apothic Attributes (`a / (a + armadura)`, a = 10 até 20 de dano), os pontos acima de 30 ainda contam, com retorno decrescente.
- Sábio: aba Runas na bancada (`Desencanto.TIRAR_RUNA`, `Runas.doItem`/`tirar`/`nomeRuna`/`corRuna`); preços `desencanto.runa1..3` (10, 25 e 50 ouro).
- Painel: card "Portais e masmorras" em Economia (intervalo, chance, moedas por rank do portal e moedas por nível de chefão).

## 1.3.3 (21/11) — Mesa de costura e portais que pagam, no seu nível

- `reinos/Costureira.java` + `reinos/MenuCostura.java` (menu `frxworld:costura`) + `cliente/TelaCostura.java` (novos): mesa de costura com abas Bolsos, Passar bolsos, Remendos, Bordados (acabamento de armadura e nome colorido, `AcaoHabilidade.BORDAR_NOME`) e Disfarce (`frx_disfarce_ate`, conferido em `Hostilidade`). `cliente/TelaCostureira.java` saiu (guardada em `logs/removidos/codigo`). `Hostilidade.guarda` ficou visível no pacote.
- `reinos/Portais.java`: moedas para cada jogador que derrota o chefão (`moedasDoRank`, seção `portais.moedasPorRank` da configuração; padrão 5, 10, 20, 35, 60, 100 e 150 ouro de F a S). Painel: `admin/economia/portais.tsx`.
- `reinos/Portais.java`: rank do portal pelo rank de um jogador sorteado (25% um abaixo, 45% o mesmo, 20% um acima, 10% dois acima), na capital mais próxima dele.

## 1.3.2 (21/11) — Diário do Enigma em livro, /enigma e dano das invocações

- `habilidades/Sombras.java`: escolha do dono `frx_invoc_pvp` (NBT persistente, desligada por padrão), ação `AcaoSombra.ALTERNAR_PVP` e campo `pvp` no `SyncSombras`. `cliente/TelaSombras.java`: botão "Dano em jogadores".
- `aventura/Enigma.java`: o Diário abre a tela `cliente/TelaDiarioEnigma.java` (AbrirMenu "enigma"; só as pistas já descobertas vão ao cliente) em vez do texto no chat; comando `/enigma` (abre e entrega um Diário novo a quem não tem).
- `reinos/NpcsReino.java`: papéis que uma capital não tem (`posicoes.json` → `"<reino>": { "sem": [...] }`): não nascem ali e somem ao carregar. Lubelius: `sem: ["cambista"]`, e a costureira foi para o antigo lugar dele (1802, 71, 1610).
- `habilidades/MarcaInvocacao.java`: a proteção fixa virou a regra do dono, nos dois sentidos (invocação → jogador e jogador → invocação); o dono nunca fere as próprias invocações nem é ferido por elas; dono offline conta como desligado.

## 1.3.1 (21/11) — Invocações com cara de sombra, sábio que extrai encantamentos e recuperação pelo nível

- `aventura/Conjuntos.java`: a Regeneração II fixa virou cura por segundo proporcional ao nível do personagem (% da vida máxima = 0,5 + 9,5 × (nível/100)², até 10%/s no nível 100), pela metade nos 2 s depois de levar dano.
- `habilidades/MarcaInvocacao.java` (novo): invocações no time `frx_invocacoes` (roxo), aura de partículas roxas e proteção contra dano de jogador. `cliente/SombraInvocacao.java` (novo): redesenha as invocações com as cores escurecidas e arroxeadas (menos o texto do nome).
- `reinos/Desencanto.java`, `reinos/MenuDesencanto.java` (menu `frxworld:desencanto`, espaços do item e do livro) e `cliente/TelaDesencanto.java` + `cliente/RegistroTelas.java` (novos): bancada do sábio no jeito da bigorna; extrai um encantamento para livro (moedas da bolsa/banco, níveis, livro; chance no IV e V+; Códex e maldições bloqueados). Opção nova na conversa do sábio (`Dialogos`). Painel: seção `desencanto` e `admin/economia/desencanto.tsx`.

## 1.3.0 (21/11) — Armadura de Cristal e nível de uso

- `armas/NivelUso.java` (novo): nível de uso dos itens do Códex (experiência por dano em monstros ou dano recebido, golpe final, chefões ×5, spawner não conta, teto diário de 25.000, 10 níveis até 1,5 milhão; +2% de dano ou −1% de dano recebido por nível; brilho no 5 e faíscas no 10). Descrição do item explica o nível e como ele sobe.
- `armas/Codex.java`: `Def.nivelUso`; descrição separa "Evolui com o dono" do nível do item; troca de modo no painel vale para itens já entregues; estoque leva o maior `nivelUso` para o painel.
- Painel: "Como o item evolui" no Códex (não evolui / com o nível do jogador / com o uso), migração `20261121090000_arma_nivel_uso` (`nivelUso`, `nivelUsoMax`), nível em estrelas em Armas Únicas no site.
- `armas/Reliquias.java` (novo): material `frxworld:alvorecer` (defesa 3/8/6/3, resistência 2,5, som de ametista) e quatro peças (`frxworld:alvorecer_elmo`, `_peitoral`, `_perneiras`, `_botas`), sem receita e fora das abas do criativo, para servir de item base de relíquias do Códex.
- Texturas originais em cristal facetado: `textures/models/armor/alvorecer_layer_1.png`/`_layer_2.png` (vestida) e `textures/item/alvorecer_*.png` (ícones), com modelos e nomes em pt_br/en_us.

## 1.2.9 (21/11) — Cofre que rende, poções traduzidas e entrada protegida

- `assets/frxworld/traducoes_fixas.json`: +76 frases (nomes e descrições escritos direto nas tabelas de baú do Dungeons Arise, Incendium e Structory Towers).
- `assets/minecraft/lang/pt_br.json` (novo): `potion.potency.6` a `.25` (VII a XXVI) e `enchantment.level.11` a `.20`, que o jogo não traduz.
- `moedas/Banco.java`: rendimento diário do cofre (taxa inicial, aumento por período sem sacar, máxima, teto e dias offline vindos da seção `banco` da configuração). Estado da conta em `<mundo>/frx_banco_rendimento.json`. Sacar volta à taxa inicial. `MenusNpc.abrirBanco` manda `taxa` e `rende` para a `TelaBanco`; `DetalheJogador` manda `bancoRende` para a ficha.
- Painel: `BANCO_PADRAO` e seção `banco` em `lib/config-jogo.ts`; `admin/economia/rendimento.tsx` (formulário com simulação) e `salvarBanco` em `actions.ts`; ficha do jogador mostra o rendimento.
- `acesso/Personagens.java`: proteção na escolha da entrada (`ESCOLHENDO`). Da entrada até fechar a tela (`FECHAR`, enviado por `TelaPersonagens.removed()`), o jogador não toma dano (menos o do vazio) e os monstros não o escolhem como alvo. Acaba também se andar mais de 1,5 bloco, atacar algo, sair ou passar 5 minutos.

## 1.2.8 (21/11) — Vários enigmas, evento com data e guardião

- `aventura/Enigma.java` reescrito para vários enigmas ao mesmo tempo: o antigo `frx_enigma.dat` continua e os novos ficam em `<mundo>/frx_enigmas/<id>.dat`, cada um com o seu estado.
- Campos novos: `inicio` (evento com data: primeira pista visível antes, ninguém avança antes da hora), `grupo` (uma vitória por pessoa no grupo), `conjunto`/`conjuntoNome`, e `chefe`/`chefeNivel` na etapa final (guardião que precisa cair para o baú surgir).
- Avisos do evento no chat (de hora em hora, a cada 10 minutos na última hora, a 5 e a 1 minuto) e ao entrar.
- Diário único para todos os enigmas (`frx_enigmas/diarios.json`); só some quando não sobra enigma anunciado nem em andamento.
- `aventura/Conjuntos.java` (novo): conjunto completo vestido dá Regeneração II.
- Painel `lib/feitos.ts`: marcos `chegada:enigma_elmo`, `_peitoral`, `_perneiras`, `_botas`.
- Correção: `Armas.forjavel` usava `isDamageableItem()`, que é falso para itens inquebráveis; agora usa `getMaxDamage() > 0`, e o ferreiro volta a aprimorar e reforjar armas do Códex inquebráveis.

## 1.2.7 (20/11) — Habilidades até o nível 30

- `Habilidades.NIVEL_MAX = 30` (era 10). Nível n continua pedindo 5 × (n − 1)² usos; usos já feitos contam no próximo uso.
- `Habilidades.ganho(nivel, ate10, depois)`: do 2 ao 10 os ganhos são os de antes (dano +8%, recarga −3%, invocação força +10% e duração +5% por nível); do 11 ao 30, dano +3%, recarga −1%, invocação força +4% e duração +2% por nível. Nível 30: dano ×2,32 e recarga −47%.
- Tradução pt-BR de 324 textos de armas, armaduras e ferramentas (nomes e descrições) de 17 mods: Born in Chaos, Aether, Undergarden, Unusual End, Dungeon Now Loading, Mowzie's Mobs, Blue Skies, Alex's Caves, Deeper and Darker e outros. Arquivos em `core-mod/src/main/resources/assets/<mod>/lang/pt_br.json`.
- Códex: opção **Inquebrável (nunca desgasta)** por arma (`ArmaCodex.inquebravel`, migração `20261120233000_arma_inquebravel`, que já marca a `enigma_premio`). O item recebe `Unbreakable`; as unidades já entregues são atualizadas e consertadas sozinhas.
- Códex: mudar o dano extra ou o dano por nível de uma arma no painel passa a valer também para as unidades já entregues (o mod confere o inventário de quem está online a cada 2 s e avisa "foi reforjada").
- Site: seção **Armas Únicas** (`#armas`): cada arma do Códex com dono mostra aparência, raridade, quantas existem e o primeiro dono com a data. `Codex.emitir` grava `primeiro` {nome do personagem, quando} em `frx_codex.json`; armas antigas usam o primeiro da lista de donos, sem data. Painel: colunas `ArmaCodex.primeiroNome` e `primeiroEm` (migração `20261120223000_arma_primeiro`). Crônicas ganham "conquistou a primeira <arma>".
- Waystones dos reinos (centro e 4 portões de cada capital) protegidas contra quebra, explosão e pistão; só o admin no criativo quebra.
- Enigma: depois que alguém vence, o Diário do Enigma some da mochila e do baú de Ender dos jogadores, com aviso de quem venceu.
- NPCs sem casinha e sem posição fixa (clãs, leiloeiro, discos, costureira, escravos, pedreiro...) passam para um anel de fora (raio 21, depois 25 e 29), longe das ruas, das casinhas e uns dos outros: antes alguns caíam dentro da casinha de outro ofício (ex.: costureira na do sábio). Comando de console `/frx npc recriar <reino>`. Lordes Demônios recriados.
- O Criador de Dragões deixou de ser criado nas capitais pelo `povoar`/`recriar` (só existe solto, no Labirinto). O que tinha aparecido nos Lordes Demônios foi removido.
- Tela de habilidades mostra "/30"; ficha do jogador no painel e `/frx admin ... habilidade nivel` aceitam até 30.

## 1.2.6 (20/11) — Teste de conexão no painel

- Painel, Servidor → aba **Teste de conexão** (`admin/servidor/conexao.tsx`, rota `/api/painel/conexao`): ping de cada jogador (agora, média, melhor, pior e gráfico), saúde do servidor (TPS, tempo por tick, processador, memória) e um parecer: servidor pesado, rede ruim para todos (túnel ou internet do servidor) ou só para alguns. O botão mede por 1 minuto.
- **Enigma** (`aventura/Enigma.java`, novo): corrida de pistas; só o primeiro personagem a chegar ao fim leva uma arma do Códex. Conteúdo em `<mundo>/frx_enigma.dat` (Base64, fora do git, para não estragar a surpresa), andamento em `<mundo>/frx_enigma_estado.json`. Começa sozinho quando a arma do prêmio existe no Códex. Diário do Enigma (livro) mostra as pistas descobertas. Etapas: `lugar` (com horário opcional), `npc` (com itens opcionais, gancho em `NpcsReino.aoInteragir`) e `final` (baú com a arma). Mural dos Primeiros: marco `chegada:enigma`; `AreasProtegidas.registrar` passou a ser público e reaproveitado.
- `status-servidor.ts` guarda o ping de cada jogador a cada retrato do mod (10 s), por 30 minutos.

## 1.2.5 (20/11) — Correção no envio de skin dos aprendizes

- Painel: `CHAVE_VALIDA` (`src/lib/npcs.ts`) passou a aceitar sublinhado no papel; sem isso o envio de skin para `aprendiz_*` era recusado com "Tipo de NPC inválido".

## 1.2.4 (20/11) — Skin própria para os aprendizes

- `SkinsNpc.papelEReino`: o lojista em turno de aprendiz é marcado como `aprendiz_ferreiro`, `aprendiz_armeiro` ou `aprendiz_mercador`; o mestre de folga (`folga_*`) usa a chave do mestre. `VidaNpc` reenvia a marca a quem está vendo o NPC quando o turno muda.
- Tradução pt-BR de 221 nomes e descrições de encantamentos de 14 mods (Dungeon Now Loading, Alex's Caves, Domestication Innovation, Unusual End, FallingTree, Better Archeology e outros), em `core-mod/src/main/resources/assets/<mod>/lang/pt_br.json`.
- The Rings of Power: `pt_br.json` com as 74 chaves do mod. As descrições dos anéis e os avisos do chat estão escritos em inglês dentro do código do mod; `cliente/TraducaoFixa.java` troca essas frases na dica do item e no chat, a partir de `assets/frxworld/traducoes_fixas.json` (frase idêntica em inglês → português). Serve para outros mods com o mesmo problema.
- Clãs: nome personalizado ao fundar (campo de texto na tela "Meus clãs"; `AcaoHabilidade.FUNDAR_CLA` → `Clas.fundar`). Em branco continua "Clã de Fulano".
- Painel (NPCs): quatro tipos novos para skin: os três aprendizes e o Contrabandista.

## 1.2.3 (20/11) — Seis mods novos

- Adicionados pelo pack: Farmer's Delight 1.3.4, Aquaculture 2 2.5.7, Serene Seasons 9.1.0.3 (com GlitchCore), Better Archeology 1.2.1 (com SuperMartijn642's Config Lib), Sound Physics Remastered 1.5.1 e AmbientSounds 6.3.11 (só cliente, com CreativeCore).
- Não entraram: MineColonies e dependências (sem versão 1.20.1 no Modrinth); Storage Finder e SmartChest (o CurseForge bloqueia o download automático; precisam do arquivo baixado à mão em `pack/mods`).
- Um item do CurseForge com download bloqueado na fila faz o instalador do servidor cancelar a atualização inteira dos mods (`logs/mods-servidor.log`).

## 1.2.2 (20/11) — Política dos reinos: rivais, má fama, procurados e Contrabandista

- **Reputação com lado negativo** (`Reputacao.java`): Malvisto (−100), Hostil (−500), Inimigo (−1500), piso em −3000. Preços +15% (Malvisto) e +30% (Hostil e Inimigo).
- **Rivais:** Lubelius × Lordes Demônios, Oeste × Tempest, Leste × Sarion. Ganho de 5 pontos ou mais tira um quarto no rival. Dwargon e Sakura são neutros.
- **`Hostilidade.java` (novo):** lojistas recusam quem é Hostil; guardas atacam dentro da capital; aviso e depois perda de reputação por bater em guarda; recompensa pela cabeça de quem é Inimigo (PvP, fora do mesmo clã), listada em `/procurados`; multa paga ao rei zera a má fama; +2 pontos a cada 5 minutos de jogo enquanto negativa.
- **`Contrabando.java` e `TelaContrabando` (novos):** NPC de papel `contrabandista`, só fora das capitais (`/frx npc aqui contrabandista`). Três serviços por dia e mercadoria por grau de má fama.
- **`FavorReal.java` (novo):** serviço diário do rei para quem é Honrado ou mais.
- **Corcel do reino:** montaria vendida pelo mercador a quem é Reverenciado.
- Títulos "Fora da Lei" e "Inimigo de <reino>". Aba Reinos mostra o rival e a barra negativa. Painel (Reinos) mostra os níveis negativos.
- O ajuste de reputação pelo painel e por `/frx reputacao` não mexe no rival.
- **`eventos/Encontros.java` (novo):** cinco encontros raros na superfície (viajante ferido, mercador perdido, estrela caída, baú fujão, mensageiro com carta). Admin: `/frx encontro <tipo>`.
- **`VidaNpc.java` (novo):** memória (última compra, número de compras, última missão), freguês (3% com 10 compras, 5% com 30), rotina de dia e noite (aprendiz na loja com +10% e mestres de folga na taverna) e a rixa ferreiro × armeiro (favor por noite, estima de −9 a 9).

## 1.2.1 (20/11) — Classe Cartomante e efeitos visuais das habilidades

- **Cartomante** (13ª classe, mana; original): `habilidades/Cartas` guarda a mão de 3 cartas por jogador (em memória; some ao sair) e a carta da vez. `Habilidades.usar` chama `Cartas.antes/depois/aposCusto` e `ferir` aplica `fatorDano` (Espadas/Coringa ×1,4) e `aoFerir` (Copas cura 20% do dano, Paus dá Lentidão VII e Fraqueza II por 2 s); Ouros devolve 60% do custo. Coringa: 8% por carta (35% com Maré de Sorte, 100% no Despertar). Gasta carta toda habilidade da classe com `dano != 0` que não seja BUFF. A mão aparece na barra de ação a cada 2 s.
- Efeitos próprios em `Especiais`: `frx:carta_embaralhar`, `frx:carta_sorte`, `frx:carta_moeda`, `frx:carta_mao`; `frx:carta_final` (Casa Cheia) é uma AREA comum que vale como Coringa. As outras reaproveitam `frx:leque`, `frx:sangria`, `frx:refletir`, `frx:executar`.
- Despertar **Mão Perfeita** (`Despertar`, `extra == 8`); talentos `naipes`, `baralho`, `sorte`; 12 habilidades em `painel/src/lib/habilidades.ts` e na migração `20261120180000_cartomante`; ícone e cor no site, no painel e nos livros.

- `habilidades/Efeitos`: biblioteca de animações no servidor (agenda por tick, com teto de 4000 tarefas) usando partículas `dust` coloridas por elemento mais uma partícula de destaque: `conjurar`, `projetil` (cabeça que corre a 4 blocos/tick com rastro em espiral e `estouro`), `golpe` (convergência + coluna), `area` (círculo rúnico, estrela, onda de choque, colunas), `rastro`, `aura`, `invocacao`, `somImpacto`.
- `Habilidades`: os seis tipos genéricos (SKILLSHOT, ALVO, AREA, MOBILIDADE, BUFF, INVOCAR) passam a usar a biblioteca; o dano continua instantâneo. Habilidades especiais (`Especiais`, `Marcial`, `Sagrado`, `Cancoes`, `Formas`, `Despertar`, `Suprema`) ainda usam os efeitos antigos.

## 1.2.0 (20/11) — Invocador: posto da tropa

- `Sombras.marcarAlvo`: sem criatura na mira, o bloco olhado (até 40 blocos) vira o **posto** (`POSTOS`, marca `frx_posto` em cada invocação): `mandarPara` leva a tropa até lá e `tickPostos` (1 s) a faz voltar ao ponto quando fica sem alvo; mirar no céu, marcar um alvo ou o dono passar de 48 blocos desfaz. `SeguirDono` não puxa quem tem posto.
- `Habilidades.invocar`: invocações que não são bichos domáveis (golem) ganham o objetivo `Sombras.SeguirDono`.
- `Limpeza`: só descarta `ItemEntity` com `getAge() >= 2400` (2 min no chão); saíram os avisos de 1 min e 10 s, fica só o total quando houve remoção.
- Bestiário, primeiro a derrotar: migração `20261120140000_primeiro_codex` (`CriaturaCodex.primeiroNome`, `primeiroEm`); `Criaturas` manda o nome do personagem em `PainelApi.enviarDerrotaCriatura(codigo, matador)`; a rota `api/servidor/criaturas` grava só quando `derrotas = 0`; `bestiarioPublico` devolve `primeiro`/`primeiroEm` e o cartão mostra.
- JourneyMap: `showInGameBeacons = false` em `server/journeymap/server/6.0/journeymap.server.global.config` (original em `logs/journeymap.server.global.antes.config`): os marcadores deixam de ser desenhados no mundo para todos; no mapa e no minimapa continuam.

## 1.1.9 (20/11) — Mural: primeiro no coração do labirinto

- `AreasProtegidas.chegou`: a cada segundo, jogador em sobrevivência (não operador) dentro do refúgio de uma área fica registrado em `<mundo>/frx_chegadas.json` (`{ área: { primeiro, todos } }`, por personagem). O primeiro de todos ganha anúncio no chat.
- Painel: marco `chegada:labirinto` em `lib/feitos.ts` (grupo "Labirinto"); `conferirMural` recebe as chegadas lidas do arquivo em `dadosPublicos`. A crônica do mural sai sozinha, como nos outros marcos.
- Túmulos em qualquer proteção: `AreasProtegidas.tumulo(BlockState)` (blocos `gravestone:*`) passa a ser exceção também em `Torre.aoQuebrar`, `Terrenos.aoQuebrar` e `Oficios.naoQuebrar`.
- Guilda, prova de promoção (`Guilda.iniciarProva`): da prova do Rank D em diante (`duro = alvo - 1`), vida base ×(1 + 0,5·duro), dano base +2·duro, velocidade +0,02, resistência a empurrão 0,6 e nível do examinador = mínimo do rank + 5·duro. Prova do Rank E inalterada.
- `protecao/Limpeza`: a cada 30 min descarta todos os `ItemEntity` de todas as dimensões carregadas (equivale a `/kill @e[type=item]`), com aviso no chat 1 min e 10 s antes e o total removido depois. A contagem recomeça a cada reinício.
- Tradução das poções do When Dungeons Arise: os nomes e descrições ficam fixos (em inglês) dentro das tabelas de saque do mod (`set_nbt` com `display.Name`/`Lore`), fora do alcance dos arquivos de idioma. As 10 tabelas afetadas foram copiadas com os 64 textos traduzidos para `server/kubejs/data/dungeons_arise/loot_tables/chests/...`, que tem prioridade sobre o jar. Itens já gerados não mudam.
- The Graveyard: `fogParticles.enabled = false` em `server/config/graveyard/graveyard.json5` (névoa que sobe do musgo; é configuração de cliente). O arquivo entrou no `from-server` do AutoModpack (`server/automodpack/server.conf`) para chegar a todos os jogadores.
- Invocador: `Habilidades.alvoDeInvocacao` (LivingChangeTargetEvent) impede qualquer entidade com `frx_invocado` de mirar jogadores, aldeões, NPCs, bichos domados e outras invocações. Corrige o golem de ferro matando as sombras do próprio dono.
- Invocador, alvo marcado: `Sombras.marcarAlvo` aceita outro jogador quando não há criatura na mira (PvP ligado, fora do criativo/espectador e fora do mesmo clã, `Clas.mesmoCla`); `Habilidades.focoEm` libera esse alvo nos dois filtros de alvo. O marcado recebe aviso.
- **Grupos desativados**: saiu a aba Grupo de `TelaStatus.ABAS` e `Grupos.comandos` não é mais registrado (`/grupo`, `/g`). A classe `Grupos` continua no código, sem como formar grupo: `Grupos.perto` passou a devolver os companheiros de clã próximos (`Clas.mesmoCla`, mesma dimensão, até `DISTANCIA`, no máximo 6 com o jogador), então `distribuirXp` e o progresso de campanha agora são divididos entre membros do mesmo clã.
- `protecao/Reequipar`: no `LivingDeathEvent` guarda em `frx_reequipar` (NBT persistente do personagem) a armadura, a mão secundária e os espaços do Curios (por reflexão, como em `AneisUnicos`). Ao quebrar um túmulo (`BreakEvent` não cancelado), tenta por 10 s mover cada peça da mochila para o lugar original, se estiver vazio. Retrato vale 2 h. Não cobre os bolsos da calça nem `/restore`.
- FallingTree: passam a valer `minimumLeavesAroundRequired = 3` e `includePersistentLeavesInRequiredCount = false`.

## 1.1.8 (19/11) — FallingTree

- Mod **FallingTree 1.20.1-4.3.x** (só servidor) via `pack/pendentes.txt`: árvore inteira cai ao cortar o tronco com machado. Config em `server/config/fallingtree.json`.

## 1.1.7 (19/11) — Túmulo em área protegida

- `AreasProtegidas.aoQuebrar` deixa quebrar blocos do mod Gravestone (`gravestone:*`) dentro de área protegida, para o jogador recuperar os itens de onde morreu.

## 1.1.6 (19/11) — Bolsos dentro do inventário

- `cliente/BolsosCliente`: painel de bolsos à esquerda da janela do inventário (sai o botão "Bolsos"); cliques vão ao servidor pela ação `bolso` e são resolvidos em `Costureira.clique` com o item carregado do `inventoryMenu`; o conteúdo volta em `bolsosdados`. Os slots do `InventoryMenu` não foram alterados.
- Removidos os mods de terror **The Man From The Fog** e **Tense Ambience** (pedido dos jogadores: não combinam com o propósito do servidor): os `.pw.toml` saíram do pack (guardado em `logs/removidos/`); o instalador tira o jar do servidor e dos clientes na próxima atualização.
- Painel/site: na ficha em modo leitura (`/conta`) o inventário fica em cima e as abas usam a largura toda; grade de atributos responsiva.

## 1.1.5 (18/11) — Labirinto do Dragão, áreas protegidas e NPC fora de capital

- **Áreas protegidas** (`protecao/AreasProtegidas`): registro em `<mundo>/frx_protegidas.txt` (`id;minX;minY;minZ;maxX;maxY;maxZ` + opcional caixa de refúgio com mais seis números). Dentro da área só admin no criativo quebra/coloca bloco, explosão não estraga nada; no refúgio os monstros são retirados a cada segundo.
- **Labirinto do Dragão**: construção de 141 × 141 colada pelo Forgematica em (1240,63,1711)–(1380,71,1851), paredes com miolo de rocha-mãe. Área protegida `labirinto`, refúgio no salão central (1303–1317, 1774–1788), nível fixo 20 em `frx_areas.txt`. 67 geradores no piso (becos e corredores) com monstros reforçados em três faixas conforme a distância ao salão, 16 baús Lootr nos becos (`frxworld:chests/masmorra` e `masmorra_chefe`) e mais 4 no salão. Gerador do arquivo e dos comandos: scripts guardados fora do repositório; a planta fica em `cliente/jogo/schematics/labirinto_grande_141.litematic`.
- **NPC fora de capital**: `/frx npc aqui <papel>` fora de qualquer capital cria um NPC solto (tag `frx_npc_solto`, sem reino); `/frx npc remover` tira o que estiver a até 4 blocos.
- Waystones: `restrictRenameToOwner = true`.
- Dragon Mounts: `update_habitats = false` (o ovo choca sempre do tipo comprado); `Dragoes.TIPOS` passou a descrever a característica de cada dragão; em `TelaDragoes` o botão Comprar só aparece com um ovo escolhido.
- Site, **Minha conta** (`app/conta/painel.tsx`): cabeçalho do personagem com skin e barra de XP, cartões de personagem, jornada (estatísticas, posição nos rankings, Torre, temporada, habilidade única), história (crônicas), bestiário pessoal, reputação, dinheiro e terrenos no mapa (`MapaPublico` ganhou `foco` e `marcas`). Só usa dados que o site já recebia (`perfilPublico`, `dadosPublicos`). A ficha completa do admin continua abaixo, em modo leitura.
- `cliente/Reconexao`: não abre mais a tela de anúncio do Enhanced Celestials 2.

- `cliente/Reconexao.aoAbrirTela` cancela a abertura da `EC2AnnouncementScreen` (propaganda do mod que abria a cada entrada no mundo). Vale só no cliente; chega aos jogadores pelo pack.

## 1.1.4 (18/11) — Tradução dos mods para português (primeiro lote)

- Levantamento em `logs/traducao-levantamento.json` (18/11): dos 108 mods com textos, 32 já vêm em português, 21 em parte e 54 sem nada; faltam cerca de 11.300 frases.
- Traduções ficam no nosso mod, em `core-mod/src/main/resources/assets/<mod>/lang/pt_br.json`: o jogo junta esse arquivo com o do mod original, então para mod traduzido em parte basta pôr as chaves que faltam.
- **Habilidades Únicas: de 10 para 20** (`habilidades/Unica` e `Suprema`): `titan` (vida máxima), `espinhos` (devolve dano de perto), `vingador` (golpe seguinte a um dano), `sorte` (atributo Sorte), `gelo` e `chama` (chance no golpe), `berserk` (efeitos no abate), `regen` (cura fora de combate, a cada 100 ticks), `eco` (chance de +60%) e `guardiao` (anula um golpe a cada 30 a 18 s). Cada uma ganhou a sua Suprema. O sorteio usa `menosUsada`, com o registro personagem → habilidade em `<mundo>/frx_unicas.json` (preenchido no login de quem já tem). Tabela completa em `docs/sistemas/imersao.md`.
- Mapa do site: as capitais dos reinos passam a aparecer por padrão, com coroa e nome (`mapaPublico`; antes só com `PUBLICO_MAPA_REINOS=1`). Para esconder de novo, `PUBLICO_MAPA_REINOS=0` no `.env` do painel. Muda a regra antiga de não marcar reinos no mapa público, a pedido do Flavio.
- `cliente/HudHabilidades`: os espaços extras de habilidade passam a ficar na mesma linha (4 comuns, extras, ultimate), e a barra de recurso e a do Despertar acompanham a largura. Só voltam para a linha de cima se a tela for estreita demais para caber tudo.
- Primeiro lote: Enhanced Celestials (51), The Man From The Fog (26), Dragon Mounts (41) e o que faltava do Samurai Dynasty (161).

- O aviso "Enhanced Celestials 2" aparece a cada entrada num mundo e o mod não tem opção para desligar.
- Se um mod for atualizado e ganhar chaves novas, elas aparecem em inglês até serem acrescentadas.

## 1.1.3 (18/11) — Kit inicial e ajustes do Samurai e da criatura da neblina

- **Kit inicial** (`Abertura.kitInicial`, chamado em `nascer`, uma vez por personagem pela marca `kit`): couro completo já vestido (vai para a mochila se o espaço estiver ocupado), espada, machado, pá e picareta de pedra e 32 pães. Todos de classe F pela regra de `ClassesEquip` (couro pontua menos de 4,5; pedra tem bônus de dano 1).
- **Katana de Aprendiz** (`Bushido.katanaDeAprendiz`, em `Habilidades.escolherClasse` quando a classe é `SAMURAI`, uma vez por personagem): espada de pedra com a marca `frx_katana`, que `Bushido.katana` aceita como katana. O "cabo de katana" (`katana_handle`) deixou de contar como katana.
- **Trava de rank nos itens do Samurai Dynasty:** conferida no código. As armas do mod estendem `SwordItem` com um `Tier`, então caem na regra por bônus de dano do material; as armaduras são `ArmorItem`, regra por defesa. Não precisou de exceção em `config/frx_classes.txt`. Kunai e shuriken são de arremesso e só entram na trava se tiverem dano de ataque 5 ou mais.
- **The Man From The Fog** (`server/config/man_config.toml`): `spawn_at_day = false`, `break_blocks = false`, `block_hardness = -1`, `block_hardness_search = -1`, intervalo de 12000 a 36000 ticks.

## 1.1.2 (18/11) — Classe Samurai e mods de terror

- **Classe `SAMURAI`** (recurso Energia). Estilo: duelista de katana com formas elementares, original do FRX-WORLD.
  - `habilidades/Bushido` (novo, registrado em `FrxWorld`): **Saque** (60 ticks sem golpear → próximo golpe corpo a corpo ×1,75) e +10% em todo golpe com katana. Katana = item cujo id contém `katana`, `odachi`, `nodachi`, `wakizashi`, `tachi` ou `uchigatana`, de qualquer mod. Sem katana não há Saque nem bônus.
  - Despertar **Lâmina das Três Formas** (`Despertar.iniciarFormas`, `extra == 7`): 8 a 12 s, todo golpe de katana é Saque (×1,5) e alterna Brasa (4 s de fogo), Maré (Lentidão II por 2,5 s) e Relâmpago (+30% de dano); Velocidade II e Pressa II. Enche 7 por golpe com katana, 2 sem.
  - 12 habilidades (migração `20261118160000_samurai` e `painel/src/lib/habilidades.ts`), todas com efeitos que já existiam: `leque`, `sangria`, `refletir`, `perfurar`, `atras`, `congelar`, `meditar`, `danca`, `executar`, `fenda` e `cem`. A Fenda do Trovão (nível 18) é aprendida por Tomo Arcano; a ultimate é Tempestade de Mil Cortes (nível 25).
  - Talentos: ramos Fio da Lâmina, Três Formas e Honra. Cliente: entrada na escolha de classe, descrição do Despertar e cor. Painel e site: ícone 🎌, livro da classe (sai do cadastro) e "12 classes".
- **Mods pedidos por `pack/pendentes.txt`:** `epic-samurais` (Samurai Dynasty: katanas e armaduras), `tense-ambience` (sons tensos à noite e em cavernas, só cliente), `enhanced-celestials` (lua de sangue) e `the-man-from-the-fog` (criatura que persegue). Conferir versões e configurações depois do primeiro início.

## 1.1.1 (18/11) — O céu do topo do site, por cena

- `components/publico/clima.tsx` (novo): canvas com gotas em três distâncias inclinadas pelo vento e, na tempestade, raios em ziguezague com galhos e clarão (um a cada 3,5 a 10 s). Substitui a camada `.frx-chuva` de riscos fixos e o piscar do cabeçalho inteiro.
- O mesmo canvas desenha as outras cenas (`Cena`): noite (estrelas que piscam, lua, vaga-lumes, estrela cadente), dia (sol com raios girando, poeira dourada, pássaros), chefe (brasas subindo) e desligado (poeira lenta). O site monta `<Clima key={cena} tipo={cena} />` sempre.
- `globals.css`: `.frx-nuvens` (nuvens borradas que deslizam, mais escuras com `.frx-nuvens-forte`) e `.frx-nevoa`; as brasas do topo somem na chuva. Com `prefers-reduced-motion`, a chuva vira um quadro parado e não há raios.

## 1.1.0 (18/11) — Crônicas do mundo (site, fase 2)

Só o painel; nenhuma mudança no mod. Tabelas novas `Cronica` e `FotoRanking` (migração `20261118150000_cronicas`); código em `painel/src/lib/cronicas.ts`.

- **Progresso:** `/api/servidor/progresso` lê o retrato anterior do mesmo personagem (`Personagem.base`) antes de gravar e registra subida de nível, de rank e conquistas novas. Comparar pelo personagem evita crônica falsa quando a conta troca de personagem.
- **Marcos com chave única** (`registrarMarcos`, junto com `dadosPublicos()`): andares da Torre de 5 em 5 (`torre:<nome>:<andar>`), criaturas descobertas (`codex:<codigo>`) e primeiros do Mural (`mural:<chave>`). Na primeira conferência, o que já era verdade entra como `semente` e não aparece.
- **Foto diária do ranking** (`evolucao`): uma linha por personagem por dia; dá os níveis ganhos em 7 dias e a troca de posição desde ontem em "Mais fortes".
- **Site:** quadro Acontecendo junta as crônicas com o feed ao vivo; seção "Crônicas do FRX" com as manchetes (`destaque`); bloco Histórico na ficha pública (`PerfilPublico.historico`).
- **Custo:** grava só quando algo muda; chaves e fotos ficam em memória; leituras com cache de 10 s. Limpeza diária apaga crônicas comuns com mais de 90 dias e fotos com mais de 30.

## 1.0.9 (18/11) — Site mais vivo (fase 1)

Só o site público (`painel/src/components/publico/` e `globals.css`); nenhuma mudança no mod nem no banco.

- **Topo conforme o mundo:** `site.tsx` calcula `cena` a partir do status do servidor (`desligado`, `chefe`, `tempestade`, `chuva`, `noite`, `dia`) e aplica `frx-cena-<cena>` no cabeçalho da página; chuva e tempestade ganham a camada `.frx-chuva`. A faixa `momento` diz o que está acontecendo (dia e hora do jogo, clima, chefe mundial avistado ou ativo) e quantos estão jogando. Botão "Entrar no mundo" leva a Como entrar.
- **Temporada:** `FimDaTemporada` conta o tempo até 00:00 do dia 1 do mês seguinte (horário de Brasília); medalhas nos três primeiros; lista "Como ganhar pontos" em `PONTOS_TEMPORADA`, que repete os pesos de `aventura/Temporadas.java` (se mudar lá, mudar aqui).
- **Bestiário:** barra de coleção com descobertos, total e porcentagem, por aba.
- **Rankings:** medalhas, destaque no primeiro e barra proporcional ao primeiro colocado.
- **Animações:** `Subindo` (número que sobe), `.frx-surge` (linhas que surgem em sequência) e `.frx-enche` (barras que enchem). Tudo desliga com `prefers-reduced-motion`.

## 1.0.8 (18/11) — Criador de Dragões e cabeçalho do site

- NPC de papel `dragoes` ("Criador de Dragões", aparência de clérigo; `/frx npc aqui dragoes`; na lista de papéis do painel). `reinos/Dragoes` + `cliente/TelaDragoes` (tipo de menu `dragoes`).
- Vende o item `dragonmounts:dragon_egg` com o tipo em `BlockEntityTag.Breed`. Preços em `Dragoes.TIPOS` (cobre): Floresta e Água 150.000, Gelo 200.000, Fogo 250.000, Éter 400.000, Nether 500.000, Fantasma 750.000, Fim 1.200.000. Sem exigência de rank: o preço é a barreira. Cada compra vai para o log do servidor. Sem o mod Dragon Mounts, o NPC abre mas não vende.
- O Dragon Mounts fica com `use_loot_tables = false` (padrão): os ovos não aparecem em baús. Com `update_habitats = true`, o ovo pode mudar de tipo conforme o lugar onde choca.
- Site: cabeçalho refeito em `components/publico/site.tsx` (`NAV_PRINCIPAL` e `NAV_MAIS`): seis atalhos à vista e a lista "Mais" nas telas largas; painel aberto por botão nas estreitas; contador de jogadores online; "Minha conta" em destaque. Acabou a barra de rolagem horizontal.
- **Biblioteca:** página "Criador de Dragões" no livro Terras, Clãs e Comércio.

## 1.0.7 (18/11) — Conta no site, Guia do Aventureiro, Mural dos Primeiros e Dragon Mounts

- **Conta do jogador no site** (`/conta`, botão "Minha conta"):
  - Primeiro acesso ou senha esquecida: nick + código de 6 dígitos + senha nova. O código vem do jogo: tecla `key.frxworld.site` (F9) → `AcaoMenu("codigosite")` → `acesso/CodigoSite` sorteia, manda ao painel por `/api/servidor/codigo-site` e abre `cliente/TelaCodigoSite`. Vale 10 minutos, uma vez; um código novo a cada 20 s no máximo.
  - Depois: nick + senha. `painel/src/lib/conta-site.ts` guarda a senha com bcrypt e o código só como sha256 (tabelas `ContaSite` e `SessaoSite`, migração `20261118140000_conta_site`). 5 erros seguidos travam a conta por 5 minutos. A sessão é um cookie `frx_conta` httpOnly de 30 dias; criar senha nova derruba as sessões antigas.
  - A página mostra banco, bolsa, terrenos (de `frx_terrenos.json`), os personagens e a ficha completa (`FichaJogador` com a propriedade nova `leitura`, que esconde todos os botões e a aba de admin). Só consulta.
  - `/api/painel/item-icone` e `/api/painel/itens` aceitam também o jogador logado; `/api/painel/skin` aceita o jogador logado só para a própria skin.

- **Guia do Aventureiro** (capítulo `guia` do FTB Quests, em `tools/gerar_ftbquests.py`): 6 missões de tutorial (Guilda, Torre andar 1 e 10, bolsos, terreno, clã), com XP de recompensa. Fecham pelos marcos novos `frxworld:frx/guia_guilda`, `guia_torre`, `guia_torre10`, `guia_bolsos`, `guia_terreno` e `guia_cla`, concedidos em `progressao/Marcos.tick` (a cada 5 s). Ajudantes novos: `Clas.temCla(p)` e `Terrenos.temTerreno(p)`.
- **Mural dos Primeiros** (site): tabela `Feito` (migração `20261118130000_feitos`) e `painel/src/lib/feitos.ts`. `conferirMural()` roda junto com `dadosPublicos()` e grava, uma vez só, o primeiro personagem a alcançar cada marco: Rank E a S, níveis 10, 25, 50, 75 e 100, andares 10, 25, 50 e 100 da Torre. Na primeira conferência, marco que só um personagem tem vai para ele sem data; marco que vários já tinham fica como "alcançado antes de o mural existir".
- **Dragon Mounts: Legacy** entra no pack por `pack/pendentes.txt` (`mr dragon-mounts-legacy`), aplicado no início seguinte.

## 1.0.6 (18/11) — Site e painel por personagem

- `painel/src/lib/publico.ts` → `dadosPublicos()`: a galeria de aventureiros, os cinco rankings, a contagem por rank da Guilda e por classe e os totais de mortes, conquistas e nível médio passam a ter uma linha por **personagem** (tabela `Personagem`), não por conta. O personagem em uso leva os números ao vivo do `Jogador`; os outros, o retrato `Personagem.base`. Conta sem personagens registrados continua aparecendo como uma linha só. `totais.jogadores` segue contando contas.
- `LinhaRank` e `aventureiros` ganharam `conta` e `vaga`. A skin é buscada pela conta; o clique abre a ficha com a referência `Conta#vaga`, que o componente `Perfil` separa e manda como `?nick=&vaga=`.
- Riqueza de um personagem = bolsa dele + banco da conta (o banco é compartilhado, então aparece em todos os personagens da conta).
- `painel/src/lib/personagens.ts` (novo): `personagensGuardados()` e `porPersonagem(contas, guardados)`, usados pelo site e pelo admin para transformar contas em linhas de personagem.
- **Admin → Jogadores:** uma linha por personagem, agrupadas por conta, com a marca "em uso" ou "fora de uso"; o nome leva à ficha daquele personagem (`?vaga=N` para os fora de uso). Acesso, último login e Revogar ficam uma vez por conta.
- **Admin → Dinheiro:** cada conta mostra o personagem em uso e, embaixo, a bolsa dos outros personagens, só para consulta. A edição da bolsa continua valendo para o personagem em uso.
- **Admin → Visão geral:** Mais fortes, Mais ricos, Mais azarados, a contagem por classe e os totais de bolsa, mortes e conquistas passam a ser por personagem.
- Nenhuma mudança no mod; o número sobe só para acompanhar as notas.

## 1.0.5 (18/11) — Costureira: bolsos na calça

- NPC de papel `costureira` ("Costureira", aparência de pastor; `/frx npc aqui costureira`; também na lista de papéis do painel). `reinos/Costureira` + `cliente/TelaCostureira` (tipo de menu `costureira`).
- Ela trabalha na calça que está na mão do jogador; se a mão não tem calça, na que está vestida. Vale qualquer item que veste nas pernas. Cada bolso custa `PRECO` (200 de cobre = 2 de ouro), até `MAXIMO` (12). A calça guarda só a quantidade, na marca `frx_bolsos`.
- O conteúdo dos bolsos fica no personagem (`frx_bolso_itens`, nos dados persistentes do jogador, então cada personagem da conta tem o seu). A capacidade é a da calça vestida. A cada segundo, o que está em bolso que o jogador não tem mais volta para a mochila; o que não cabe cai no chão.
- Janela dos bolsos: baú comum de 2 linhas (`MenuBolsos`), 6 bolsos por linha; os lugares sem bolso ficam tampados com placas de vidro que não saem. Abre pelo botão "Bolsos" no inventário (`cliente/BolsosCliente`, só aparece vestindo calça com bolsos) ou pela tecla `key.frxworld.bolsos` (padrão O). Menu do cliente → servidor: `AcaoMenu("bolsos")`.
- Itens que guardam itens (caixa de shulker e parecidos) não entram. Na morte, o conteúdo entra na lista de itens caídos (`LivingDropsEvent`), a não ser com `keepInventory`.
- A dica da calça mostra "Bolsos: n de 12".
- **Biblioteca:** página "Costureira" no livro Terras, Clãs e Comércio.

## 1.0.4 (18/11) — Anéis sem repetição

- `protecao/AneisUnicos`: escuta o `CurioEquipEvent` do Curios (por reflexão, registrado em `ligar()`) e nega o equipar quando o espaço é `ring` e outro espaço de anel já tem o mesmo item. Compara só o item, não encantamentos nem NBT.
- Ao entrar no jogo, anéis repetidos que já estavam postos voltam para a mochila (fica um de cada).
- Vale só para o espaço de anel; os outros espaços do Curios não mudam.

## 1.0.3 (18/11) — Espaços de habilidade por rank da Guilda

- A barra passou de 5 para 9 posições (`DadosJogador.barra`): 0 a 3 comuns, 4 ultimate, 5 a 8 extras. `Habilidades.espacosExtras(p)` = índice do rank da Guilda, até 4 (E 1, D 2, C 3, B em diante 4). `usar` e `definirEspaco` recusam espaço ainda trancado e dizem o rank que libera.
- `SyncHabilidades` leva `extras`; `Guilda.definirRank` e a vitória na prova de rank sincronizam a barra na hora.
- Cliente: `Teclas.BARRA` ganhou `hab5` a `hab8` (Z, H, N, Y); o HUD desenha os extras numa segunda linha, acima da barra de recurso; `TelaHabilidades` mostra todos os espaços liberados, com tecla configurável em cada um.
- As barras por forma do Druida guardam também os extras.
- **Ladino, Clérigo e Invocador com 12 habilidades** (migração `20261118090000_ladino_clerigo_invocador` e a lista de `painel/src/lib/habilidades.ts`): 6 novas por classe, todas com efeitos que já existiam no mod (`frx:gancho`, `fumaca`, `marca`, `ricochete`, `trocar`, `armadilha`, `zona`, `escudo_mana`, `perfurar`, `misseis`, `puxar`, `sifao`, regeneração, lentidão e invocação de lobos). Nenhum código Java novo. Uma por classe é aprendida por Tomo Arcano (níveis 16 e 17).
- **Biblioteca:** página "A barra de habilidades" no livro Talentos e Poderes e a linha dos espaços em "O que cada rank dá"; os livros de Ladino, Clérigo e Invocador mostram as 12 habilidades sozinhos (vêm do cadastro). A página da barra só aparece no site depois do reinício seguinte ao da 1.0.3.

## 1.0.2 (18/11) — Limite de escravos por rank

- `Escravos.LIMITE` (por rank F a S): 0, 0, 4, 8, 16, 34, 68. A conta é por conta (UUID), não por personagem; o rank é o do personagem em uso.
- `<mundo>/frx_escravos.json` guarda `comprados` e `perdidos` por conta; tem = comprados − perdidos (contrato não usado conta). O contrato leva o dono em `EntityTag.ForgeData.frx_escravo_dono`; `LivingDeathEvent` e `LivingConversionEvent.Post` (aldeão que vira zumbi) devolvem a vaga.
- Aldeões comprados antes desta versão não entram na conta.
- **Biblioteca** (`painel/src/lib/livros.ts`): livro novo "Terras, Clãs e Comércio" (terrenos, ampliar e permissões, clãs, Leiloeiro, Mercador de Discos, Mercador de Escravos); páginas novas "Seus personagens" (Guia), "Contratos da Guilda" e "Coleção de criaturas" (A Guilda e os Ranks); tabela de terrenos e aldeões por rank; banco da conta e temporada por personagem.

## 1.0.1 (18/11) — Personagens (etapas 2 e 3: painel, site, Torre e temporada)

- Painel: tabela `Personagem` (migração `20261118080000_personagens`: conta, vaga, `idJogo`, nome, classe, raça, nível, rank, em uso) e `POST /api/servidor/personagens`; o mod manda a cada gravação do índice (`Personagens.avisarPainel`). A ficha do admin ganhou o bloco "Personagens da conta".
- Site: `perfilPublico` devolve `personagens` e usa o `idJogo` do personagem em uso para placar da Torre, posição na temporada e clãs; a lista de clãs resolve os membros das vagas 2 e 3 pela conta dona.
- Mod: `Torre` (placar) e `Temporadas` (pontos e prêmios pendentes) passaram a usar `Personagens.id(p)` e `Personagens.nome(p)`. O que já estava gravado fica com o personagem da vaga 1.
- **Ficha completa de cada personagem:** `Personagem.base` (campos do Jogador) e `Personagem.detalhe` (ficha inteira) são gravados pelas rotas `progresso` e `jogador-detalhe`, na vaga que o mod informa (`vaga` no corpo; `Personagens.vagaDaConta`). Admin: `/admin/jogadores/<uuid>?vaga=N` abre o retrato do personagem fora de uso (`FichaJogador` com `congelado`: sem atualização automática e sem ações). Site: `/api/publico/jogador?nick=…&vaga=N`; o nick também pode ser o nome de um personagem.
- **Clãs no site:** cada membro aparece com o nome e o nível do personagem (os de fora de uso, pelo retrato).
- A linha `Jogador` do painel continua sendo a do personagem em uso; as ações de admin (dar item, mudar nível, bolsa) só valem para ele.

## 1.0.0 (18/11) — Personagens (etapa 1: mod)

> Publicada no servidor como 0.43.2 e renumerada para 1.0.0 por ser a maior mudança do projeto; a 0.43.3 virou 1.0.1. O arquivo do mod passa a se chamar `frxworld-1.0.1.jar` no próximo reinício.

- `acesso/Personagens`: até 3 personagens por conta. Cada um é o arquivo inteiro do jogador, guardado em `<mundo>/frx_personagens/<uuid>-<vaga>.dat` (o anterior fica em `.anterior`); `<uuid>.json` é o índice (vaga em uso, nomes e retrato de cada um).
- Troca com o jogador fora: `trocar` desconecta; no tick seguinte `executar` copia `playerdata/<uuid>.dat` para a vaga em uso e põe o arquivo da outra no lugar (vaga nova = apaga o arquivo: o jogo trata como jogador novo e a abertura roda). O selo `frx_slot` no NBT persistente diz de quem é o arquivo e vence o índice se houver divergência.
- Banco da conta: o saldo (`frx_banco`) é copiado para o arquivo do personagem que entra (ou aplicado no primeiro login do novo). Terrenos, mercado, progressos e FTB Quests seguem pelo UUID da conta.
- Clãs por personagem: `Clas` passou a usar `Personagens.id(p)` (vaga 1 = UUID da conta; demais = UUID derivado) e `Personagens.jogador(...)` para achar quem está online.
- Nome do personagem no chat, em cima da cabeça e no Tab (`NameFormat`/`TabListNameFormat`).
- Cliente: `TelaPersonagens` (tipo `personagens`; abre 3 s depois do login e pela tecla F8), `Reconexao` (troca a tela de desconectado por uma espera e conecta de novo em 2 s). `AcaoHabilidade.PERSONAGEM` leva o nome (criar/renomear).
- Painel e site ainda mostram só o personagem em uso de cada conta (etapas 2 e 3).

## 0.43.1 (18/11) — Mercador de Escravos

- NPC de papel `escravos` ("Mercador de Escravos"; `/frx npc aqui escravos`; também na lista de papéis do painel). `reinos/Escravos` + `cliente/TelaEscravos` (tipo `escravos`): sete cartões, um por tipo de aldeão, com o boneco desenhado.
- Exige Rank D na Guilda (`RANK_MIN = 2`) e custa 5 de ouro (`PRECO = 500` cobre), fixos no código.
- A compra entrega um ovo de aldeão do jogo marcado com `frx_aldeao` e `EntityTag.VillagerData` (tipo escolhido, profissão `none`): o jogador usa no chão onde quiser. O contrato não funciona em gerador de monstros (`RightClickBlock` cancelado).

## 0.43.0 (18/11) — Ampliar terreno e áreas pintadas pelo cliente

- **Sobrepor terreno próprio:** `recusa` só barra sobreposição com terreno de outro dono. `uniao()` soma retângulos contando uma vez o que se sobrepõe; `areaDe` passou a ser a união dos terrenos do jogador; `blocosNovos` (união depois − união antes) é o que se cobra e o que conta no limite de área. Área inteira já do jogador é recusada. A venda devolve `devolucao(l)`: metade do pago, limitada à metade do preço dos blocos que deixam de ser dele (`blocosSoDele`), para não dar para comprar por cima e vender o de baixo com lucro. A tela recebe `novos` na escolha e `volta` em cada terreno.
- **Mapa (terceira correção):** a API de servidor do JourneyMap 6.0.7 (`ServerOverlayAPI`) aceitava o pedido sem erro e não desenhava nada. `MapaJm` agora só manda um pacote `AbrirMenu` de tipo `area`; `cliente/AreasMapa` desenha com a API de cliente (`PolygonOverlay` + `IClientAPI.show`), a mesma dos pontos do mapa. Os desenhos são removidos ao sair do servidor.

## 0.42.9 (18/11) — Terrenos maiores

- **Mapa (segunda correção):** na 0.42.8 o `MapaJm` procurava o enum `Context` em `journeymap.api.v2.client.display`, que não existe no JourneyMap 6.0.7 do 1.20.1 (lá é `journeymap.api.v2.common.Context`); dava `ClassNotFoundException` e nada era desenhado. Agora tenta os dois caminhos. A pintura ao entrar passou a esperar 3 s (`PINTAR_EM`), para o mapa do jogador já ter se apresentado ao servidor.
- **Salvamento automático a cada 30 min** (`protecao/Salvamento`): o spark mostrou um tick de 160 a 190 ms exatamente a cada 6000 ticks, o autosave do jogo (`tickCount % 6000` em `MinecraftServer.tickServer`, sem configuração). No início do tick anterior a cada múltiplo de 6000 que não é múltiplo de 36000, o mod adianta o contador em 1 por reflexão (campo achado pelo valor) e chama só `PlayerList.saveAll()`. Os chunks seguem no salvamento incremental do jogo (20 por tick). Se a reflexão falhar, fica como antes e avisa no log.
- `Terrenos.AREA_MAX` dobrou em todos os ranks (F a S): 512, 1.200, 2.200, 3.600, 5.600, 9.000 e 14.000 blocos. `LADO_MAX` subiu na mesma proporção de área (24, 34, 46, 58, 68, 92, 114), para um terreno só conseguir usar o limite inteiro. Preço por bloco e quantidade de terrenos não mudaram.

## 0.42.8 (17/11) — Discos de edição limitada

- Painel: `Disco.limite` (0 = sem limite) e `Disco.emitidas` (migração `20261117190000_disco_limite`). Campo "Unidades no mundo" no cadastro; a lista mostra "N de M no mundo" ou "N vendidos".
- Mod: `Discos` conta as vendas em `<mundo>/frx_discos.json` e avisa o painel por `POST /api/servidor/discos` a cada venda. Com o limite atingido, a compra é recusada ("esgotado"). O disco limitado leva `frx_num`/`frx_total` no NBT e mostra "Edição limitada: nº N de M".
- **Terrenos, permissões por jogador:** `Dono.permissoes` guarda, para cada liberado, a soma de `COLOCAR` (1), `QUEBRAR` (2) e `USAR` (4: baús, portas, alavancas, bichos); gravado em `permissoes` no `frx_terrenos.json` (quem já estava liberado fica com tudo). `pode(...)` recebe o que está sendo feito. Quem só pode colocar: `RightClickBlock` nega o uso do bloco clicado mas deixa usar o item da mão. A aba "Quem pode mexer" tem três botões por jogador; `PESSOA` manda `posição × 8 + permissão`.
- **Correção do mapa:** `MapaJm` mandava os conjuntos `activeUIs` e `activeMapTypes` vazios, e o JourneyMap entende vazio como "não mostrar em lugar nenhum". Agora manda todos os valores dos dois enums; os terrenos e a escolha passam a aparecer no mapa.
- `TelaDiscos` mostra `restam/limite` no cartão e trava o botão Comprar quando esgota. Disco destruído não volta ao estoque.

## 0.42.7 (17/11) — Tela de terrenos e edição de dinheiro por moeda

- **Terrenos** (`cliente/TelaTerrenos`, tipo `terrenos`): as três janelas de baú (Comprar terreno, Meus terrenos, Quem pode mexer) viraram uma tela com três abas, no padrão do banco. `Terrenos.enviar` manda tudo por `AbrirMenu`; a tela responde com `AcaoMenu("terrenos", 0, ação, valor)` e `Terrenos.acaoTela` trata (`ABA`, `CANTO1`, `CANTO2`, `COMPRAR`, `CANCELAR`, `VENDER`, `DIVISAS`, `PUBLICO`, `PESSOA`). O tipo `terreno` (singular) continua sendo o do menu do mapa.
- Aba Comprar: desenho da área vista de cima (escolha em dourado, vizinhos em verde/vermelho), preço, bolsa, três barras de limite do rank (lado, área somada, quantidade) e o motivo da recusa. Botões para marcar os cantos na posição do jogador, limpar e comprar.
- Aba Meus terrenos: lista com tamanho, coordenadas e valor pago; vender pede um segundo clique. Aba Quem pode mexer: um botão por jogador.
- **Contratos da Guilda** (`cliente/TelaContratos`, tipo `contratos`): o quadro saiu da janela de baú. Três cartões do dia (ícone, texto, barra, moedas e XP), faixa do extra por fechar os três, cartão da semana, tempo até renovar (dia e semana) e a coleção com a dica ao passar o mouse. É só leitura: não manda ação ao servidor.
- **Painel, Dinheiro dos jogadores:** o botão Editar abre, por jogador, os campos de ouro, prata e cobre da bolsa e do banco. Novo comando `/frx admin <jogador> bolsa <cobre>` (define a bolsa exata) e ação `bolsaDefinir` na API. A bolsa só muda com o jogador no jogo; o banco muda também com ele fora.

## 0.42.6 (17/11) — Estilo de música nos discos

- Painel: `Disco.estilo` (migração `20261117180000_disco_estilo`). O cadastro ganhou o campo **Estilo de música**: texto livre de até 24 letras, com sugestões (os estilos já usados e a lista `ESTILOS_DISCO` de `src/lib/discos-arte.ts`). A lista de discos do painel ganhou filtro por estilo.
- `/api/servidor/discos` devolve `estilo`; `Discos.Def` guarda o campo e a loja manda para a tela.
- `cliente/TelaDiscos`: botão **Estilo: todos / …** (aparece quando há pelo menos um disco com estilo) percorre os estilos da loja em ordem alfabética; Shift + clique volta. A seleção passou a ser pelo código do disco, não pela posição, para não trocar de disco ao filtrar.
- O item mostra `artista · estilo` na descrição. Discos comprados antes continuam como estavam.

## 0.42.5 (17/11) — Telas próprias para clãs, leiloeiro e discos

As três lojas saíram das janelas de baú (`ChestMenu`) e ganharam telas de cliente no padrão do banco: o servidor manda tudo por `AbrirMenu(tipo, NBT)` e a tela responde com `AcaoMenu(tipo, npc, ação, valor)`. Toda ação devolve a tela inteira, com o recado do que aconteceu (`msg`/`ok`).

- **Clãs** (`cliente/TelaClas`, tipo `clas`): abas Meus clãs e Todos os clãs (ranking por poder, 7 por página); na página do clã, abas Cofre (depositar/sacar com os contadores do banco, saldos e últimos movimentos), Membros (tornar oficial, passar liderança, expulsar), Pedidos (aceitar/recusar) e Gerir (nome por caixa de texto, paleta de cores, regra de saque, sair). O servidor guarda uma `Sessao` por jogador e a tela manda posições das listas, não ids. O nome novo chega por `AcaoHabilidade.NOME_CLA`. Ações perigosas pedem um segundo clique.
- **Leiloeiro** (`cliente/TelaMercado`, tipo `mercado`): abas Comprar (cartões 4 × 2 com item, preço e vendedor; busca; ordenação; roda do mouse troca de página; dica do item ao passar o mouse), Vender (grade da bolsa do jogador; preço em ouro/prata/cobre; mostra o líquido), Meus anúncios e Receber. `ANUNCIAR` leva número do item (conferência), espaço da bolsa e preço num só valor.
- **Discos** (`cliente/TelaDiscos`, tipo `discos`): cartões 4 × 2, detalhes do disco escolhido, botão Ouvir (toca o som do disco só para o jogador; para ao fechar) e Comprar.
- `NpcsReino` passa a entidade do NPC para `Clas.abrir`, `Mercado.abrir` e `Discos.abrir`; cada `acao` confere papel e distância do NPC.

## 0.42.4 (17/11) — Desenho próprio dos discos e sentinela de quedas

- **Desenho do disco:** no cadastro dá para (1) escolher uma cor e o painel desenha o disco, (2) importar um PNG 16×16 ou 32×32, (3) desenhar na grade (o mesmo editor do Códex de Armas). Colunas `Disco.textura` e `Disco.modelo` (migração `20261117170000_disco_textura`). O pacote de recursos leva a textura, um modelo por disco e reescreve `models/item/disco.json` com os overrides (`CustomModelData` 1000 + modelo; 1 a 16 continuam sendo as aparências prontas).
- O pacote passou a incluir **todos** os discos, não só os que estão à venda.
- **Sentinela de quedas** (`controle/sentinela.ps1`): lançada pelo `iniciar-frx.bat`; se o painel ou o Minecraft morrerem sem o agente ter mandado, grava `logs/quedas/queda-*.txt` (quem morreu primeiro, processos que nasceram e morreram nos primeiros 15 min, eventos do Windows e do Defender) e pede `reiniciar` ao agente na hora (até 2 vezes em 30 min). O `desligar-frx.bat` escreve `parada` em `controle/sentinela.txt` para ela sair. O `agente-frx.ps1` não foi alterado.

## 0.42.3 (17/11) — Discos de música

- **Painel → Discos de música** (`/admin/discos`): cadastro com nome, artista, descrição, preço, rank mínimo, aparência (16 desenhos de disco do próprio jogo) e o arquivo `.ogg` (até 9 MB). Modelo `Disco`, migração `20261117160000_discos`. O áudio fica em `painel/dados/discos/<codigo>.ogg`, fora do banco e do git.
- **Pacote de recursos:** `pacoteRecursos()` passou a levar os discos (`assets/frxworld/sounds.json` + `sounds/discos/<codigo>.ogg`); o pacote é enviado quando há armas com textura **ou** discos.
- **Mod:** item `frxworld:disco` (um só; código, nome e arte no NBT), `musica/Discos.java` (catálogo de `/api/servidor/discos`, loja em janela, jukebox) e papel de NPC `discos` (Mercador de Discos; `/frx npc aqui discos`).
- **Jukebox:** o disco fica guardado nos dados da jukebox comum e o mod toca `frxworld:disco.<codigo>`, para e devolve. Detalhes em [sistemas/discos.md](sistemas/discos.md).

## 0.42.2 (17/11) — Invocador: alvo marcado

- Tecla nova `key.frxworld.alvo_sombras` (padrão: botão do meio do mouse; reconfigurável em Controles). Só age para o Invocador.
- `Sombras.marcarAlvo`: a criatura na mira (até 40 blocos) vira o foco de todas as sombras e invocações do jogador (`frx_foco` na entidade; `Sombras.FOCOS` por dono). Enquanto o foco vive, `LivingChangeTargetEvent` barra qualquer troca de alvo. Marcar o mesmo de novo, ou clicar sem nada na mira, solta. O foco também se solta quando o alvo morre ou fica a mais de 64 blocos do dono.
- Sem foco, vale o comportamento de antes (monstros por perto e quem o dono ataca).

## 0.42.1 (17/11) — Lote de missões da Guilda e quadro do dia

- **1.062 missões novas** (ids `g<rank>_c_...` caça e `g<rank>_e_...` entrega), 104 a 188 por rank, todas com alvo diferente dentro do rank. Migração `20261117150000_missoes_guilda_lote`, gerada por `tools/gerar-missoes.py` (só entra alvo que existe nos arquivos de idioma do servidor e dos mods; não mexe em missão já cadastrada).
- **Prêmios:** XP = 10% do que falta para subir no nível típico do rank × peso da missão; moedas = 15/30/50/80/120/170/230 cobre (F a S) × peso. Chefes têm peso de 2,5 a 9. Repetíveis a cada 20 h.
- **Quadro do dia** (`Missoes.noQuadro`): missões do lote aparecem por sorteio diário (mesmo para todos, vira à meia-noite de Brasília): 12 do rank do jogador, 4 do rank de baixo e 2 do de cima. As cadastradas à mão, as já aceitas e a urgente aparecem sempre. Não dá para aceitar missão do lote que não esteja no quadro do dia.
- Para desligar uma missão cujo alvo não aparece no mundo: painel → Missões → desmarcar "ativa".
- **Torre e Fenda com monstros dos mods:** `Torre.MONSTROS` passou de 3–4 para 11–15 tipos por tema (79 no total: Born in Chaos, Twilight Forest, Cataclysm, Ice and Fire, Deeper Darker, Undergarden, Alex's Mobs/Caves, Mowzie's, Blue Skies, Illager Invasion). `Torre.ELITE` soma reforços do andar 61 em diante e nas masmorras de portal de rank B ou mais. `Torre.monstros(tema, elite)` só devolve o que existe no servidor. Ficaram de fora, de propósito, os que somem da sala ou trocam de corpo (enderman, piglins, hoglin).

## 0.42.0 (17/11) — Classe Druida

- **Druida (metamorfo, mana):** 14 habilidades. Formas de lobo (+25% velocidade, garras 3 + 0,28 × nível, +10% de dano recebido), urso (+25% vida, −15% de dano recebido, −10% velocidade, garras 2,5 + 0,20 × nível) e ave (voo, garras 1, +25% de dano recebido). Na forma de animal o golpe corpo a corpo ignora a arma.
- **Tempo:** a forma dura a `duração` da habilidade (45 s lobo e urso, 15 s ave). Trocar de forma não renova o relógio; ao voltar a humano, 15 s sem poder transformar. Usar a habilidade da forma atual volta na hora, sem custo e mesmo em recarga.
- **Barras por forma:** guardadas no jogador (`frx_druida`); a barra troca sozinha. Habilidades com código `lobo_`, `urso_` ou `ave_` só valem naquela forma, as demais só na humana; as de `frx:forma` e a suprema valem em qualquer uma.
- **Visual:** pelo mod Woodwalkers, por reflexão (`habilidades/Formas.java`). Com ele no pack, o FRX o tranca em "só por código" ao ligar o servidor e desliga a cópia de vida/armadura e os monstros ignorando o jogador. Sem ele, as formas funcionam sem mudar o corpo. Para instalar: `pack\adicionar-woodwalkers.bat`.
- Especiais `frx:forma` e `frx:floresta`; Despertar Coração da Floresta; três ramos de talento. Migração `20261117140000_druida`.
- `mod_version` 0.42.0 (depois do .9 sobe o número do meio).

## 0.41.9 (17/11) — Classes Bardo e Monge

- **Bardo (suporte, mana):** 12 habilidades e a passiva Inspiração (jogadores a até 8 blocos causam 8% a mais de dano). Canções que ficam tocando em volta dele, uma por vez (`frx:cancao_marcha`, `frx:cancao_cura`, `frx:cancao_guerra`, `frx:sinfonia`), mais `frx:ninar`, `frx:zombaria`, `frx:eco` e `frx:heroi`. Código em `habilidades/Cancoes.java`. Despertar: Bis! (zera recargas e enche o recurso do grupo a 12 blocos, +20% de dano por 8 s).
- **Monge (mão vazia, chi):** só vale com a classe Monge e a mão principal vazia; fora disso o combate não muda. Soco soma 2,5 + 0,3 × nível, combo de 4 golpes (o 4º é o golpe final), esquiva e redução de dano por peça de armadura a menos. Recurso novo `CHI` (0 a 100, 10 por soco, 20 no golpe final, esfria 3/s fora de combate). Especiais `frx:palma`, `frx:rajada`, `frx:meditar`, `frx:pontos`, `frx:vazio` e `frx:cem` em `habilidades/Marcial.java`. Despertar: Portão Interior (socos em dobro com onda de choque, habilidades sem custo).
- **Apoio no mod:** `Habilidades.darRecurso`, `Habilidades.encurtarRecargas` e a marca `emHabilidade` (dano de habilidade não soma o bônus do soco). Seis ramos de talento novos.
- **Painel:** classes `BARDO` e `MONGE`, 14 efeitos especiais descritos, migração `20261117130000_bardo_monge` (24 habilidades), livros e ícones.
- **Tela de escolha de classe:** os dez botões ficam em grade e a descrição aparece embaixo, só da classe clicada.
- `mod_version` 0.41.9.

## 0.41.8 (17/11) — Classe Paladino e regra de versão

- **Paladino** (oitava classe, recurso Mana): 12 habilidades (migração `20261117120000_paladino`), Aura de Proteção passiva (jogadores a até 6 blocos levam 10% menos dano; o Paladino leva 15% menos de mortos-vivos), três ramos de talento (Baluarte, Justiça, Devoção) e o Despertar **Égide da Aurora** (cúpula que barra 60% do dano e devolve o que barrou num clarão final).
- Mecânicas novas em `habilidades/Sagrado.java`: `frx:voto` (o dano do aliado vem para o Paladino), `frx:sacrificio` (dá vida para curar e limpar o grupo), `frx:intervencao` (teleporta até o aliado e toma os inimigos dele) e `frx:juizo` (coluna de luz com dano e cura por segundo).
- **Regra de versão:** cada atualização soma 1 no último número; depois do .9 sobe o do meio; mudança muito grande abre versão cheia. As notas do site foram renumeradas de 0.41.1 a 0.41.8 e o `mod_version` passou a 0.41.8.

## 0.41.0 (17/11) — Mercado entre jogadores e bestiário no site

- **Mercado** (NPC `leiloeiro`, `moedas/Mercado.java`): anúncios a preço fixo do item da mão, vitrine paginada, compra com o vendedor fora do jogo, taxa de 5% na venda, validade de 7 dias, limite de anúncios pelo rank e balcão "Receber".
- **Bestiário no site** (`components/publico/bestiario.tsx`, `bestiarioPublico`, `/api/publico/criatura-skin`): galeria das criaturas do Códex; nome, história, golpes e skin só aparecem depois da primeira derrota.
- Docs: `sistemas/mercado.md`.

## 0.41.0 (17/11) — Mestre dos Clãs e cofre do clã

- **Mestre dos Clãs** (NPC `clas`, `clas/Clas.java` + `clas/FtbTeams.java`): ver os clãs, pedir entrada, fundar, sair, membros, pedidos e **cofre do clã** (moedas separadas do banco, com registro de movimentos e regra de saque do líder).
- Site: a riqueza do clã passa a somar o cofre; as notas de atualização mostram também a hora em que entraram no ar.
- **Vários clãs por jogador (até 3):** os clãs passam a ser do próprio mod (`frx_clas.json`), com importação única dos times do FTB Teams. O líder renomeia com uma etiqueta, troca a cor, nomeia oficiais e passa a liderança pelas janelas.
- Site: estante da Biblioteca em pixel art.

## 0.41.0 (17/11) — Terrenos

- **Terrenos** (`protecao/Terrenos.java`): o jogador marca dois cantos no mapa do JourneyMap (botão direito), vê o preço pela área (1,2 cobre por bloco) e compra. Só o dono e quem ele liberar mexem; explosões e monstros não destroem.
- Terrenos comprados ficam pintados no mapa de todos com o nome do dono (`protecao/MapaJm.java`, API de sobreposições do servidor do JourneyMap); menu do mapa em `cliente/MapaTerrenos.java`.
- Limites pelo rank da Guilda: lado máximo, área somada e quantidade (F: 16 / 256 / 1 … S: 80 / 7000 / 7).
- Terras do reino fora de venda: capitais, Torre e ponto de partida automáticos; `/frx terreno proibir|liberar [raio]`. Reserva sem mapa: `/terreno`.
- Docs: `sistemas/terrenos.md`.

## 0.41.0 (17/11) — Contratos da Guilda, coleção e clãs

- **Contratos da Guilda** (`missoes/Contratos.java`): 3 contratos por dia e 1 por semana, por jogador e pelo rank. Progresso automático, recompensa na hora, extra por fechar os três do dia. Quadro em janela pelo botão "Contratos" do Cartão de Aventureiro e do balcão.
- **Coleção** (`progressao/Colecao.java`): tipos de criatura e chefões diferentes derrotados, com marcos que pagam moedas e XP e 8 conquistas novas (5 títulos).
- **Clãs:** os times do FTB Teams viram clãs no site público, com ranking de mais fortes e mais ricos; a ficha do jogador mostra clã e coleção.
- Docs: `sistemas/contratos-colecao-clas.md`.

## 0.41.0 (17/11, tarde) — Códex de Criaturas

- **Códex de Criaturas** (painel `/admin/criaturas`, mod `aventura/Criaturas.java`): chefes e monstros cadastrados no painel, com criatura base, ranks, multiplicadores de vida, dano e velocidade, lugares (masmorras de portal, Torre, emboscadas do Nether), peso ou chance, XP, moedas e item especial ao morrer (inclusive arma do Códex de Armas).
- **Chefes:** os golpes e o lacaio são escolhidos no painel. `Chefes.criar` passa a receber o lugar e sorteia primeiro entre os chefes do Códex; a lista do código vira reserva. Os 14 chefes antigos entram como cadastros iniciais (migração `20261117090000_codex_criaturas`).
- **Monstros:** podem tomar a vaga de um monstro comum nas câmaras de portal, nos andares comuns da Torre e nas hordas do Nether.
- **Aparência:** skin 64×64 desenhada no painel (editor das skins de NPC) ou importada; viaja pela rota das skins de NPC (`papel:bicho_<código>`), sem pacote de recursos. Tamanho do desenho ajustável (`RenderRacas.escala`).
- **Painel:** contagem de derrotas, duplicar e "Invocar perto de mim". Comandos `/frx criaturas lista|recarregar|invocar`.
- Docs: `sistemas/codex-criaturas.md`.

## 0.41.0 (17/11) — Assassino com 16 habilidades

- **Assassino** passa de 7 para 16 habilidades (migração `20261117070000_assassino_novas`): Passo Fantasma (nv 2), Bomba de Fumaça (4), Lâminas Envenenadas (6), Leque de Adagas (7), Emboscada (9), Golpe de Misericórdia (11), Adaga Ricochete (13), Sangria Profunda (15, por tomo) e a suprema Dança da Morte (25).
- **Seis mecânicas novas** em `habilidades/Especiais.java`: `frx:atras`, `frx:fumaca`, `frx:laminas`, `frx:emboscada`, `frx:sangria` e `frx:danca`. Nas mecânicas de golpe, o bônus do Assassino (pelas costas e alvo ferido) é aplicado por `bonusAssassino`.
- Ainda não testado em jogo.
- **Códex de Armas** (painel `/admin/codex`, mod `armas/Codex.java`): armas únicas criadas no painel, com item base, rank (classe), raridade, dano extra, encantamentos, total no mundo e "uma por jogador". Saem só do ferreiro/armeiro ou de missão (item `codex:<código>` na recompensa). Armas que evoluem ficam vinculadas ao dono e ganham dano por nível dele. Estoque em `<mundo>/frx_codex.json`, espelhado no painel. Comandos `/frx codex lista | recarregar | dar | estoque`.
- **Aparência das armas do Códex:** editor de pixels no painel (16×16 ou 32×32, partir do item base ou importar PNG). O painel monta um pacote de recursos (`/api/publico/recursos`, `lib/codex.ts`) com um `CustomModelData` por arma (880000 + número) e o mod manda o pacote a quem entra (`sendTexturePack`), reenviando quando muda. Tabela nova `ArmaCodex` (migração `20261117080000_codex_armas`).
- **Comando `/ping`** e **`/frx ping`** (`progressao/Ping.java`).
- **Menu do painel em grupos** (`components/menu.tsx`): Geral, Jogadores, Progressão e combate, Economia e itens, Mundo; cada grupo abre e fecha (o navegador lembra), com ícone por tela, e a barra lateral fica fixa ao rolar a página.

## Painel (16/11, noite) — Site público em `/` e painel em `/admin`

- **Site público** na raiz do endereço (`craft.frgomes.com.br`), sem login: status, jogadores online, acontecimentos, rankings, Torre, temporada, mapa, sistemas, mods e como entrar. Detalhes em [05-painel](05-painel.md).
- **Painel admin** mudou para `/admin` (todas as telas, links e atalhos). Os endereços antigos (`/servidor`, `/missoes`...) deixam de existir.
- **Menu "Dinheiro dos jogadores"** (`/admin/dinheiro`): bolsa, banco e total de cada um, com busca e ordenação; tira um valor da bolsa ou do banco, ou zera tudo. Só age em quem está online (usa `/frx admin <nick> tirarmoedas|banco`).
- **Dungeon de portal única por portal** (`aventura/Fenda.java`): todos que atravessam caem no mesmo lugar, antes era uma por grupo. **Lotação por rank:** F 2, E 3, D 3, C 4, B 4, A 5, S 6. Quem já entrou conta na lotação mesmo depois de morrer ou sair, e pode voltar. Ainda não testado em jogo.
- **Classes de equipamento valem para arcos e bestas** (`progressao/ClassesEquip.java`): tabela `DISTANCIA` (arco F, besta E, arcos de mods de D a A) e, para arma de longe fora da tabela, a raridade (comum D, incomum C, raro B, épico A). Acima do rank o arco não puxa nem dispara. Ainda não testado em jogo.
- **Site mais visual:** galeria de aventureiros com o boneco da skin, pódio dos três mais fortes, rostos nos rankings e **ficha do jogador** ao clicar no nome (skin, nível, raça, Guilda, feitos, habilidade única e habilidades aprendidas). A skin é a que o SkinRestorer gravou em `<mundo>/skinrestorer/<uuid>.json`.
- **Notas de atualização** no site (seção Novidades), escritas para jogador em `painel/src/lib/notas.ts`. A cada `/publicar`, acrescentar ali o que mudou.
- **Ponto de partida do mapa** corrigido: vem do servidor ou do `level.dat`, não mais do `posicoes.json` (que guarda o centro de Tempest).
- **Banco editável no painel** (`/admin/dinheiro`): clique no saldo para definir o valor, mesmo com o jogador offline. Comando novo `/frx bancooffline <uuid> <cobre>`; offline, o valor espera em `<mundo>/frx_banco_pendente.txt` e entra no próximo login.
- **Chefes das masmorras dos reinos** (`Zonas.aplicarNivel`): chefe dentro de uma área de nível fixo (`AreasNivel`) recebe o bônus de nível inteiro, mais +300% de vida e +100% de dano. Jogador abaixo do nível 50 causa no máximo 20% do dano e recebe pelo menos o triplo. Masmorra enterrada embaixo de capital nunca fica abaixo do nível 50. Vale para chefes que nascerem depois da atualização. Ainda não testado em jogo.
- **Rank da Guilda para trocar de dimensão** (`Zonas.barrarDimensao`): Nether exige Rank D e o End exige Rank C. Vale para portal, waystone e qualquer teleporte; criativo e espectador passam. O painel pode trocar em `zonas.rankMinimo = { "dimensao": "D" }`. Quem já está lá dentro não é expulso. Ainda não testado em jogo.
- **Mods novos** (instalados em 16/11, 20:57): Naturalist, Mythic Mounts, Artifacts, Macaw's (Bridges, Roofs, Doors, Furniture, Windows, Fences and Walls), Bygone Nether e Piglin Proliferation, mais as dependências Patchouli e Cloth Config API. O packwiz não puxou o Cloth Config sozinho e o servidor não subiu na primeira tentativa (Artifacts exige `cloth_config` 11.0.99+); ao adicionar mod, conferir `Missing or unsupported mandatory dependencies` no `latest.log`.
- **Nether extremamente difícil:** faixa de nível 22–40 (era 15–35), dureza da dimensão +150% de vida e +100% de dano (`Zonas.DUREZA_PADRAO`) e **emboscadas** (`aventura/Inferno.java`): a cada 6 a 11 min (a primeira aos 3 min) nasce perto de cada jogador uma horda de 4 a 7 monstros ou, em 25% das vezes, um chefão de `Chefes` do rank dele. Mods na fila: Bygone Nether (estruturas e monstros por bioma) e Piglin Proliferation. Ainda não testado em jogo.
- **Torre em grupo de até 5** (`Torre.MAX_GRUPO`): sem comando nem `/grupo`: alguém pisa no portal do saguão, contagem de 5 s, e sobem juntos todos os que estão no saguão (os 5 mais perto do portal). Por companheiro a mais: +1 nível nos monstros, +40% de vida, +10% de dano, +3 monstros por andar e chefe com +90% de vida. **XP dividida** (`xpPorMembro`): o prêmio do andar cresce 50% por companheiro e é repartido igualmente (2 = 75% cada, 3 = 67%, 4 = 62%, 5 = 60%). Ainda não testado em jogo.
- **Lojas respeitam o rank** (`MenusNpc.ofertasDe`): ferreiro, armeiro e mercador só mostram armas e armaduras de classe até o rank da Guilda do jogador. Para o Rank F, que não usa ferro, ferreiro e armeiro oferecem pedra e couro (`Lojas.basicos`). Ainda não testado em jogo.
- **Dragão no fundo do site** (`components/publico/dragao.tsx`): silhueta própria que cruza a página indo e voltando.
- **Loja da Torre em janela** (`Torre.MenuLoja`): o Mercador abre uma janela de baú com os itens; passar o mouse mostra preço e se dá para comprar, clicar compra. Feita só no servidor (`ChestMenu` com cliques bloqueados), sem código de cliente. Ainda não testado em jogo.
- **Chefes épicos dos mods na Torre** (`Torre.EPICOS`): nos andares 20, 40, 60 e 80 o chefe é sorteado entre chefes de Mutant Monsters, Twilight Forest, Mowzie's Mobs, Illager Invasion e Cataclysm (só os que existem no servidor). Vida extra menor que a dos chefes comuns (andar/40 + 60% por companheiro), nome dourado e aviso na tela. Andares 10, 30, 50, 70 e 90 seguem com `Chefes`; o 100 é o Wither. Ainda não testado em jogo.
- **Invocações que crescem** (`Habilidades.invocar`): força = talento × (1 + 10% por nível da habilidade) × (1 + 4% por nível do jogador); o nome mostra o nível. Antes só o talento contava.
- **Sombras sobem de nível com o dono** (`Sombras.aoMorrer`): abate do Invocador conta para as sombras em campo a até 24 blocos; antes só o golpe final da própria sombra contava.
- **Ajustes de admin com jogador offline** (`progressao/AjustesAdmin.java`): `/frx ajustar <nick> nivel <n> | rank <F..S> | torre`. Offline, o pedido espera em `<mundo>/frx_ajustes.txt` e entra no próximo login.
- **Barra de experiência das sombras** (`cliente/TelaSombras.java`): na ficha, "Nível n/10 · feitos/necessários abates" com barra roxa; na lista, uma barrinha ao lado do nível. O nível n pede 3 × n² abates.
- **Biblioteca no site** (`painel/src/lib/livros.ts`, `components/publico/biblioteca.tsx`): 10 livros sobre o mundo (guia, Guilda e ranks, missões, economia, Torre, portais e chefes, dimensões, raças, talentos e poderes, eventos) e 1 por classe, com leitor de páginas que vira (duas páginas no computador, uma no celular, setas do teclado). Ranks, missões do quadro e habilidades vêm do banco; o resto é texto em `livros.ts`, que precisa ser atualizado quando uma regra mudar.
- **Vida dos outros jogadores à vista** (16/11, 22:23, sem reinício): placares do jogo `frx_vida` (número com ❤ abaixo do nome) e `frx_vida_tab` (corações na lista do TAB), criados pelo console com `scoreboard objectives add ... health`. Ficam salvos no mundo; para tirar, `scoreboard objectives remove frx_vida` e `frx_vida_tab`.
- **Queda de 16/11, 22:32:** painel e servidor caíram juntos sem deixar erro (o log do servidor parou às 22:27 sem mensagem de desligamento; o `painel.log` foi sobrescrito na religada). A vigia do agente religou em cerca de 1 min. Segunda queda desse tipo (a outra foi em 15/11). Para a próxima, o `iniciar-frx.bat` passa a guardar o log anterior em `logs/painel-anterior.log`.
- **Nether recriado** (16/11, 22:42): com o servidor desligado, a pasta `server/FRX-WORLD/DIM-1` foi removida e o Nether nasce do zero, já com Bygone Nether e Piglin Proliferation. A cópia do Nether antigo foi apagada a pedido; ele só existe nos backups do mundo anteriores a essa hora.
- **Mods de rede** (16/11, 22:54): Connectivity 7.7 (+ Cupboard 4.2, CurseForge) e Krypton Reno 26.1.1 (Modrinth `krypton-fnp`). **Cuidado com o `pack/pendentes.txt`:** quando o nome não é um slug exato, o packwiz pesquisa e instala o primeiro resultado sem avisar (`cupboard` virou Aesthetic Storage e `connectivity` virou No Moon Network Fix; os três intrusos foram removidos em seguida). Use o endereço completo do projeto (`curseforge https://www.curseforge.com/minecraft/mc-mods/<slug>`) e confira no `logs/pack.log` se o nome em "successfully added" é o esperado; "Searching Modrinth..." é sinal de que ele caiu na pesquisa.
- **Tranca de baú** (`protecao/Trancas.java`): agachado, clique com um gancho de armadilha num baú, barril, fornalha ou qualquer bloco que guarda itens para trancá-lo (gasta o gancho). Só o dono abre e quebra; explosão não destrói; outro jogador não coloca funil embaixo. Agachado + gancho de novo destranca e devolve o gancho. Baú duplo conta inteiro. O dono fica no próprio bloco (`frx_tranca_dono` no ForgeData). Não cobre funis com carrinho nem máquinas do Create puxando itens. Ainda não testado em jogo.
- **Comando de ping** (`progressao/Ping.java`): `/ping` (todos) mostra o ping do jogador com nota (ótimo, bom, regular, ruim) e o TPS do servidor; `/frx ping` (admin) lista o ping de todos os online.
- Rotas sem login: `/api/publico/dados`, `/api/publico/mapa-tile`, `/api/publico/jogador` e `/api/publico/skin`. Não expõem e-mail, UUID, IP, chat, inventário nem posição de jogador.

## 0.41.0 (16/11) — Classes de equipamento, dungeon de portal, chefões e moedas só por missão e venda

- **Classes de equipamento por rank da Guilda** (`progressao/ClassesEquip.java`): armas e armaduras, inclusive de outros mods, exigem o rank da classe para usar.
- **Portais** levam a uma **dungeon temporária** (`aventura/Fenda.java`) com três câmaras e chefão; só entra quem tem o rank do portal ou maior. As ondas no mundo aberto saíram.
- **14 chefões com mecânicas** (`aventura/Chefes.java`), sorteados pelo rank; também nos andares de chefe da Torre.
- **Torre:** XP só ao vencer o andar, com curva que começa quase em zero; morte de verdade com lápide na porta, perda de XP e 10 min de espera.
- **Moedas** só por missões e venda de itens: saíram de baús, monstros, chefes, invasões, campanhas, portais, Torre, procurados, tesouros, história, temporada, soldo e FTB Quests. Runa da Fortuna passa a dar XP em dobro; temporada paga em runas.
- **Classes, cuidado na virada:** na primeira entrada de cada jogador toda a armadura vai para a mochila; armadura proibida nunca cai no chão (mochila, depois baú de ender; sem espaço, fica no corpo até abrir vaga).
- **Mochilas** (Sophisticated Backpacks): ninguém abre a mochila que outro jogador está usando (`allowOpeningOtherPlayerBackpacks = false`).
- **Floresta do Crepúsculo mais difícil:** faixa de nível 14–30 (era 10–25) e dureza da dimensão, +80% de vida e +50% de dano em todo monstro de lá (`Zonas.dureza`, ajustável em `zonas.dureza` no painel).
- **Torre mais difícil:** nível do monstro 3 + 1,4 × andar, +5% de vida e +2% de dano por andar, mais monstros por andar (até 18) e Velocidade a partir do andar 30.
- Ainda não testado em jogo.

## 0.41.0 (15/11, noite) — Aventura, Torre Infinita, runas, habilidades novas e cidades protegidas

- **Mecânicas especiais de habilidade** (`habilidades/Especiais.java`): o campo *efeito* aceita `frx:puxar`, `frx:provocar`, `frx:salto`, `frx:fenda`, `frx:executar`, `frx:vampirismo`, `frx:refletir` e `frx:lancar`. Servem para qualquer classe; o painel sugere a lista no campo.
- **Guerreiro** passa de 6 para 15 habilidades (migração `20261115180000_guerreiro_novas`): Arremesso de Machado, Gancho de Corrente, Provocar, Salto Esmagador, Postura de Revide, Fenda Sísmica, Executar, Sede de Sangue (tomo) e Ira do Titã (segunda ultimate, nível 25).
- Em jogo desde o reinício de 15/11 13:22; balanceamento ainda por ajustar.
- **Arqueiro** passa de 6 para 14 habilidades (migração `20261115190000_arqueiro_novas`), com oito mecânicas novas em `Especiais.java`: `frx:explosiva`, `frx:ricochete`, `frx:marca`, `frx:gancho`, `frx:leque`, `frx:voleio`, `frx:perfurar` e `frx:armadilha`. Ainda não testado em jogo.
- **Mago** passa de 6 para 15 habilidades (migração `20261115210000_mago_novas`), com `frx:congelar`, `frx:misseis`, `frx:escudo_mana`, `frx:trocar`, `frx:sifao`, `frx:zona` e `frx:singularidade`; `frx:ricochete` agora usa o elemento (Corrente de Raios). Ainda não testado em jogo.
- **Cosmetic Armor Reworked** no pack (esconder armadura e mostrar a skin).
- **Benefícios do rank da Guilda** (`Guilda.bonusMissao/desconto/pagarSoldo`): por rank acima de F, +10% em missões, 2% de desconto e soldo diário de 60 cobre; aparecem no cartão e na promoção. Ainda não testado em jogo.
- **Moradores das capitais** (`reinos/Populacao.java`): não morrem mais para monstro, dragão, parede ou invasão (só jogador fere); morador ou guarda que morre volta em 10 min perto de onde caiu (`frx_repor.txt`). O arquivo foi semeado com as mortes de 14 e 15/11 tiradas do log.
- **Dragões** do Ice and Fire não quebram mais blocos (`Dragon Griefing = 2`).
- **Portais:** ficam 20 min abertos (eram 12); recompensa de 300 × (rank+1)² cobre e 300 × nível de XP (eram 100 e 120); chance de tomo 30% + 10% por rank; coluna de luz visível a 500 blocos; ponto global no JourneyMap pela API de servidor (`Portais.pontoGlobal`). Ainda não testado em jogo.
- **Aventura** (pacote `aventura/`, ver [sistemas/aventura.md](sistemas/aventura.md)): história principal em 14 capítulos com o Rei Demônio no fim, temporadas mensais com placar, mural de procurados, Torre Infinita de 100 andares, eventos do céu (Lua de Sangue e chuva de meteoros) e mapas do tesouro. Ainda não testado em jogo.
- **Torre:** quadros de ranking ao lado da porta (mais longe e mais abates), andares temáticos com salas maiores (Deserto, Floresta, Geleira) e barra no topo da tela com o andar. Ainda não testado em jogo.
- **História no livro de missões:** capítulo «História Principal» no FTB Quests (14 missões, conquistas `historia_1..14`). Torre: escolha de continuar ou sair a cada andar e Cozinheiro no andar seguro.
- **Torre:** fichas, baú do andar seguro e Loja da Torre. **Ladrão** (`eventos/Ladrao.java`): evento raro (5 em 1000 por minuto) em que um ladrão leva uma moeda e foge por 15 s; quem pega recebe dez vezes. `/frx ladrao [jogador]`, `/frx ladrao chance <n>`; skin pelo painel (papel `ladrao`). Ainda não testado em jogo.
- **Runas** (`aventura/Runas.java`): 11 runas de arma e armadura em três níveis, encaixadas na bigorna. Ainda não testado em jogo.
- **Anéis:** 10 espaços de anel no Curios (`server/kubejs/data/frxworld/curios/slots/ring.json`).
- **Skins de jogador** em servidor offline: mod SkinRestorer.
- **Ronaldinho** (`eventos/Craque.java`): evento raro e aleatório. Uma vez por minuto cada jogador tem 4 em 1000 de chance (≈ 1 vez a cada 4 h de jogo): ele aparece, dribla em volta do jogador com a bola, dá a caneta (o jogador gira 180°), some numa nuvem e deixa a "Bola do Bruxo". Aviso no chat para todos. `/frx ronaldinho [jogador]` força; `/frx ronaldinho chance <0-1000>` ajusta (`frx_ronaldinho.txt`). Skin pelo painel (NPCs → Ronaldinho, papel `craque`). Ainda não testado em jogo.

## 0.41.0 (13/11) — Mundo que reage, nomeação, bestiário, missões de rank e Habilidade Suprema

- **NPCs que reagem a quem você é** (`reinos/Reacoes.java`): a fala muda com o rank da Guilda, a raça à mostra, o título em uso e o nome recebido de um rei.
  - O guarda ignora um Rank F, respeita do Rank C para cima e faz reverência a um Rank A ou a quem foi nomeado. Raças das trevas ficam sob vigia.
  - O sacerdote desconfia de vampiro, demônio e Rei Demônio, e reverencia anjo e Ser Celestial. Diante de um Deus, todos se curvam.
  - Rei, taverneiro, sábio, cartógrafo, ferreiro, armeiro, mercador, cozinheiro, banqueiro e recepcionista também têm falas próprias.
  - A raça lendária disfarçada conta como a raça do disfarce. A reação entra em cerca de 2 a cada 3 conversas; nas outras vale a fala normal ou a do painel.
- **Nomeação pelo rei** (`reinos/Nomeacao.java`): ao concluir a campanha de um reino, o rei faz a cerimônia.
  - O primeiro rei oferece três nomes e o jogador escolhe um (clique no chat). Os reis seguintes reconhecem o nome e somam a bênção do reino.
  - Cada nomeação dá **+1 coração e +2% de dano, para sempre**. Há sinos, anúncio no servidor, raio (só visual) e o título "<Nome>, o Nomeado".
  - Quem concluiu a campanha antes desta versão recebe a cerimônia ao falar com o rei.
  - Comandos: `/nomeacao`; admin: `/frx nomeacao <reino>` e `/frx nomeacao limpar`.
- **Habilidade Suprema** (`habilidades/Suprema.java`): no nível 5 da Habilidade Única, `/suprema prova` chama o Eco da habilidade (4 minutos, sem morrer; nova tentativa em 10 minutos).
  - Vencendo, a habilidade ganha nome novo, um degrau a mais no passivo e um **efeito ativo**, usado com **Agachar + F** (ou `/suprema usar`).
  - Grande Sábio → Senhor da Sabedoria; Devorador → Senhor da Gula; Fúria do Dragão → Ira do Dragão Verdadeiro; Corpo de Aço → Fortaleza Absoluta; Passo Sombrio → Soberano das Sombras; Olho do Falcão → Olho Divino; Sangue Real → Monarca Carmesim; Filho do Vento → Deus do Vento; Segunda Chance → Fênix Eterna; Instinto do Caçador → Predador Ápice.
  - Admin: `/frx suprema nivel5`, `/frx suprema dar`, `/frx suprema tirar`.
- **Bestiário** (`progressao/Bestiario.java`): capítulo novo no livro de Quests, com uma página por tipo de monstro de todos os mods.
  - A página se completa ao matar o monstro pela primeira vez (tarefa `kill` do FTB Quests) e paga XP.
  - Mostra a ameaça (Rank F a S, pela vida e ataque base), as fraquezas e os biomas onde nasce.
  - O arquivo `config/ftbquests/quests/chapters/bestiario.snbt` é refeito ao ligar o servidor quando a lista de monstros muda.
- **Missões de rank na Guilda** (`missoes/Missoes.java`, `missoes/Urgentes.java`): cada missão tem um rank mínimo (F a S), escolhido no editor do painel.
  - No quadro o título traz `[Rank X]`, a lista sai ordenada por rank e quem não tem o rank vê o motivo do bloqueio. Missões de Rank E para cima exigem registro na Guilda.
  - A migração `20261113230000_missao_rank` dá às missões já cadastradas o rank da faixa de nível delas.
  - **Urgentes:** a cada 45 minutos uma caçada vira urgente por 20 minutos, com aviso do Sistema e recompensa em dobro para quem entregar no prazo. Os três números e o liga/desliga ficam no painel (Missões → Missões urgentes). Admin: `/frx urgente` e `/frx urgente encerrar`.

- **Música na abertura isekai** (`acesso/Abertura.java`): a cena toca uma música presa ao jogador, que para quando ele nasce na capital (opcional). Painel: **Convites → Abertura do primeiro login → Música** (lista de músicas do jogo, volume e a opção "Música própria"). Para usar uma música sua, salve o OGG em `core-mod/src/main/resources/assets/frxworld/sounds/abertura.ogg` e reinicie.

- **Entrada sem convite e sem fingerprint (13/11):** `exigirConvite = false` em `server/config/frxworld-common.toml` (decisão do Flavio). O kit dos amigos passou a usar o endereço fixado do AutoModpack (`host#amp1=<fingerprint>`, em `amigos/endereco-servidor.txt`), que dispensa a tela de confirmação do certificado. Com `online-mode=false` e sem convite, qualquer pessoa com o endereço entra com qualquer nick.

- **Entradas das masmorras (14/11)** (`reinos/EntradasMasmorra.java`): toda masmorra fixa enterrada ganha um pórtico de pedra negra na superfície, com o nome flutuando e um portal (obsidiana chorosa) que leva à primeira sala; lá dentro, outro portal traz de volta. As de superfície ganham só um marco com o nome ao lado da construção. Registro por mundo em `frx_entradas.txt`. Admin: `/frx masmorra entradas` e `/frx masmorra entradas refazer`. O `/masmorras` passou a mostrar a entrada, não o centro da estrutura.
- **Dano entre aliados** ligado nos grupos; **ficha do painel** criada no login quando o convite está desligado; mods **Golden Age Combat**, **Sword Blocking Mechanics** e **Just Zoom** (cliente).

- **Tempest só com o coliseu (14/11):** caixa reduzida para 29×15 chunks (x 64 a 527, z −16 a 223), com centro em 296, 104. A praça passou para o centro do coliseu (`praca: [296, 105]`) e os NPCs voltaram ao arranjo automático em anel (as posições fixas antigas ficaram em `npcs_antes_20261114` no `posicoes.json`). Original em `server/frxworld/reinos-originais/tempest-20261114-1146`; as regiões antigas do mapa estão em `backups/regiao-tempest-20261114`.
- **Ponto inicial livre:** se o admin mudar o spawn do mundo com `/setworldspawn`, a abertura isekai passa a nascer e renascer ali e o Sistema indica a distância e a direção da capital.

- **`/publicar` (15/11):** padrão de publicação em `.claude/commands/publicar.md`: atualiza a documentação desde o último `/publicar`, faz o commit (primeira linha `publicar: …`) e envia direto para a `main`.
- **Portal de Tempest (15/11):** a chegada passou para dentro da Fábrica Ancestral (223, −19, 118); antes caía numa caverna encostada nela. A escolha da sala agora exige piso, teto e paredes de construção.

- **Cidade inicial em Lubelius (15/11):** o spawn do mundo foi para o centro de Lubelius (1788, 71, 1598). A abertura isekai nasce ali, o Prólogo passou a pedir a chegada a Lubelius e, como o nível das zonas é medido a partir do spawn, a região de nível 1 agora é a de Lubelius. Todos os jogadores foram zerados (dados antigos em `backups/jogadores-20261115`).
- **Portão de capital** (`reinos/Portao.java`): `/frx portao aqui [largura]` abre um portão em arco no muro à frente do admin, com grade erguida, lanternas e quatro guardas; `/frx portao desfazer` devolve os blocos do último.
- **Ciclo do dia** (`progressao/CicloDia.java`): dia de 20 minutos e noite de 10 (o normal é 10 e 10). `/frx ciclo <dia> <noite>` muda; registro em `<mundo>/frx_ciclo.txt`. O mod desliga o `doDaylightCycle` e anda o relógio ele mesmo.

- **Arena Flamejante sob Lubelius (15/11):** masmorra `lubelius-abismo` (`cataclysm:burning_arena`, chefe Ignis), com **nível fixo 55**. Novidades que ela trouxe:
  - **Nível fixo por masmorra** (`progressao/AreasNivel.java`, campo "Nível fixo" no painel, coluna `Masmorra.nivel`): dentro da caixa da estrutura os monstros nascem naquele nível, qualquer que seja a zona. Registro em `<mundo>/frx_areas.txt`.
  - **Masmorra dentro de capital:** se a estrutura nasceria na altura da cidade, o mod a desce inteira até caber embaixo do chão (14 blocos de folga). O ajuste fica no fim da linha do `frx_masmorras.txt`.
  - **Masmorra seca:** ao descer uma estrutura para baixo de uma capital, o mod tira a água de dentro das peças, troca por pedra a água em volta e fecha com pedra a casca de 1 bloco ao redor (aquíferos e cavernas que cruzavam a parede). A lava fica. `/frx masmorra secar <id>` refaz isso numa masmorra já colocada.
  - **Portal escolhido pelo admin:** embaixo de uma capital o pórtico não é montado sozinho; use `/frx masmorra portal <id>` em pé no lugar. O comando também serve para mudar o portal de qualquer masmorra enterrada.

- **Casas de verdade nas capitais** (`reinos/Casas.java`, 15/11): as casas coladas são maquetes maciças, com um vão fechado de 1 bloco no nível do chão. `/frx casas <reino>` transforma cada vão em cômodo: cava 2 blocos para cima, põe piso de tábua, abre uma porta para o lado mais livre, uma cama e, em 60% das casas, um baú de saque do reino. `/frx casas desfazer` devolve tudo (até o servidor reiniciar). Em Lubelius: 89 casas abertas; 44 ficaram fechadas por não terem um lado livre para a porta.

- **Mestre de Obras** (papel `pedreiro`, 15/11): NPC que vende blocos essenciais em pilhas (toras, tábuas, pedra, vidro, tijolo, lã, tochas, baú, fornalha, cama…), com o desconto da reputação. Lista fixa em `Lojas.BLOCOS`. Em capitais já povoadas, coloque com `/frx npc aqui pedreiro`.
- **Banco:** o saque só tira do cofre o que cabe na bolsa (antes, com o inventário cheio, as moedas caíam no chão e sumiam); depósitos e saques ficam no log do servidor.
- **Dormir pula a noite** mesmo com o ciclo do dia alterado; **missão urgente** também vai para o chat; **portal (gate)** mostra distância e direção no chat e é marcado sozinho no mapa do JourneyMap (`cliente/MarcadorMapa.java`, por reflexão na API v2; some quando o portal fecha); **waystone global** liberada para qualquer jogador (`globalWaystoneSetupRequiresCreativeMode = false`).

## 0.41.0 — Balanceamento, túmulo e reinos menores

- **Monstros mais fracos:** por nível, +6% de vida (era 10%), +3,5% de dano (era 6%) e +0,2 de armadura (era 0,25). Dificuldade do servidor de *hard* para *normal*.
- **Perigo por nível:** monstro acima do seu nível bate +8% por nível de diferença (era 15%), com teto de ×2,2 (era ×3).
- **Elite:** vida ×1,7 a ×2,5 (era ×2,2 a ×3,4) e dano +16% a +40% (era +30% a +70%).
- **Campeão:** vida ×4 (era ×6) e dano ×1,5 (era ×1,8).
- **Jogador forte por perto:** chance de Elite ×1,5 e de Campeão ×2 (era ×2 e ×3). O nível sobe 1/3 da diferença (era metade), até a faixa + 5 (era + 10).
- **Jogador:** +0,4 de vida por nível (nível 30 ≈ +6 corações; máximo +20 corações).
- **Túmulo:** GraveStone Mod (`gravestone-mod`, via `pack\pendentes.txt`). Ao morrer, os itens ficam num túmulo no local.
- **Tempest** reduzido para 52×35 chunks (x −288 a 543, z −272 a 287), centrado no coliseu e na praça.
- **Dwargon** reduzido para 20×20 chunks (igual ao Oeste), em volta do trono, dos NPCs e do poço de entrada.
  - Os originais estão em `server\frxworld\reinos-originais\`; script em `tools\reduzir_reino.py`.
  - Precisa de mundo novo.
- **Casinhas dos NPCs** (`reinos/Oficios.java`): cada ofício ganha uma barraca 5×5 temática com balcão, e o NPC fica dentro dela, de frente para a praça.
  - Os ofícios são mercador, comprador, ferreiro (forja), armeiro, banqueiro, sacerdote, sábio, cartógrafo e taverneiro.
  - As barracas formam um anel em volta da praça (raio 12, fugindo das ruas), ou usam as posições fixas do `posicoes.json` quando há espaço. Os guardas passaram para o raio 18.
  - Não dá para quebrar uma barraca fora do criativo (registro em `<mundo>/frx_oficios.txt`).
- **Tesouros nas masmorras** (`reinos/Masmorras.java`):
  - Ao colar uma masmorra fixa (como a Fábrica Ancestral sob o coliseu), 5 baús do Lootr são espalhados pelas salas, com a tabela `frxworld:chests/masmorra`. Ela traz diamantes, ouro, netherite, livros encantados, tomos e equipamento encantado, e tem raridade de masmorra.
  - Ao derrotar o chefe, aparece um baú de prêmio onde ele caiu (`masmorra_chefe`: lingote de netherite, tomo arcano, maçã encantada e mais).
  - `/frx masmorra baus` põe 5 baús nas salas em volta de quem rodou, para mundos já gerados.
- **Servidor offline** (TLauncher/Shiginima): `online-mode=false`; o acesso continua só pelo convite, preso ao nick (sem senha). Até usar o convite: sem chat e sem comandos. O kit do amigo agora pergunta o launcher.
- **Cambista** nas capitais (troca de moedas sem taxa) e **Rings of Ascension**: anéis comuns nos baús das masmorras e um anel forte garantido no baú do chefe.
- **Backup automático:** o atalho Desligar guarda o mundo (zip) e o banco do painel (SQL) em `backups\`, mantendo os 7 mais recentes.
- Painel: migração `20261110200000_balanco_monstros` aplica os novos valores e volta as chances de Elite/Campeão para 5% e 0,5%.
- AutoModpack: os mods dos amigos baixam sozinhos ao entrar no servidor (kit `amigos/INSTALAR.bat`).
- **Menu do banqueiro** (`TelaBanco`): clique abre a tela com saldo do cofre e da bolsa, abas Depositar / Sacar / Câmbio (Shift = de 10 em 10). O cambista abre a mesma tela só com o câmbio.
- **Menu do ferreiro e do armeiro** (`TelaForja`): aba para aprimorar/reforjar (custo, material, chance, escolha do item pela barra) e aba Loja com as ofertas do NPC. Agachado + clique ainda abre a troca clássica.
- Rede: pacotes `AbrirMenu`/`AcaoMenu`, protocolo 11 (cliente e servidor precisam do mesmo jar).
- Painel: botão **Tornar admin** na ficha; raça na ficha; editor das **faixas de nível por dimensão** (Progressão → Zonas); telas de Masmorras, Chefes de mods, Habilidades e Eventos redesenhadas; skin do Cambista em NPCs; fichas duplicadas do mesmo nick são unidas no login.
- **Lojas pelo nível do jogador** (`reinos/Lojas.java`, `reinos/Catalogo.java`):
  - Ferreiro (armas/ferramentas) e armeiro (armaduras): patamares Nv 1 ferro, 10 ferro Incomum +2, 20 diamante, 30 diamante Raro +3, 40 netherite, 50 netherite Épico +5. Aparecem o patamar do jogador e o anterior.
  - Mais o "estoque do dia": até 12 armas/armaduras dos outros mods, medidas pelo dano/defesa (só itens com receita e até o nível 60), com preço pela força.
  - Mercador: cada item do painel (Economia) tem **nível mínimo**; migração `20261111230000_loja_nivel` define níveis para os itens antigos, pausa armas/escudo/arco e cria itens de nível alto.
  - **Cozinheiro** (NPC novo, `/frx npc aqui cozinheiro`): só comida, de todos os mods, 18 itens por dia conforme o nível.
- **Janela de Sistema** (`progressao/Sistema`, `cliente/HudSistema`, pacote `AvisoSistema`): caixa azul no topo da tela para subir de nível, missão concluída, conquista/título, prova e promoção.
- **Guilda de Aventureiros** (`progressao/Guilda`, `cliente/TelaGuilda`): NPC **recepcionista** (`/frx npc aqui recepcionista`), item **Cartão de Aventureiro** (`frxworld:cartao_aventureiro`) e **prova de promoção**. O rank F–S agora só sobe na prova: nível mínimo do rank (aba Progressão → Ranks) + derrotar o Examinador em 3 min sem morrer; falhou, espera 10 min. Prêmio: 2 ouro por degrau. Protocolo de rede 12.
- **Habilidade Única** (`habilidades/Unica`): cada jogador desperta uma das 10 passivas no primeiro login (Grande Sábio, Devorador, Fúria do Dragão, Corpo de Aço, Passo Sombrio, Olho do Falcão, Sangue Real, Filho do Vento, Segunda Chance, Instinto do Caçador). Evolui do nível 1 ao 5 com monstros abatidos (50 / 200 / 600 / 1500). `/unica` mostra; admin: `/frx unica sortear` ou `/frx unica <id>`.
- **Portais de masmorra** (`reinos/Portais`): a cada 40 min, 50% de chance de abrir um portal com rank perto da capital mais próxima de um jogador. Chegar a 6 blocos começa a incursão (3 ondas + Guardião, monstros do nível do rank, listas da aba Invasões). Fechou: XP e moedas para quem estiver por perto. 12 min sem fechar (ou 8 min de luta): o portal se rompe e começa uma invasão na capital. `/portal` mostra onde está; admin: `/frx portal aqui [rank]`, `/frx portal fechar`.
- **Apresentação de chefe** (`cliente/HudChefe`): ao ver um chefe pela primeira vez (até 32 blocos), barras de cinema, nome grande e música de batalha até ele morrer ou ficar para trás. O Guardião do Portal agora conta como chefe.
- **Fases de chefe** (`progressao/Combate`): aos 66% e 33% da vida o chefe enfurece (velocidade; depois força e resistência) e quem está a até 48 blocos é avisado na janela de Sistema.
- **Dano flutuante** (`cliente/DanoFlutuante`, pacote `NumeroDano`): números saltam das criaturas quando um jogador bate (branco; dourado com "!" se tirar 30% da vida de uma vez) ou apanha (vermelho).
- **Título acima da cabeça**: o título escolhido em `/titulo` aparece numa linha roxa sobre o nome dos outros jogadores (`SyncNivel` leva o título). Protocolo de rede 13.
- **Abertura isekai no primeiro login** (`acesso/Abertura`, `cliente/TelaAbertura`): assim que o convite é aceito, tela preta com as falas do Sistema digitadas letra a letra, depois escolha de raça, escolha de classe, o despertar da Habilidade Única e o nascimento na capital inicial (que também vira o ponto de renascimento). O jogador fica imune enquanto a cena roda; a habilidade única deixa de ser anunciada no chat para quem ainda vai ver a abertura. Teste com `/frx abertura`. Painel: **Convites → Abertura do primeiro login** (ligar/desligar, capital e as falas).
- **Missões e conquistas saíram do inventário**: as abas Missões e Conquistas foram removidas da fileira do inventário (sobraram 6). As conquistas viraram o capítulo **Conquistas** do livro de Quests (28 quests agrupadas em Caçada, Presas, Chefes, Jornada, Ofício e riqueza, Os reinos e Cicatrizes), ligadas por advancement `frxworld:frx/conq_<id>` que o `Marcos` concede — inclusive para quem já tinha a conquista. As missões dos reis já estavam no capítulo "Os Oito Reinos".
- **Mercador com o menu do ferreiro**: clicar abre a mesma tela de loja, com a lista do painel filtrada pelo nível mais um estoque do dia de até 10 utilidades dos mods (itens com receita que não são arma, armadura, comida nem bloco; épico fica de fora).
- **Comprador aceita qualquer item** (`reinos/Avaliador`, `cliente/TelaVender`): preço automático pela raridade do jogo, pela raridade/forja do FRX, encantamentos e desgaste; moedas e o Cartão da Guilda não são aceitos. "Vender tudo" pede confirmação.
- **Limite de ouro por dia**: o comprador paga até um teto que cresce com o nível (padrão 20 ouro + 3 por nível), mostrado na tela e renovado todo dia.
- **Evolução de raça** (`racas/Evolucao`): ao bater um marco (nível, honra com um reino, campanha ou chefe mundial), a raça da mesma família sobe um degrau com `/evoluir` — cena com partículas, título na tela e anúncio no servidor. A troca não cobra moedas.
- **Diálogo com retrato** (`reinos/Dialogos`, `cliente/TelaDialogo`): rei, taverneiro, sacerdote, sábio e cartógrafo abrem uma caixa de fala com o NPC desenhado ao vivo, texto digitado letra a letra e opções de resposta (missão, reino, quadro, loja). Agachado + clique mantém a troca antiga.
- Painel: **Economia → Comprador** (preços por raridade, fração de venda, bônus de encantamento e o teto diário) e **NPCs e skins → Falas da caixa de diálogo** (uma fala por linha, `{jogador}` vira o nick).
- Ranckor's Rings of Power: pendente (download manual do jar em `pack\mods`).

## 0.40.0 — Fase 2: FTB Quests, Apothic Attributes e dimensões

- Bat `pack/adicionar-mods-fase2.bat`: FTB Quests (+ Library, Teams, Architectury), Apothic Attributes (+ Placebo), Twilight Forest, Aether, Blue Skies (+ Structure Gel), Undergarden e Deeper and Darker.
- `atributos/Apoth.java`: ponte com o Apothic. Talentos, raças e equipamentos passam a dar crítico, esquiva, roubo de vida, perfuração e mineração.
- `Zonas`: faixas de nível por dimensão, título ao trocar de dimensão, fatores de perigo e de XP.
- `Ranks`: Elites e Campeões respeitam a faixa, e um jogador forte por perto gera desafios maiores.
- `Marcos`: 48 advancements ocultos para as tasks do FTB Quests.
- `tools/gerar_ftbquests.py`: 11 capítulos e 78 quests.

## 0.39.0 — Monstros com rank

- `progressao/Ranks.java`: Normal (`Zumbi Lv. 3`), Elite (★1–5 e traços), Campeão (prefixo, título e barra), Chefe e Chefe Mundial.
- Rótulos no mundo (`SyncRotuloMob`, `cliente/RotulosMob`) com a cor do nível relativa à sua.
- Painel: card "Monstros com rank" em Progressão.

## 0.38.0 — Raças

- 16 raças (`racas/DefRacas`, `racas/RacasJogador`), principal + secundária, compatibilidade, troca com custo progressivo, disfarce das lendárias.
- Visual: `CamadaRaca`, aura (`ClienteRacas`), tela `TelaRacas`, sufixo no nome e no TAB.
- NPCs: 7 novos tipos de morador (beastkin, halfling, oni, vampiro, dragonoide, espírito, gigante), 35 skins novas e misturas por reino.
- Comandos `/raca` e `/frx raca`.

## 0.33.0 – 0.37.0 — Poderes especiais, Exército de Sombras e waystones

- **Despertar** (tecla B): um poder inspirado em anime para cada classe, com barra própria.
- **Exército de Sombras** na tela de Habilidades: invocar e recolher uma ou todas, libertar, 3 atalhos + Z.
- **Waystones dos reinos:** 5 por reino (centro + 4 portões), colocadas quando o chunk carrega.
- O mod envia a lista de itens ao painel (ícones e nomes nos seletores).
- Protocolo de rede **8** na 0.37 (hoje **10**).
- Painel no mesmo período: Missões, Economia, Reinos e Dungeons redesenhados.

## 0.29.0 – 0.32.0

Sem registro detalhado nesta documentação.

## 0.28.0 — Rei visível, raças com skin, forja e banqueiro

- NPCs nascem ao entrar na caixa do reino; comando `/rei`.
- Moradores com 7 raças e skins próprias (`RenderRacas`).
- Linha de raridade/aprimoramento no lore dos itens.
- Banqueiro protegido da conversão em guarda.
- Mobs do Ice and Fire fora dos reinos.

## 0.27.x — Baús por reino, saque de masmorra, Dwargon maior

- `BausReino` (Lootr, nível de saque por reino).
- `RaridadeLoot` nos baús de masmorra.
- Dwargon com 56×60 chunks.
- Menus no estilo da aba Habilidades e teclas configuráveis.

## 0.26.x — Campanhas dos 3 reinos novos e masmorras assíncronas

- Campanhas de Oeste, Lubelius e Lordes Demônios; nomes dos NPCs.
- Masmorras coladas de forma assíncrona, sem travar o servidor.
- Abas com ícone.

## 0.25.0 — Classe Assassino

Usa Energia; bônus pelas costas e contra alvos feridos. Talentos Letalidade, Sangria e Fantasma.

## 0.24.0 — Floresta Sombria em volta de Tempest

## 0.23.0 — Janela de Status (teclas E / K)

Abas Inventário, Status, Habilidades, Talentos, Reinos, Missões, Conquistas e Grupo. Protocolo **5**.

## Até 0.22.0 — Fundação

- Fases 0–2: painel, convites, servidor e pack; XP, níveis, ranks e morte; missões, quadro e taverna.
- Dungeons próprias (catacumba em 3 camadas), chefes de mods (0.8), eventos de estrada (0.9), classes, mana e habilidades (0.10).
- Reinos e capitais com NPCs (0.11–0.12), reputação e campanhas, painel de reinos (0.22).

## Anotado para depois: site, fase 3 (não começar sem o Flavio pedir)

Decisão de 18/11: as fases 1 e 2 das melhorias do site foram feitas; a fase 3 fica para depois. Itens e o risco de cada um para o desempenho do jogo:

- Descobridor do chefe e "derrotou tal chefe" no histórico: um aviso ao painel quando um chefe morre (risco quase nenhum).
- Região de quem está online, sem coordenadas: entra no aviso de status que já existe (risco quase nenhum). Depende de o Flavio liberar a regra de não mostrar posição.
- Ficha pública com vida, mana, ataque e equipamento: os dados já chegam na ficha completa (sem risco no jogo).
- Painel do Aventureiro com missões e clãs: a ficha completa fica maior; conferir antes de quanto em quanto tempo ela é montada (risco baixo).
- Mapa clicável com reinos e masmorras: só painel (sem risco no jogo).
- Chat do site ligado ao chat do jogo: risco baixo no jogo, risco de spam; a regra atual proíbe chat no site público, e a recomendação é só para quem está logado.
- Lua de Sangue, Fendas e guerra de clãs: sistemas novos de jogo, risco médio; tratar como projeto separado, por último.

Como fazer: uma parte por reinício, medindo os ticks antes e depois com gente jogando.
