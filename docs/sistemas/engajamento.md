# Volta, evento da semana e desafios de grupo

Sistemas para trazer de volta quem sumiu e juntar os jogadores no mesmo horário. Todos os números ficam no painel em **Admin → Volta e eventos** (seção `engajamento` da configuração); o servidor lê na hora de usar, sem reiniciar.

## Volta de quem sumiu (`eventos/Volta.java`)

- Quem fica `voltaDias` dias ou mais sem entrar (padrão 7) recebe o presente 4 s depois de entrar.
- O presente conta as semanas fora, de 1 a 4: `voltaXpPct`% da XP do nível atual por semana (padrão 50), `voltaMoedasNivel` cobre por nível por semana (padrão 30), 16 bifes e 2 maçãs douradas por semana.
- **Bênção do Retorno:** `voltaBencaoPct`% de XP a mais (padrão 50) por `voltaBencaoMin` minutos (padrão 60; 0 desliga). Entra em `Progressao.ganharXp`.
- O servidor anuncia no chat que o jogador voltou.
- **Novidades:** quem entra com uma versão vista mais velha que a atual recebe até 6 itens das notas do site desde aquela versão (sem os de sistemas em testes fechados) e o link para `/novidades`. As notas vêm do painel em `GET /api/servidor/notas?desde=<versão>`.
- Estado em `<mundo>/frx_volta.json`: por conta, a última saída, a última versão vista e o fim da bênção. Sem registro, a última saída é a data do arquivo do jogador em `playerdata`.

## Evento da semana (`eventos/EventoSemanal.java`)

- Horários em `eventoHorarios` (`DIA HH:MM`, horário de Brasília, vários separados por vírgula; padrão `SAB 20:00`, junto com o Chefe mundial), duração em `eventoDuracaoMin` (padrão 120).
- O tema gira por semana na ordem de `eventoTemas` (padrão `xp,saque,portais`):

| Tema | Efeito |
|---|---|
| `xp` — XP em dobro | Toda XP ganha ×2 (`Progressao.ganharXp`) |
| `saque` — Saque em dobro | Itens dos monstros mortos por jogador ×2; equipamento não duplica; não soma com a Lua de Sangue no mundo normal |
| `portais` — Noite dos Portais | Tentativas de portal de rank a cada um terço do intervalo, com 100% de chance |

- Avisos 60 e 10 min antes, no começo e no fim. Quem entra com o evento no ar, ou a menos de 24 h dele, é avisado.
- `/evento` mostra o evento, a abertura marcada da Guerra dos Reinos e a Bênção do Retorno do jogador.

## Desafios de grupo do dia (`missoes/DesafiosGrupo.java`)

- Renovados à meia-noite de Brasília. Estado em `<mundo>/frx_desafios_grupo.json`.
- **Caçada em grupo:** `grupoMonstros` monstros (padrão 150) mortos por um jogador com outro jogador vivo, fora do modo espectador, na mesma dimensão e a até 48 blocos. Todos os que estão perto ganham o ponto. Não precisa ser do mesmo clã.
- **Portal em grupo:** `grupoPortais` portais de rank (padrão 1) vencidos com 2 ou mais pessoas (`Portais.aoVencerDungeon`).
- Cada desafio paga uma vez por dia, a cada jogador: `grupoXpPct`% da XP do nível (padrão 100) e `grupoMoedasNivel` cobre por nível (padrão 40).
- `/desafios` mostra o progresso.

## Abertura marcada da Guerra dos Reinos (`guerra/AberturaReinos.java`)

- `reinosAbertura` no formato `AAAA-MM-DD HH:MM` (vazio = sem data).
- Antes da hora: contagem no chat ao entrar e avisos a 24 h, 6 h, 1 h, 10 min e 1 min.
- Na hora, com `reinosAbrirSozinho` ligado, abre para todos (o mesmo que `/frx reinos abrir`), com título na tela, som e aviso do Sistema. Desligado, só avisa os admins online.
- Abre uma vez por data (anotada em `frx_reinos/abertura-feita.txt`) e só nas 12 h seguintes à hora marcada.
- O site mostra a data na faixa de agenda da página inicial.
