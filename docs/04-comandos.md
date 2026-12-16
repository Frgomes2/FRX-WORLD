# 04 — Comandos

[← Índice](README.md)

`<j>` = nome do jogador. `[...]` = opcional. Comandos `/frx` são de admin (permissão de operador).

## Jogador

| Comando | O que faz | Sistema |
|---|---|---|
| `/convite <código>` | Usa o convite no primeiro login (só quando `exigirConvite = true`; hoje está desligado) | Acesso |
| `/nivel` | Mostra nível e XP | Progressão |
| `/conquistas` | Lista conquistas | Progressão |
| `/raca` | Abre/mostra a sua raça | [Raças](sistemas/racas.md) |
| `/raca revelar` | Revela uma raça lendária disfarçada | Raças |
| `/raca ver <j>` | Vê a raça visível de outro jogador | Raças |
| `/talentos aprender <talento>` · `/talentos resetar` | Árvore de talentos | [Classes](sistemas/classes-habilidades.md) |
| `/sombra erguer` · `invocar` · `todas` · `guardar` · `libertar` | Exército de sombras (Invocador) | Classes |
| `/levantese` | Atalho de "erguer" as sombras | Classes |
| `/saldo` | Mostra suas moedas | [Economia](sistemas/economia.md) |
| `/banco` · `/banco sacar <v>` · `/banco depositar <v>\|tudo` | Banco | Economia |
| `/frx colecao chefe <jogador> <nome>` | Admin: registra um chefão derrotado na coleção do jogador | Progressão |
| `/enigma` | Abre o Diário do Enigma (e entrega um novo a quem não tem) | Aventura |
| `/reputacao` | Reputação com cada reino | [Reinos](sistemas/reinos.md) |
| `/titulo usar <título>` | Escolhe o título exibido | Reinos |
| `/rei` | Fala com o rei do reino atual | Reinos |
| `/campanha aceitar` | Aceita a campanha do rei | [Quests](sistemas/quests.md) |
| `/invasao` | Estado da invasão atual | Reinos |
| `/masmorras` | Lista as masmorras | [Dungeons](sistemas/dungeons-chefes.md) |
| `/chefe` | Informações do chefe mundial | Dungeons |
| `/unica` | Mostra a Habilidade Única e o progresso | [Imersão](sistemas/imersao.md) |
| `/suprema` · `/suprema prova` · `/suprema usar` | Habilidade Suprema: situação, prova e efeito ativo (também com Agachar + F) | Imersão |
| `/nomeacao` | Nome recebido dos reis e bônus | Imersão |
| `/evoluir [raça]` | Evolui a raça quando há caminho liberado | Imersão |
| `/portal` | Situação do portal (gate) aberto | Imersão |

**Teclas:** `B` = Despertar · `Z` = atalho de sombra 4 (os atalhos 1–3 começam sem tecla) · teclas de habilidade configuráveis em *Controles → FRX-WORLD*.

## Admin (`/frx`)

### Progressão e jogador

| Comando | O que faz |
|---|---|
| `/frx xp <j> <n>` · `/frx nivel <j> <n>` | Dá XP / define nível |
| `/frx classe ...` | Define a classe |
| `/frx tomo ...` | Dá tomo de habilidade |
| `/frx talentos resetar <j>` | Reseta talentos |
| `/frx despertar` | Enche a barra de Despertar (teste) |
| `/frx raca <j> definir <principal> [secundaria]` · `liberar <raca>` · `limpar` | Raças |
| `/frx admin <j> ficha` · `curar` · `banco` · `bolsa <cobre>` (define a bolsa exata) · `tirarmoedas <v>` · `reputacao ...` · `talento ...` | Ficha e ajustes do jogador |
| `/frx bancooffline <uuid> <cobre>` | Define o saldo do banco; com o jogador offline, o valor entra no próximo login (usado pelo painel) |
| `/frx codex lista` · `recarregar` · `dar <jogador> <código>` · `estoque <código> <n>` | Códex de Armas: lista, relê do painel, entrega uma arma, ajusta a contagem do mundo |
| `/frx criaturas lista` · `recarregar` · `invocar <código> <jogador>` | Códex de Criaturas: lista, relê do painel, faz a criatura aparecer perto de um jogador |
| `/frx terreno proibir [raio]` · `liberar [raio]` · `info` · `tomar` | Terrenos: marca ou libera terras do reino em volta do admin, mostra a situação do lugar, tira o dono do terreno |
| `/terreno` (jogadores) | Abre o painel de terrenos (reserva para quem não usa o mapa) |
| `/ping` | Todos: o seu ping até o servidor e o TPS |
| `/frx ping` | Admin: ping de todos os jogadores online |
| `/frx ajustar <nick> nivel <n>` · `rank <F..S>` · `torre` · `moedas <cobre>` · `item <id> <qtd>` · `chefe <nome>` · `aviso <texto>` | Define nível, rank da Guilda, zera a Torre, entrega moedas ou itens, registra um chefão na coleção ou deixa um recado; offline, entra no próximo login (`frx_ajustes.txt`; moedas pendentes se somam) |
| `/frx admin <j> habilidade aprender\|esquecer\|nivel\|todas` | Habilidades do jogador |
| `/frx moedas <j> <cobre>` | Dá moedas (em cobre) |
| `/frx reputacao ...` | Ajusta reputação |
| `/frx recarregar` | Recarrega a config do painel |
| `/frx abertura` · `/frx abertura reset` | Mostra a abertura isekai (prévia) / faz o jogador passar por ela de novo |
| `/frx unica sortear` · `/frx unica <id>` | Troca a Habilidade Única |
| `/frx suprema nivel5` · `dar` · `tirar` | Leva a Única ao nível 5 / dá a Suprema sem prova / desfaz |
| `/frx nomeacao <reino>` · `/frx nomeacao limpar` | Dispara a cerimônia de nomeação / apaga as nomeações |
| `/frx urgente` · `/frx urgente encerrar` | Sorteia uma missão urgente agora / encerra a atual |

### Itens e forja

| Comando | O que faz |
|---|---|
| `/frx raridade <N>` | Define a raridade do item na mão |
| `/frx forja <N>` | Define o refino +N do item na mão |

### Mundo, reinos e conteúdo

| Comando | O que faz |
|---|---|
| `/frx reino <id>` | Teleporta para o reino |
| `/frx waystones` · `/frx waystones refazer` | Lista / recoloca as 5 waystones de cada reino |
| `/frx npc recriar` · `/frx npc aqui` | NPCs dos reinos |
| `/frx populacao refazer` | Refaz a população dos reinos |
| `/frx decor refazer` | Refaz decorações |
| `/frx campanha pular` | Pula etapa da campanha |
| `/frx invasao parar` | Encerra invasão |
| `/frx taverna ...` · `/frx quadro ...` | Contratos da taverna / quadro de missões |
| `/frx dungeon ...` · `/frx masmorra ...` · `/frx cripta resetar` | Dungeons e masmorras |
| `/frx chefe agora` · `tempo` · `cancelar` | Chefe mundial |
| `/frx evento ...` | Evento de estrada |
| `/frx masmorra entradas` · `/frx masmorra entradas refazer [id]` | Lista as entradas das masmorras / refaz todas ou só uma |
| `/frx portal aqui [rank] [azul\|vermelho]` · `/frx portal fechar` | Abre / fecha um portal (gate) e a fenda dele |
| `/frx fenda lista` · `/frx fenda ir` | Fendas abertas (vaga, tema, quem está dentro) / ir à chegada da fenda pronta (no criativo) |
| `/frx teste fenda` | Gera 7 fendas e confere caminhos, selos e passagens escondidas |
| `/setworldspawn` (vanilla) | Marca o ponto inicial: a abertura isekai passa a nascer e renascer ali |

> Para a sintaxe exata de cada subcomando, use o autocompletar (Tab) no jogo.

## Aventura (15/11)

| Comando | O que faz |
|---|---|
| `/historia` · `/historia desafio` | Capítulo atual da história · desafia o Rei Demônio (último capítulo, no reino dos demônios) |
| `/temporada` | Placar da temporada do mês |
| `/procurados` | Contrato de procurado em aberto |
| `/torre` · `/torre sair` · `/torre continuar` | Recorde e entrada da Torre Infinita · desiste da subida · começa o próximo andar já |
| `/torre placar` · `/torre loja` · `/torre comprar <item>` | Rankings da Torre · Loja da Torre (fichas) · compra |
| `/runas` | Lista e explica as runas |
| `/portal sair` | Sai da fenda (só no portal azul; no vermelho não há saída) |
| `/frx classe` · `/frx classe definir <F..S\|livre\|automatica>` | Mostra a classe do item na mão · fixa uma exceção |
| `/frx torre aqui` · `desfazer` · `andar <n>` | Ergue a torre onde o admin está · remove · define o andar seguro do admin |
| `/frx historia <jogador> <capítulo>` | Põe o jogador num capítulo |
| `/frx temporada fechar` | Encerra a temporada agora |
| `/frx procurado` · `encerrar` | Cria um procurado ao lado · remove |
| `/frx ceu lua` · `meteoros` · `parar` | Força os eventos do céu |
| `/frx tesouro` | Dá um Mapa do Tesouro |
| `/frx runa <tipo> [nível]` | Dá uma runa |
| `/frx ladrao [jogador]` · `chance <0-1000>` | Solta o ladrão · ajusta a chance |
| `/frx ronaldinho [jogador]` · `chance <0-1000>` | Chama o Ronaldinho · ajusta a chance |
| `/pesca` | Placar do torneio de pesca da semana (todos) |
| `/x1` | Abre a aba de duelos X1; `/x1 aceitar\|recusar\|cancelar\|desistir\|assistir\|sair\|placar` (todos) |
| `/frx pesca encerrar` | Encerra o torneio agora e paga os prêmios |
| `/frx karin construir` | Constrói (ou refaz) o Templo Karin a leste de Lubelius |
| `/frx arena criar\|spawn\|espectador\|raio\|ir\|remover\|lista` | Arenas do X1 (ver [sistemas/x1.md](sistemas/x1.md)) |
| `/frx esferas ver` | Mostra o estado e o lugar de cada Esfera do Dragão |
| `/frx esferas espalhar` | Esconde as 7 esferas de novo (e tira da pedra) |
| `/frx sala construir` | Constrói a Sala do Tempo e abre a passagem no salão do Templo Karin |
| `/frx sala ir` | Leva você para dentro da Sala do Tempo |
| `/frx deathnote soltar` | Derruba um Death Note perto de você (com o aviso geral) |
| `/frx deathnote dar` | Coloca um Death Note no seu inventário |
| `/frx tita iniciar` | Começa o evento do Titã agora (ignora o limite diário e o mínimo de jogadores) |
| `/frx tita parar` | Encerra o evento do Titã sem vencedor nem punição |
| `/frx tita abrirlojas` | Faz os NPCs de Lubelius voltarem a atender antes dos 30 minutos |
| `/frx masmorra chefes` | Lista os chefes de masmorra mortos e quanto falta para cada um renascer |
| `/frx masmorra renascer` | Libera agora todos os chefes pendentes (nascem quando alguém chegar perto) |
| `/frx crepusculo chefes` | Lista os chefes do Twilight Forest mortos e quanto falta para cada um voltar |
| `/frx crepusculo renascer` | Libera agora os chefes do Twilight pendentes (o invocador volta quando o lugar carregar) |
| `/frx site codigo <nick>` | Gera o código da conta do site para um jogador (mesmo fora do jogo; vale 30 min) |
| `/frx teste tudo` | Roda todos os testes rápidos (XP, economia, classes e escudos, Mesa de Triagem, terrenos, X1) e grava `<mundo>/frx_testes.json`, que aparece na Visão geral do painel. Roda sozinho 2 minutos depois de o servidor ligar |
| `/frx teste xp`, `economia`, `classes`, `mesa`, `terrenos`, `racas`, `missoes`, `lojas` | Um teste só (todos entram no `tudo`) |
| `/frx teste habilidades` | Executa todas as habilidades do catálogo num boneco (classe certa, nível 60, recurso cheio) contra um zumbi de 2000 de vida em X 9500, Z 9500 (pula se houver jogador a menos de 128 blocos). Erro = ❌; as que não se aplicam ali (pedem arma, forma ou alvo) são listadas. Some com invocações e projéteis do boneco. Fica fora da rodada automática |
| `/frx teste raiox [nick]` | Raio-X dos personagens (do arquivo salvo): nível, rank, classe, raça, vida, ataque, armadura, dureza e velocidade de ataque, com e sem equipamento, e cada bônus (modificador) com o nome |
| `/frx teste x1 [a b]` | Teste automático do X1 com dois jogadores falsos na primeira arena pronta: referência sem duelo e, para cada kit e para itens próprios, com e sem habilidades (vida igual), golpe direto e com a mão nos dois sentidos. Mostra ✅/❌ e, na falha, em que etapa do dano o golpe sumiu. Também no log com `[TESTE]` |
| `/chefes` (jogadores) | Situação dos chefes dos reinos e do Twilight: vivo, geração e quanto falta para voltar |
| `/evento` (jogadores) | Evento da semana (sábado), abertura marcada da Guerra dos Reinos e a Bênção do Retorno do jogador |
| `/desafios` (jogadores) | Progresso dos desafios de grupo do dia |
| `/frx crepusculo registrar <chefe>` | Registra, onde o admin está (o lugar do invocador), um chefe do Twilight morto antes da regra de renascer |
| `/frx masmorra chefe <tipo>` | Marca um chefe desse tipo para nascer onde você está (para os que morreram antes da 2.0.8) |
| `/frx pokebola treinador` | Cria o Treinador de Criaturas (vende as pokébolas) onde você está, virado para você |
| `/frx pokebola tirartreinador` | Remove o Treinador que estiver a até 6 blocos |
| `/frx pokebola devolver <jogador>` | Dá uma pokébola vazia ao jogador sem contar no limite (para quem perdeu uma) |
| `/frx painel reiniciar` | Reinicia só o painel (site, admin, páginas dos jogadores); o jogo continua no ar |
| `/frx karin ir` | Leva você à ponte da base do Templo Karin |
| `/corridas` | Lista as pistas, recordes e onde fica cada largada (todos) |
| `/frx corrida criar <id> <pe\|cavalo\|barco\|elitro> <nome>` | Cria uma pista |
| `/frx corrida ponto <id> [x y z]` | Marca o próximo ponto onde você está (ou nas coordenadas): o 1º é a largada, o último a chegada; zera os recordes da pista |
| `/corrida iniciar <id>` | Começa a corrida (é o botão que aparece no chat na largada) |
| `/frx corrida placar <id> [tamanho]` · `limite <id> <min>` | Placar gigante onde você está, virado para trás de você (tamanho 1–12, padrão 3) · tempo máximo da corrida (padrão 15) |
| `/frx corrida voltas <id> <n>` | Pista de várias voltas: vira circuito e a chegada é a linha de largada, depois do último ponto |
| `/frx corrida desfazer\|zerar\|remover <id>` · `raio <id> <blocos>` | Tira o último ponto · zera os recordes · apaga a pista · muda o tamanho dos pontos (padrão 5; élitro 10) |
| `/frx noel [treno\|perdido\|jogador]` · `chance <0-1000>` | Chama o Papai Noel (trenó ou perdido) · ajusta a chance |

## Mundo e cidades (15/11)

| Comando | O que faz |
|---|---|
| `/frx portao aqui [largura 3-9]` · `/frx portao desfazer` | Abre um portão em arco, com guardas, no muro à frente do admin · desfaz |
| `/frx ciclo <dia> <noite>` | Duração do dia e da noite em minutos (padrão 20 e 10) |
| `/frx casas <reino>` · `/frx casas desfazer` | Abre as casas maciças do reino: interior, porta, cama e baú · desfaz (até reiniciar) |
| `/frx masmorra portal <id>` · `/frx masmorra secar <id>` | Põe o pórtico com portal na entrada da masmorra · tira a água de dentro |
| `/frx masmorra entradas [refazer [id]]` | Lista ou refaz as entradas das masmorras |
| `/frx npc aqui pedreiro` | Coloca o Mestre de Obras (loja de blocos) |
| `/frx npc aqui feiticeiro` | Coloca o Feiticeiro (livros encantados); só existe onde o admin pôr |
| `/frx npc aqui clas` · `leiloeiro` · `discos` · `escravos` · `costureira` · `dragoes` | Coloca o Mestre dos Clãs, o Leiloeiro, o Mercador de Discos, o Mercador de Escravos e a Costureira |
| `/frx encontro viajante` · `mercador` · `estrela` · `bau` · `carta` | Força um encontro ao lado do admin, para testar |
| `/frx npc recriar <reino>` | Recria os NPCs de um reino sem precisar estar nele (funciona pelo console) |
| `/frx npc aqui contrabandista` | Coloca o Contrabandista. Só funciona fora das capitais |
| `/frx populacao refazer` | Remove os moradores carregados e povoa de novo |

## Terras Inexploradas (3.0.0)

- `/expedicao` (todos): expedição atual, troca e quanto falta. `/expedicao sair`: volta ao mundo principal.
- Admin: `/expedicao info | portal | ir | abrir | fechar | trocar | historico`. Detalhes em [sistemas/expedicao.md](sistemas/expedicao.md).


## Mapa (3.0.5)

| Comando | O que faz |
|---|---|
| `/frx mapa pontos` | Lista os pontos globais do JourneyMap |
| `/frx mapa limparpontos` | Apaga no servidor os pontos globais de reino, de teste e repetidos (apagar pelo mapa do jogo só tira da tela de quem apagou) |
| `/frx mapa publicos` · `/frx mapa apagarpublico <n>` | Lista / apaga um ponto público de jogador (apaga também no JourneyMap do dono) |

### Guerra dos Reinos

Enquanto o sistema está fechado, os comandos `/reino` só funcionam para admin. Detalhes em [sistemas/guerra-dos-reinos.md](sistemas/guerra-dos-reinos.md).

| Comando | O que faz |
|---|---|
| `/reino` | Abre o menu do reino (ou a tela de fundação) |
| `/reino entrar` · `/reino sair` | Vai para o próprio reino · volta ao mundo principal |
| `/reino visitar <reino ou dono>` | Visita outro reino |
| `/reino atacar <reino ou dono>` | Marcha com as tropas contra outro reino (só com a guerra aberta) |
| `/reino comandante` | Liga e desliga o modo Comandante (visão de cima do próprio reino) |
| `/frx mapa pontos` · `/frx mapa apagarponto <nome>` | Lista os pontos globais do JourneyMap e apaga um deles pelo nome, no servidor |
| `/dano` · `/dano zerar` | Medidor de dano da última luta: total, por segundo, o seu e o das suas invocações |
| `/reino grito` · `/reino cura` · `/reino guarda` | Habilidades de comando do dono, em batalha (Castelo 3, 7 e 9) |
| `/reino reunir` · `/reino defender` · `/reino avancar` · `/reino seguir` | Ordens às tropas da casa, com o próprio reino em batalha: reunir onde o dono olha, defender o Castelo, atacar à vontade, seguir o dono (as tropas perto atravessam o portão com ele). As seis ordens também têm tecla própria em Controles → FRX-WORLD |
| `/frx reinos abrir` · `fechar` | Abre a Guerra dos Reinos para todos os jogadores · volta a só admin |
| `/frx reinos lista` | Lista os reinos, com hexágono, Castelo e obras |
| `/frx reinos tempo <h>` · `recursos <n>` · `nivel <n>` | Testes no próprio reino: adianta o relógio, dá recursos, define o nível de tudo |
| `/frx reinos redesenhar` · `vitrine` · `ir` · `letreiro <n>` | Redesenha as estruturas · monta a vitrine dos modelos · vai até ela · tamanho dos letreiros |
| `/frx reinos invasao [força]` · `/frx reinos auto` | Chama uma invasão de monstros de teste · chama a invasão automática do dia |
| `/frx reinos guerra abrir` · `fechar` · `painel` | Força a janela de guerra até o servidor reiniciar · volta a seguir o painel |
| `/frx reinos boneco` | Cria o "Reino de Treino", sem dono, para testar ataques |
| `/frx reinos adormecer <dono>` | Põe um reino para dormir na hora (acorda quando o dono abrir o menu) |
| `/frx reinos apagar <dono>` | Apaga um reino |
| `/frx teste reino` | Roda só os testes automáticos da Guerra dos Reinos |
