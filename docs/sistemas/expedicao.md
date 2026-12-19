# Terras Inexploradas (expedição)

Mundo à parte, como o Nether, só para explorar. Cada expedição é uma área nova de **4000 × 4000** com terreno, estruturas e masmorras nunca vistos, incluindo o que mods novos trouxerem. O mundo principal e o Nether nunca são tocados.

Código: `aventura/Expedicao.java`. Mundo: `frxworld:expedicao` (`data/frxworld/dimension/expedicao.json`, cópia da geração do Mundo Normal do Terralith). Estado: `server/FRX-WORLD/frx_expedicao.json`.

## Como funciona

- **Terra firme:** o centro de cada área é escolhido até 1000 blocos em volta da posição de fábrica, onde há mais terra e com o centro fora de mar e rio (pelos biomas, sem gerar terreno). `/expedicao novocentro` escolhe de novo o da expedição atual.
- **Mesma seed, área nova.** O Forge 1.20.1 não cria nem apaga dimensões com o servidor ligado, e todas usam a seed do mundo. Por isso o mundo é fixo e cada expedição usa uma área diferente dele: a #1 fica em 200000, 200000, e as seguintes andam 4000 blocos (40 por linha); as grandes (da #12 em diante) começam em 400000, 400000 e andam 10000. O histórico guarda número, data e centro de cada uma.
- **Troca toda semana às 05:00** (Brasília), com o servidor ligado: aviso 10 min e 1 min antes (a entrada fecha no último minuto); quem estiver lá volta ao mundo principal com tudo; a borda muda para a área nova.
- **Servidor desligado na hora:** a troca acontece ao ligar, antes de o mundo carregar.
- **Limpeza:** ao ligar o servidor, os arquivos de região das áreas que não são a atual nem a próxima são apagados. Só dentro de `dimensions/frxworld/expedicao/{region,entities,poi}`, com trava de caminho.
- **Estruturas extras (só de mods):** depois da pré-geração, o mod espalha estruturas numa grade 12×12 (até ~140; 8×8 nas áreas antigas de 2000 × 2000) com sorteio, uma a cada 2 s e só com o servidor vazio, via `place structure`. Só entram mods de exploração (Moog's Voyager, Repurposed Structures, IDAS, Towns and Towers, Nova Structures, Dungeons Arise, Dungeons Enhanced, Explorify, Structory, Graveyard, Born in Chaos, Terralith, Fossils, Cataclysm, Mowzie's, Ice and Fire, Illager Invasion e outros); nada do Minecraft puro. Para cada expedição ser única: a mesma estrutura ou família (variantes de bioma/tamanho) não se repete na área; as famílias usadas nas últimas 6 expedições (`usadas` em `frx_expedicao.json`) vão para o fim da fila; e a fila alterna entre mods. A que não combina com o bioma volta para o fim e tenta em outro lugar. `/expedicao estruturas` faz isso na hora para a expedição atual.
- **Masmorra garantida:** cada área tem uma estrutura de mod de masmorra (Dungeons Arise, Dungeons Enhanced, Better Dungeons, Cataclysm, Mowzie's, IDAS, Born in Chaos, Graveyard, Dungeon Now Loading, Ice and Fire, Samurai Dynasty, templos melhorados), entre 250 e 650 blocos do centro. Primeiro as que têm cara de masmorra no nome (torre, castelo, cripta, catacumba, fortaleza, templo, covil...); as pequenas ficam por último. Sempre uma diferente: as famílias usadas nas últimas 12 expedições vão para o fim da fila. É posta com o servidor vazio, depois da pré-geração (atual e próxima; até 3 tentativas por área), e fica em `masmorras` no `frx_expedicao.json`. Quem entra recebe a marca vermelha no mapa (JourneyMap, `expedicao_masmorra`) e a mensagem com nome e posição. `/expedicao masmorra` (admin) sorteia e põe uma agora (outra a cada vez).
- **Mais monstros:** em volta de cada jogador (48 blocos), o mod completa aos poucos até 10 monstros de dia na superfície e 16 de noite ou em caverna (1 por vez, no máximo a cada 9 s por jogador, a 30–46 blocos; até a 3.0.60 eram 30 a qualquer hora, 3 a cada 3 s), com tipos sorteados entre todos os monstros de terra do jogo e dos mods (sem chefes, sem os do servidor, sem os de água e lava, sem os de mais de 150 de vida, que ficam para as masmorras); sempre longe da chegada. Somem como os outros quando o jogador se afasta.
- **Mais fortes:** dureza da dimensão `frxworld:expedicao` = +100% de vida e +100% de dano (`Zonas.DUREZA_PADRAO`; o painel muda em `zonas.dureza`). O XP do monstro acompanha a vida.
- **Tamanho (16/12/2026):** da #12 em diante a área tem 4000 × 4000 e dura 7 dias (`RAIO_GRANDE`, `DIAS`). As áreas grandes ficam a partir de x/z 400 mil, a 10 mil blocos uma da outra (`BASE_GRANDE`, `ESPACO_GRANDE`); o estado guarda `grandeDesde`. Na migração, a #12 que já estava pronta no tamanho antigo foi descartada; a #12 grande abriu em 16/12 com `/expedicao trocar`.
- **Prêmios (4.0.9):** pontos = a conta do ranking do site (`expedicaoPesos` na config de jogo). A cada 500 pontos, 5 ouro e 2% da XP do nível (checado a cada minuto, `marcos` na ficha). No fechamento, o pódio do ranking (mínimo 1000 pontos) ganha: 1º 100 ouro e 20% da XP do nível, 2º 60 ouro e 12%, 3º 30 ouro e 6%; todos recebem os marcos que faltaram; fora do jogo, recebe ao entrar (`frx_expedicao_premios.json`). Valores em Engajamento (`expMarcoPontos`, `expMarcoMoedas`, `expMarcoXpPct`, `expPodioMinPontos`, `expPodioMoedas1..3`, `expPodioXpPct1..3`, `expPremiosAtivo`).
- **Pré-geração:** com o servidor vazio, o Chunky gera a área atual (se faltar) e depois a próxima. Assim a troca é instantânea. Pausa quando alguém entra (`PreGeracao`).
- **Borda:** a borda do Minecraft da expedição é ajustada para a área; quem passar é trazido de volta. Quem sair do jogo lá dentro e voltar depois da troca aparece no pórtico do mundo principal.

## Regras

- Entrada só pelo **pórtico das Terras Inexploradas** (no mundo principal), para **Rank D da Guilda ou mais**. Volta pelo pórtico da chegada (centro da área) ou `/expedicao sair`.
- **Morrer lá não é morte:** volta ao mundo principal com todos os itens, sem lápide, e fica **30 minutos** sem poder entrar.
- Não funcionam lá: portais de qualquer tipo (Nether, End, Aether, Twilight, mods), colocar waystones, camas e âncoras de renascimento. Ninguém entra por outro caminho além do pórtico. **Sair** é livre: a Pedra de Teleporte e os pergaminhos de waystone levam de volta para casa.
- Baús, construções e bichos deixados lá somem com a área. Terrenos não podem ser comprados lá (só no mundo principal).
- Drops de chefe e loot normais.
- Os pórticos não quebram (nem por explosão), exceto por admin no criativo.

## Comandos

| Comando | Quem | O que faz |
|---|---|---|
| `/expedicao` | todos | Número, data, tamanho, troca e quanto falta |
| `/expedicao sair` | quem está lá | Volta ao mundo principal |
| `/expedicao info` | admin | Tudo acima + centro, pré-geração, pórticos |
| `/expedicao portal` | admin | Constrói o pórtico de entrada onde você está (mundo principal) |
| `/expedicao ir` | admin | Entra mesmo fechada (para testar antes de abrir) |
| `/expedicao abrir` / `fechar` | admin | Liga/desliga a expedição (fechada: sem troca, sem pré-geração, sem entrada) |
| `/expedicao trocar` | admin | Força a troca agora |
| `/expedicao historico` | admin | Últimas 10 expedições |
| `/expedicao masmorra` | admin | Sorteia e põe a masmorra da expedição atual agora (e marca no mapa de quem está lá) |

## Primeira vez

1. `/expedicao ir` no criativo e andar um pouco: confere se a geração está ok (sem queda).
2. `/expedicao portal` no lugar do pórtico de entrada.
3. `/expedicao abrir`.

## Estatísticas e site (3.0.1)

**O que o mod conta** (por conta, só com a expedição aberta e fora do criativo de admin):

| Dado | Como |
|---|---|
| Primeira entrada, última atividade, tempo lá | Relógio, a cada segundo dentro da expedição |
| Área explorada | Chunks (16×16) diferentes visitados; no site em km² (chunk = 256 m²) |
| Estruturas | A cada 5 s, estrutura de mod em que o jogador está dentro (minas, portais em ruínas e tesouro enterrado não contam) |
| Chefes | Chefão morto a até 40 blocos (mesma regra da Coleção: chefes do servidor, marca `forge:bosses` ou 200+ de vida) |
| Tesouros | Baú do Lootr aberto pela primeira vez por aquele jogador |
| Quedas | Mortes (que lá só mandam de volta) |

Fica em `server/FRX-WORLD/frx_expedicao_stats.json` e vai para o painel a cada minuto com gente lá; na troca, a expedição que terminou é fechada no site.

**MVP:** pontuação = chunks × 0,5 + chefes × 40 + estruturas × 15 + tesouros × 5 + minutos × 0,2 (desde 16/12 as quedas não descontam; o peso `mortes` é ignorado). Os pesos ficam na Configuracao `expedicao_pesos` do banco (`{"chunks":0.5,"chefes":40,"estruturas":15,"tesouros":5,"mortes":-10,"minutos":0.2}`); mudar lá muda todos os rankings, inclusive os antigos.

**Site:**
- `/expedicoes`: expedição atual (contagem regressiva pelo relógio do servidor, quem está lá agora, números, ranking), números gerais e histórico.
- `/expedicoes/<número>`: datas, duração, versão, números, destaques (maior explorador, caçador de chefes, estruturas, tesouros) e ranking completo.
- Ficha do jogador: participações, estruturas, chefes, área, vezes MVP e as últimas colocações.
- Nunca mostra posições: nem de jogadores nem das estruturas.

**Preparado para depois:** tipos de expedição (`tipo`, `nome`, `descricao`, `modificadores`, `regras` na tabela `Expedicao`), conquistas de expedição (tabela `Feito`) e mapa da expedição depois que ela termina.

