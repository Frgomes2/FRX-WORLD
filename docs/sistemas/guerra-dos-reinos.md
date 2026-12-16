# Guerra dos Reinos

[← Índice](../README.md)

Cada jogador (conta) tem um reino próprio numa dimensão separada, a **Terra dos Reinos**. O sistema chega em fatias. Está no ar a **Fatia 1: o reino, sem guerra**, fechada para jogadores até o admin abrir.

Proposta completa e manual do jogador: artefatos "FRX-WORLD — Guerra dos Reinos (proposta)" e "Guerra dos Reinos — Manual do Jogador".

## Código

| Arquivo (`core-mod/.../guerra/`) | O que faz |
| --- | --- |
| `Terra` | Dimensão `frxworld:terra_reinos`, entrada, saída e troca de inventário |
| `Hex` | Mapa de 37 hexágonos: 20 de reino e 17 de recurso, 400 blocos entre centros |
| `Balanco` | Tipos de estrutura, custos, tempos, produção e limites (números para ajustar) |
| `ReinoJogador` | Dados e contas do reino: recursos, estruturas, obras e produção pelo relógio real |
| `Modelos` | Modelos das estruturas gerados por código |
| `GuerraReinos` | Comandos, menu, loja, proteção da dimensão, letreiros e relógio |
| `cliente/TelaReino`, `cliente/TelaFundarReino` | Menu do reino e tela de fundação |

Dados: `server/FRX-WORLD/frx_reinos/reinos.dat` (com `reinos.bak`) e `server/FRX-WORLD/frx_reinos/jogadores/<conta>.dat` (inventários, com `.bak`).

## A dimensão

- Mundo plano, sempre dia; chove junto com o mundo principal. Chão em y = 63; não se cava o chão.
- Sem monstros, sem dano a jogadores, sem explosões.
- Só valem os comandos `/reino`, de conversa e de grupo. Os menus do mundo principal (banco, mercado, bolsos, personagens) não abrem lá.
- Cada reino fica no centro de um hexágono. O terreno é um quadrado de 150 blocos no Castelo 1 e cresce 7 blocos por nível, até 248.

## Entrada e saída

- Ao entrar, o servidor grava no arquivo da conta o inventário, os acessórios (Curios), os efeitos, a vida, a fome e o lugar. Só depois de gravar ele limpa o jogador e entrega o inventário do reino.
- Ao sair, o inventário do reino é guardado e o do mundo principal volta, no lugar de onde o jogador saiu.
- Nada passa de um lado para o outro. Se o jogador sair da dimensão por outro caminho, a troca é desfeita na hora.
- Só entra a partir do mundo principal, fora de duelo, fora de combate e sem montaria.

## O reino

- Reino inicial: Castelo 1, Armazém, Casa (3 aldeões) e 1 construtor. Recursos iniciais: 300 madeira, 200 pedra, 200 comida e 100 FRX-Coin.
- Estruturas: Castelo, Armazém, Casa, Serraria, Pedreira, Fazenda, Mina, Posto de Venda e Cabana do Construtor. Cada uma ocupa sempre a mesma área.
- Nenhuma estrutura passa do nível do Castelo. Para melhorar o Castelo, todas as principais precisam estar no nível dele.
- Loja: o jogador compra a planta, segura e clica no chão do terreno. O contorno fica verde onde serve e vermelho onde não serve.
- Obras: uma por construtor, com tempo real (0,8 h × (nível − 1)², o dobro no Castelo). Andam com o dono offline. Estrutura de produção em obra não produz.
- Construtores: 1 de início; cada Cabana dá mais um, até 4 (500, 2.000 e 6.000 FRX-Coin).
- Produção: Serraria, Pedreira, Fazenda e Mina acumulam até 8 horas e o jogador coleta. O Armazém limita madeira, pedra e comida.
- Aldeões: as Casas dão a população; cada estrutura de produção tem vagas. Cada aldeão come 1 de comida por hora; sem comida, a produção cai pela metade.
- FRX-Coin: venda de minérios no Posto de Venda (carvão 2, ferro 5, ouro 10, diamante 40) e troca de ouro do mundo principal (1 ouro = 100, até 5 por dia, só de ida).
- Mudar de lugar e demolir: no menu da estrutura. Mudar é grátis (planta "Mudança"); demolir devolve metade do custo de construção. O Castelo não muda nem é demolido.
- Visual: cinco eras, uma a cada três níveis (madeira rústica, enxaimel, pedra, fortaleza escura, cidadela branca e dourada). O Castelo ganha algo a cada nível.
- Aldeões e construtores aparecem andando perto de onde trabalham (até 14 por reino). São figurantes; a produção é por conta.
- Mapa: aba do menu com os 37 hexágonos; clicar num reino mostra dono e nível e deixa visitar.
- Arauto dos Reinos: NPC das capitais que abre o menu. Só existe onde um admin colocar com `/frx npc aqui arauto`.
- Decoração: blocos comprados com recursos do reino na aba Decoração; livre no terreno, fora das áreas das estruturas.

## Exército (Fatia 2, parte 1)

- **Quartel** (Castelo 3): treina soldados. O nível dele libera tropas e define a força e o equipamento de todas.
- **Acampamento** (Castelo 3): abriga as tropas, com 4 + 2 × nível vagas cada.
- **Tropas:** Guerreiro (Quartel 1; 30 comida e 10 FRX-Coin; 2 min), Arqueiro (Quartel 2; 20 madeira, 25 comida e 15 FRX-Coin; 3 min) e Cavaleiro (Quartel 4; 60 comida e 40 FRX-Coin; 6 min; ocupa 2 vagas).
- **Fila de treino:** um soldado por vez (dois Quartéis treinam na metade do tempo), até 20 na fila. Cancelar devolve o que foi pago. Dispensar um soldado pronto não devolve nada.
- **Sustento:** cada vaga ocupada come 2 de comida por hora. Sem comida as tropas ficam fracas, mas nunca somem.

## Defesas e invasões (Fatia 2, parte 2)

- **Nível dos invasores**: o nível mínimo do rank da Guilda que o Castelo pede (o mesmo nível de quem pode ter aquele Castelo), em qualquer lugar do mapa.
- **Radar da batalha**: quadro no lado esquerdo da tela, só em batalha, com o reino inteiro visto de cima: muralha, portões (o atacado em dourado, o caído em vermelho), Castelo, você, todos os inimigos (vermelho) e todas as suas tropas (azul). A tecla I (Controles → FRX-WORLD) troca o que aparece: tudo, só inimigos, só tropas, desligado.
- **Onde está o inimigo**: em batalha, a linha acima dos itens mostra quantos inimigos restam, a distância, o rumo e uma seta para o mais perto; o grupo aparece no JourneyMap como "⚔ Inimigos" (vermelho) e some no fim. O aviso de portão caído diz qual portão.
- **Portões em batalha**: fecham quando a luta começa. O dono do reino atravessa clicando num portão fechado, para os dois lados; para os outros ele continua fechado até cair.
- **Torre de Arqueiros** (Castelo 3): atira a cada 2 s no inimigo mais próximo. Alcance 14 + nível blocos, dano 3 + 1,5 × nível. No topo ficam os vigias (1 até o nível 5, 2 até o 10, 3 acima), e uma escada por dentro leva até eles. Clicando num vigia, o dono entrega armadura e arco (uma peça por vigia, até a classe do Castelo) e flechas com efeito ou espectrais (estoque único das torres, uma por tiro). Arco: +15% de dano por nível de Força; Chama põe fogo. Armadura: +2% de vida no coração da torre na guerra por ponto de armadura, até o dobro. Agachado e de mão vazia, o dono recolhe tudo.
- **Muralha** (Castelo 3, uma por reino): cerca o reino inteiro, com um portão em cada lado. Não tem planta: é construída em volta de tudo e cresce junto com o terreno. Os portões ficam abertos e só fecham numa invasão. Vida do portão: 600 + 300 × nível.
- **Invasão de saqueadores:** o teste da defesa. O dono chama pelo botão "Treino de defesa" (aba Reino) e precisa estar no reino.
  - 30 s de aviso, depois 3 ondas por um dos quatro lados (3 + Castelo + 2 × força saqueadores por onda).
  - Com muralha, eles precisam derrubar o portão daquele lado. Depois vão ao Castelo e tiram vida do Coração (300 + 150 × Castelo).
  - Defendem: as tropas (até 24 saem para lutar; quem morre é perdido), as torres e o jogador, que recebe o equipamento da era do Castelo se estiver sem.
  - Vitória: 40 × Castelo × força em FRX-Coin, nas 2 primeiras do dia. Derrota: os saqueadores levam 10% de cada recurso. Reino vazio: anulada.
- Invasão automática: de segunda a sexta, uma por dia, chega 5 minutos depois de o dono entrar no próprio reino (Castelo 2 ou mais). Não paga FRX-Coin; vencer soma prestígio (igual à força da invasão). Se o dono sair, ela é anulada e volta quando ele entrar de novo. Admin: `/frx reinos auto`.
- Portão derrubado continua caído depois da invasão e não segura a próxima por aquele lado. Conserto: aba Estruturas → Muralha, 15% do preço do nível da Muralha por portão (madeira e pedra).
- Decoração não serve de defesa: tropas e saqueadores que ficam presos abrem caminho pelos blocos de decoração, e tudo volta ao lugar quando a invasão acaba.
- O Cavaleiro luta montado; se o cavalo morrer, segue a pé.
- Na Terra dos Reinos ninguém morre. Quem cai durante uma invasão não volta à luta: vira espectador sobre o Castelo e só acompanha até o fim; depois reaparece no Castelo. Durante a luta o dono pode quebrar qualquer bloco do próprio terreno (menos o chão); estruturas e muralha são refeitas quando a invasão acaba.
- Limites conhecidos: decoração do jogador pode bloquear o caminho dos saqueadores; os portões se refazem sozinhos e sem custo no fim; ainda não há invasão automática durante a semana.

## Comandos

| Comando | O que faz |
| --- | --- |
| `/reino` ou aba "Meu reino" do inventário | Abre o menu (ou a fundação, para quem não tem reino) |
| `/reino entrar`, `/reino sair` | Vai para o reino e volta ao mundo |
| `/reino visitar <reino ou nick>` | Visita o reino de outro jogador |
| `/frx reinos abrir` / `fechar` | Abre o sistema a todos ou deixa só para admin |
| `/frx reinos lista` | Lista os reinos |
| `/frx reinos tempo <horas>` | Avança o relógio do reino (teste) |
| `/frx reinos recursos <quanto>` | Define os quatro recursos (teste) |
| `/frx reinos nivel <n>` | Põe todas as estruturas no nível n (teste) |
| `/frx reinos redesenhar` | Desenha de novo as estruturas e a borda |
| `/frx reinos apagar <dono>` | Apaga o reino |
| `/frx reinos invasao [força]` | Chama uma invasão (força 1 a 5, sem prêmio) no reino onde o admin está |
| `/frx reinos vitrine`, `/frx reinos ir` | Desenha todos os modelos no hexágono do centro e leva até lá |
| `/frx reinos letreiro <n>` | Tamanho dos letreiros até o próximo reinício (padrão 5) |

## O que falta (próximas fatias)

Invasões automáticas na semana, conserto com custo, modo Comandante, guerra, pontos de recurso, hibernação de reino inativo e ajuste dos números pelo painel.

## Guerra entre reinos (Fatia 3, parte 1)

- Quando: sábado e domingo (painel: "aberta todo dia" ou "fechada"; admin: `/frx reinos guerra abrir|fechar|painel`). Castelo 3 ou mais dos dois lados.
- Como atacar: aba Mapa → reino → "Atacar este reino", ou `/reino atacar <reino ou dono>`. Precisa estar dentro do próprio reino e ter tropas.
- O dono atacante e os soldados que cabem na batalha (16 + 3 por nível de Castelo, até 60) vão para o cerco. O dono chega voando, afastado do reino, e tem 45 segundos para posicionar: olhando para o chão do lado de fora (faixa de 3 a 50 blocos da borda do terreno), a 1ª tecla de habilidade solta o próximo grupo da reserva ali, a 2ª solta todas e a 3ª desce o dono para lutar. O primeiro grupo solto decide o portão atacado e começa a batalha: portões fecham, as tropas do defensor saem, as torres atiram. Tropa que fica na reserva não corre risco. Se o tempo acabar sem nenhum grupo solto, a reserva inteira entra pelo lado sorteado.
- Os atacantes derrubam o portão, lutam com os defensores e, perto do Castelo, tiram vida do Coração. O dono atacante também bate no portão e no Coração ficando perto.
- Acaba quando: o Coração zera; o atacante fica sem soldados e cai; o atacante sai do reino; ou passam 12 minutos.
- Resultado: saque de até 15% de cada recurso, proporcional à parte do Coração destruída. 50% ou mais é vitória do atacante (+3 de prestígio, +5 se o Coração cair); menos que isso, o defensor ganha +2.
- Escudo de 12 horas para quem perde mais de 50% do Coração ou acumula 5.000 recursos saqueados. Atacar alguém derruba o próprio escudo.
- Soldado morto é perdido, dos dois lados. Tropa que saiu para atacar não defende o próprio reino. Cada reino fica em uma batalha por vez.
- Dono offline pode ser atacado. Se o servidor desligar, a batalha é anulada.
- **Guerra de teste** (ligada por padrão no painel): tudo acontece, mas sem saque e sem escudo.
- Teste sem outro jogador: `/frx reinos boneco` cria o Reino de Treino.
- Estruturas danificadas: na vitória do atacante (fora da guerra de teste), parte das estruturas do defensor fica danificada e para de funcionar (produção, torre). Conserto na aba Estruturas: 20% do preço do nível e 10% do tempo da obra (mínimo de 2 minutos), ocupando um construtor.
- Soldo: cada vaga de tropa ocupada custa 30 FRX-Coin por dia. Sem FRX-Coin a tropa luta com 70% da força (junto com a falta de comida, 42%); ninguém vai embora.

## Pontos de recurso

- São os 17 hexágonos marrons do mapa. O do centro rende FRX-Coin; os outros, madeira, pedra ou comida. Quanto mais perto do centro, mais rendem e mais forte é a guarda.
- Disputa só com a guerra aberta (sábado e domingo), pela aba Mapa → ponto → "Conquistar o ponto". É resolvida na hora, sem batalha no mundo: a força das suas tropas (tipo, nível do Quartel, comida e soldo) contra a guarda do ponto, com um pouco de sorte.
- Vitória: perde parte da tropa, e metade do que sobrou fica de guarnição no ponto (libera vaga no Acampamento). Derrota: perde 70% da tropa.
- Quem segura recebe a renda a cada minuto, a semana toda, até alguém tomar. Máximo de 3 pontos por reino. Prestígio +1 por conquista.
- Reino apagado ou adormecido solta os pontos.

## Modo Comandante

- Botão "Comandante" na aba Reino (ou `/reino comandante`), só dentro do próprio reino e fora de batalha.
- O dono vira observador e voa sobre o terreno para ver o reino de cima; não passa da borda do terreno. O menu do reino continua funcionando.
- Volta ao chão pelo mesmo botão ou comando, e sozinho se começar uma batalha.
- Durante uma batalha no próprio reino, o Comandante dá ordens às tropas da casa pelas teclas da barra de habilidades: 1ª reunir onde ele olha, 2ª defender o Castelo, 3ª atacar à vontade (`GuerraReinos.teclaNoReino`, `Invasao.ordenar`). Com ordem dada, a tropa só larga o posto para inimigo a até 7 blocos. Quem ataca outro reino não tem modo Comandante.
- A 4ª tecla de habilidade abre o menu do reino (o observador não abre o inventário).
- Construir e mudar de lugar pela visão de cima: escolha "Mudar de lugar" ou compre na loja com o modo Comandante ligado; o contorno da estrutura aparece no chão onde você olha (verde onde pode, vermelho onde não) e a 1ª tecla de habilidade confirma; a 2ª cancela. Fora de batalha.
- Ainda não existe: câmera travada em diagonal e selecionar tropas com o mouse (código do cliente).

## Reino adormecido

- Depois de 60 dias sem o dono entrar no reino nem mexer no menu, o reino adormece: sai do mapa, libera o hexágono e fica guardado inteiro (estruturas, recursos, tropas e decoração).
- Acorda sozinho quando o dono abre o menu do reino: ganha um hexágono livre e um escudo.

## Números pelo painel

- Admin → Guerra dos Reinos: multiplicadores e regras, lidos pelo mod a cada 10 segundos (`guerra/Ajustes.java`). A mesma tela mostra os reinos, o prestígio e há quantos dias cada dono não entra.

## O personagem dentro do reino

- O jogador entra na Terra dos Reinos com **tudo**: inventário, acessórios, raça, talentos e habilidades. Não há mais inventário separado nem herói igualado (decisão de 01/12: upar no mundo principal tem que valer no reino). `Terra.entrar` guarda só o lugar de onde ele veio.
- Travas que ficaram: sem voo (`Heroi.ajustar`), montarias, pets e sombras não entram, ninguém morre de verdade (o Totem da Imortalidade não é gasto) e quem cai numa batalha fica de fora até ela acabar.
- **Rank da Guilda no Castelo** (`travaRank`): para subir o Castelo a conta precisa do rank do nível: 1–3 E, 4–6 D, 7–9 C, 10–12 B, 13–14 A, 15 S (`rankDoCastelo`). Um jogador rank F funda o reino e fica no Castelo 1 até virar E. Vale o maior rank entre os personagens da conta (`Personagens.maiorRank`). Quem já passou do que o rank permite fica onde está. Liga e desliga no painel.
- Habilidades de comando do dono, só em batalha (`Invasao.habilidade`): `/reino grito` (Castelo 3, tropas a 14 blocos com Força por 10 s), `/reino cura` (Castelo 7, 30% da vida dele e das tropas a 10 blocos) e `/reino guarda` (Castelo 9, dois guardas extras, uma vez por batalha).
- **Arsenal das tropas** (`GuerraReinos.arsenal`, `vestir`): com uma peça de armadura na mão, clicar num soldado do próprio reino entrega a peça para aquele tipo de tropa. **Uma peça veste um soldado**: três peitorais vestem três soldados, e não dá para entregar mais peças do que soldados daquele tipo. Agachado e de mão vazia, o dono recolhe todas as peças do tipo. Fora de batalha. A peça não se perde quando o soldado morre.
- A loja de decoração saiu do menu: os blocos vêm do mundo principal, já que o inventário é um só.
- Quem estava dentro do reino na troca de versão sai pelo caminho antigo e recebe o inventário do mundo de volta; o que havia no inventário do reino é entregue na entrada seguinte.

## Tropas

| Tropa | Quartel | Vagas | Papel |
|---|---|---|---|
| Guerreiro | 1 | 1 | Linha de frente |
| Arqueiro | 2 | 1 | Ataca de longe |
| Cavaleiro | 4 | 2 | Montado, rápido e forte |
| Druida | 6 | 1 | Cura o aliado mais ferido a 8 blocos (4 de vida a cada 2 s) |
| Mago | 8 | 2 | Atira a 12 blocos a cada 3 s e fere quem está a 2,5 blocos do alvo |
| Assassino | 10 | 1 | Rápido, 180% do dano, 60% da vida |
| Engenheiro | 12 | 2 | No ataque: 4× no portão e 2× no Coração |

Vida, dano, velocidade e peso de cada tipo: `Balanco.TROPA_VIDA/DANO/VEL/PESO`.

## Placar da guerra: quanto do reino foi destruído

- Na guerra entre reinos, toda estrutura tem um coração (`Estado.coracoes`): vida de 80 + 50 por nível (`Balanco.vidaEstrutura`). O Coração do Castelo continua com 300 + 150 por nível do Castelo. A Muralha não tem coração (tem os portões).
- Quem ataca e está sem inimigo à vista vai ao coração de pé mais próximo e bate nele (`baterNoMaisProximo`); o dono atacante também, encostando na estrutura. Estrutura com o coração zerado fica destruída na hora (torre para de atirar) e, fora da guerra de teste, fica danificada até o conserto.
- O placar (`Invasao.destruido`) soma: Coração do Castelo 40, corações das outras estruturas 35 (cada uma pela vida que tem), tropa defensora morta 15 e o líder derrubado 10. O que não existe naquela batalha (reino sem outras estruturas, sem tropa, dono ausente) sai da conta e o resto vale mais.
- A porcentagem aparece na barra do topo durante a batalha, em cada estrutura (vida do coração no letreiro) e no aviso a cada estrutura destruída.
- Vitória do atacante: 50% ou mais, ou o Coração do Castelo destruído. A batalha só acaba antes do tempo com 100%. O saque é o saque máximo × a porcentagem.
- Nas invasões de monstros nada mudou: só o Coração do Castelo conta.

## Classe do equipamento das tropas

- A classe do Castelo (1–3 E, 4–6 D, 7–9 C, 10–12 B, 13–14 A, 15 S) é também a classe do equipamento das tropas. A classe de um item é a do resto do jogo: `ClassesEquip.classe`, a que aparece na descrição do item ("Classe D — exige Rank D da Guilda") e já cobre os itens de todos os mods, o Códex e as exceções de `config/frx_classes.txt`.
- As tropas nascem com o melhor conjunto do jogo que cabe na classe do Castelo (`faixaArmadura`, `faixaArma`): hoje, ferro na classe E, diamante na D e netherite na C; daí para cima, netherite com Proteção e Afiação de nível 1 (B), 2 (A) e 3 (S). O teste automático mostra a tabela que vale no servidor. (O Quartel continua dando a vida e o dano.)
- O dono pode trocar por peças dele da **mesma classe ou menor** (`arsenal`): armadura para qualquer tropa, arma só para Guerreiro, Cavaleiro, Assassino e Engenheiro. Uma peça por soldado.
- Peça guardada no arsenal que passa da classe do Castelo não é vestida.

## Placar da guerra: quanto do reino foi destruído

- Na guerra entre reinos, toda estrutura tem um coração (`Estado.coracoes`): vida de 80 + 50 por nível (`Balanco.vidaEstrutura`). O Coração do Castelo continua com 300 + 150 por nível do Castelo. A Muralha não tem coração (tem os portões).
- Quem ataca e está sem inimigo à vista vai ao coração de pé mais próximo e bate nele (`baterNoMaisProximo`); o dono atacante também, encostando na estrutura. Estrutura com o coração zerado fica destruída na hora (torre para de atirar) e, fora da guerra de teste, fica danificada até o conserto.
- O placar (`Invasao.destruido`) soma: Coração do Castelo 40, corações das outras estruturas 35 (cada uma pela vida que tem), tropa defensora morta 15 e o líder derrubado 10. O que não existe naquela batalha (reino sem outras estruturas, sem tropa, dono ausente) sai da conta e o resto vale mais.
- A porcentagem aparece na barra do topo durante a batalha, em cada estrutura (vida do coração no letreiro) e no aviso a cada estrutura destruída.
- Vitória do atacante: 50% ou mais, ou o Coração do Castelo destruído. A batalha só acaba antes do tempo com 100%. O saque é o saque máximo × a porcentagem.
- Nas invasões de monstros nada mudou: só o Coração do Castelo conta.

## Rank do equipamento das tropas

- O rank do Castelo é também o rank do equipamento das tropas. Elas já nascem com ele (`soldado`): E couro e espada de madeira, D malha e pedra, C ferro, B diamante, A netherite, S netherite com Proteção III e Afiação III. (Antes o equipamento vinha do nível do Quartel; o Quartel continua dando a vida e o dano.)
- O dono pode trocar por peças dele do **mesmo rank ou menor** (`arsenal`): armadura para qualquer tropa, arma só para Guerreiro, Cavaleiro, Assassino e Engenheiro. Uma peça por soldado.
- Rank de um item (`rankDoItem`), para qualquer mod: armadura pela defesa + dureza em relação à peça de diamante (até 35% E, 55% D, 75% C, 100% B, 125% A, acima S); arma pelo dano, comparado com o das espadas de madeira, pedra, ferro, diamante e netherite medidas no próprio servidor (`reguaDasEspadas`): até a de madeira E, pedra D, ferro C, diamante B, netherite e um pouco mais A, acima S. Raridade épica sobe um rank, lendária dois; forja no nível 7 ou mais sobe um.
- Peça guardada no arsenal que passa do rank do Castelo não é vestida.

## Proteções, diário e testes

- Reino recém-fundado tem escudo de 72 horas (painel: "Escudo de reino novo"). Atacar alguém derruba o escudo.
- O saque depende da diferença de Castelo (`Balanco.fatorSaque`): 20% a menos por nível que o defensor tem a menos (mínimo de 10% do normal), 10% a mais por nível que ele tem a mais (máximo de 150%). O Mapa mostra o percentual ao escolher o alvo.
- Diário das batalhas: `<mundo>/frx_reinos/batalhas.log`, uma linha por acontecimento e um retrato a cada 15 segundos de luta. É por ele que se confere depois o que houve numa invasão ou guerra.
- Testes automáticos do sistema: `guerra/Conferencia`, rodam ao ligar com os outros e em `/frx teste reino`. Só contas e dados, não mexem no mundo.

## Lançamento: versão 4.0.0

- Enquanto a Guerra dos Reinos está em testes fechados, as atualizações seguem em 3.0.x, com nota discreta no site ("ajustes internos").
- No dia em que o sistema for finalizado e aberto aos jogadores (`/frx reinos abrir`), essa atualização sai como **4.0.0**, com a nota completa no site, a entrada na Biblioteca e uma linha no changelog dizendo que a 4.0 reúne tudo o que foi construído da 3.0.41 em diante. O que já foi publicado não é renumerado.

## Equilíbrio (simulação de 01/12)

- Simulação do Castelo 1 ao 15, construindo tudo o que cada nível permite: cerca de 300 dias com os construtores sempre ocupados, 330 para quem coleta duas vezes por dia. Até o Castelo 8 quem segura é a madeira; daí em diante, o tempo das obras.
- Marcos: Castelo 3 em 4 dias, 5 em 15, 7 em 32, 10 em 75, 13 em 190.
- Custos de uma obra: madeira e pedra pela tabela; comida (30% da soma) do nível 2 em diante; FRX-Coin (60% da soma) do nível 3 em diante.
- Invasão automática a partir do Castelo 3. Soldados em batalha: 16 + 3 por nível de Castelo, até 60.
- Não simulado: combate (vale o diário das batalhas) e o tempo para subir de rank na Guilda.
