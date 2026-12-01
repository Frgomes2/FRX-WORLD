# Guerra dos Reinos — o que falta para abrir e o material da 4.0.0

Situação em 01/12/2026, versão 3.0.57. O sistema está no ar, fechado: só admin entra (`/frx reinos abrir` libera para todos).
No dia da abertura a atualização sai como **4.0.0**.

## 1. O que falta para abrir

### Já testado em jogo (pelo Flavio, até a 3.0.50)

- Fundar o reino, construir com a planta, mudar de lugar, demolir, aldeões, coleta, loja de estruturas.
- Menu do reino, aba "Meu reino" no inventário, barra de recursos no topo, NPC Arauto.
- Tropas (Guerreiro e Arqueiro), Cavaleiro montado andando e batendo.
- Invasão de monstros de treino e a automática, muralha e portões, conserto pago do portão, decoração que não bloqueia.
- Cair na batalha e virar espectador até o fim; quebrar blocos durante a luta.

### No ar, mas nunca visto rodando (3.0.51 a 3.0.57)

Os testes automáticos conferem as contas destes itens; o que acontece no mundo ainda não foi visto por ninguém.

1. Entrar e sair do reino com o inventário inteiro (antes o inventário era separado). É o primeiro a testar.
2. Guerra entre reinos: cerco, combate entre soldados dos dois lados, corações das estruturas, placar, saque, escudo.
3. Tropas novas: Druida, Mago, Assassino, Engenheiro.
4. Arsenal: dar armadura e arma aos soldados, com a trava de classe.
5. Modo Comandante e as três ordens.
6. Habilidades de comando: `/reino grito`, `/reino cura`, `/reino guarda`.
7. Pontos de recurso pelo Mapa.
8. Estruturas danificadas e o conserto delas.
9. Rank da Guilda travando a subida do Castelo.
10. Reino adormecido (`/frx reinos adormecer`) e a volta.
11. Tela Admin → Guerra dos Reinos (com o diário das batalhas) e o ranking no site.
12. Construir e mudar estruturas de lugar pela visão de cima, no modo Comandante (4ª tecla abre o menu, 1ª confirma o lugar, 2ª cancela).

Roteiro de teste: `/frx reinos boneco`, `/frx reinos guerra abrir`, atacar o Reino de Treino pelo Mapa. Depois, ler `frx_reinos/batalhas.log`.

### Ainda não existe

- Câmera de Comandante travada em diagonal (código do cliente).
- Sombras do Invocador dentro do reino (hoje não entram).
- Moral das tropas (recuar ao perder muita gente) e limite de tropas de elite.
- Missões de tutorial para os primeiros passos.
- Ajuda do clã na defesa (decidido deixar para depois).

### Decisões que precisam de confirmação antes de abrir

- O rank F fica parado no Castelo 1 (o Castelo 2 pede rank E). Confirmado em 01/12, vale reavaliar com jogadores novos.
- Guerra de teste ligada: o primeiro fim de semana oficial é sem saque. Desligar no painel depois dele.
- Limite de 60 soldados por lado nas batalhas de Castelo alto: conferir o desempenho do servidor.
- Tempo para chegar ao rank S comparado com os cerca de 300 dias do Castelo 15.

### No dia da abertura

1. Rodar `/frx teste reino` e conferir os testes ao ligar.
2. Apagar o Reino de Treino (`/frx reinos apagar Treino`) e decidir o que fazer com o reino de teste do Flavio.
3. Subir a versão para 4.0.0 (mod, notas e README), com a nota e o livro abaixo.
4. `/frx reinos abrir`.
5. Colocar o Arauto dos Reinos nas capitais (`/frx npc aqui arauto`).
6. Mandar o anúncio no grupo.

## 2. Material da 4.0.0 (pronto, ainda não publicado)

### Nota para o site (`painel/src/lib/notas.ts`)

Título: **Guerra dos Reinos**

- Cada jogador agora tem o próprio reino na Terra dos Reinos: fale com o Arauto dos Reinos numa capital ou use /reino.
- Construa e melhore o Castelo, as Casas, a Serraria, a Pedreira, a Fazenda e a Mina. Os aldeões trabalham e a produção continua com você offline.
- O Castelo vai do nível 1 ao 15 e acompanha o seu rank na Guilda: para o Castelo subir, você precisa ter o rank do nível.
- Monte o exército no Quartel: Guerreiro, Arqueiro, Cavaleiro, Druida, Mago, Assassino e Engenheiro. As tropas nascem com equipamento da classe do seu Castelo, e você pode dar armaduras e armas suas a elas.
- Defenda o reino com Muralha e Torres de Arqueiros. De segunda a sexta, saqueadores atacam uma vez por dia.
- No sábado e no domingo tem guerra: ataque outros reinos, destrua os corações das estruturas e leve parte dos recursos. Quanto mais do reino você destruir, maior o saque.
- Dispute os pontos de recurso do mapa: quem conquista recebe a produção a semana toda.
- Você entra no reino com o seu personagem inteiro: itens e habilidades do mundo normal valem lá dentro.
- Ninguém perde o reino nem os itens. Reino novo começa protegido por 3 dias, e quem perde feio ganha escudo.
- O primeiro fim de semana de guerra é de teste: tudo acontece, mas ninguém perde recursos.

### Livro da Biblioteca (`painel/src/lib/livros.ts`, grupo Mundo)

Está na Biblioteca desde a 3.0.58, como prévia, com o aviso "Em breve" na primeira página. O aviso some sozinho quando o sistema for aberto (`/frx reinos abrir`). O texto:

Título: **Guerra dos Reinos** · subtítulo: "O seu reino, o seu exército e a guerra do fim de semana" · ícone: ⚔

**Página 1 — O seu reino**
- Cada conta tem um reino só, na Terra dos Reinos. Para entrar, fale com o Arauto dos Reinos numa capital ou use /reino. Para voltar, /reino sair.
- Você entra com o seu personagem inteiro. Lá dentro não dá para voar, e montarias, pets e invocações não entram.
- Todo reino começa igual: Castelo nível 1, um Armazém, uma Casa, 3 aldeões e 1 construtor.
- O menu do reino (também na aba "Meu reino" do inventário) tem tudo: estruturas, loja, economia, mapa e exército.

**Página 2 — Construir**
- As estruturas vêm da loja do reino. Você compra, recebe a planta e escolhe o lugar. Um construtor ergue.
- Toda obra leva tempo e ocupa um construtor. Dá para ter até 4 (Cabana do Construtor).
- Obras custam madeira e pedra; do nível 2 em diante também comida, e do nível 3 em diante também FRX-Coin.
- Nenhuma estrutura passa do nível do Castelo, e o Castelo só sobe quando as principais estão no nível dele.
- A decoração é livre, com os blocos que você trouxer. Decoração não serve de defesa.

Tabela: Castelo e rank da Guilda

| Castelo | Rank | Equipamento de fábrica das tropas |
|---|---|---|
| 1 a 3 | E | Classe E |
| 4 a 6 | D | Classe D |
| 7 a 9 | C | Classe C |
| 10 a 12 | B | Classe B |
| 13 e 14 | A | Classe A |
| 15 | S | Classe S |

**Página 3 — Aldeões e recursos**
- As Casas dão os aldeões. Você escolhe onde cada um trabalha: Serraria, Pedreira, Fazenda ou Mina.
- A produção se acumula com você offline, por até 8 horas em cada estrutura. Colete para não perder.
- A Mina dá minérios, que viram FRX-Coin no Posto de Venda. Ouro do mundo normal também vira FRX-Coin (até 5 por dia), só de ida.
- Aldeões e soldados comem. Sem comida a produção cai pela metade e a tropa enfraquece.

**Página 4 — Exército**

| Tropa | Quartel | Papel |
|---|---|---|
| Guerreiro | 1 | Linha de frente |
| Arqueiro | 2 | Ataca de longe |
| Cavaleiro | 4 | Montado, rápido e forte |
| Druida | 6 | Cura os aliados |
| Mago | 8 | Dano em área, de longe |
| Assassino | 10 | Rápido e mortal, mas frágil |
| Engenheiro | 12 | Derruba portões e corações |

- O Acampamento define quantas tropas você mantém. Cada vaga custa soldo por dia; sem pagar, a tropa luta mais fraca, mas ninguém vai embora.
- Para equipar um soldado com uma peça sua: segure a armadura ou arma e clique nele. Uma peça por soldado, da classe do seu Castelo ou menor.
- Em batalha, o dono tem três comandos: /reino grito (Castelo 3), /reino cura (Castelo 7) e /reino guarda (Castelo 9).
- No modo Comandante (botão no menu ou /reino comandante) você vê o reino de cima e dá ordens às tropas pelas teclas de habilidade.

**Página 5 — Defesa e invasões**
- A Muralha cerca o reino e tem um portão de cada lado. As Torres de Arqueiros atiram sozinhas.
- De segunda a sexta, a partir do Castelo 3, saqueadores atacam uma vez por dia, alguns minutos depois de você entrar no reino. Vencer dá prestígio; perder custa 10% dos recursos.
- Portão derrubado continua caído até você pagar o conserto.
- Quem cai numa batalha não perde nada: fica assistindo até ela acabar.

**Página 6 — Guerra**
- Sábado e domingo. No Mapa, escolha um reino e ataque. Você e as tropas aparecem no cerco, do lado de fora de um portão.
- Cada estrutura tem um coração. O placar mostra quanto do reino já caiu: Castelo vale 40, as outras estruturas 35, as tropas mortas 15 e o líder derrubado 10.
- Com 50% ou mais, ou com o Coração do Castelo destruído, o atacante vence. O saque é de até 15% dos recursos, proporcional ao placar.
- Atacar reino mais fraco rende menos; mais forte rende mais.
- Estrutura destruída fica danificada até o conserto. Quem perde feio ganha escudo de 12 horas. Atacar derruba o seu próprio escudo.
- Tropa que saiu para atacar não defende a casa. Soldado morto é perdido, dos dois lados.

**Página 7 — Mapa e pontos de recurso**
- O mapa tem 20 lugares de reino e 17 pontos de recurso. O do centro rende FRX-Coin; os outros, madeira, pedra ou comida.
- A disputa de um ponto é no fim de semana, pelo Mapa, e é resolvida na hora: a força das suas tropas contra a guarda.
- Quem conquista deixa metade da tropa de guarnição e recebe a renda a semana toda. Cada reino segura até 3 pontos.
- Reino cujo dono fica 60 dias sem entrar adormece: sai do mapa, fica guardado inteiro e volta quando o dono voltar.

### Anúncio para o grupo

> ⚔️ **GUERRA DOS REINOS ESTÁ NO AR — FRX-WORLD 4.0.0**
>
> A partir de hoje cada um de vocês tem o próprio reino.
>
> 🏰 Fale com o **Arauto dos Reinos** em qualquer capital, ou use `/reino`, e funde o seu.
> 🔨 Construa, melhore o Castelo e ponha os aldeões para trabalhar. A produção continua com você offline.
> 🛡️ Monte o exército e levante a muralha: de segunda a sexta os saqueadores aparecem.
> ⚔️ Sábado e domingo é guerra entre reinos. Destrua os corações do inimigo e leve o saque.
>
> Vocês entram no reino com o personagem de vocês, itens e habilidades. E o Castelo só sobe com o rank da Guilda, então quem upa no mundo normal sai na frente.
>
> Ninguém perde o reino nem os itens, e reino novo começa protegido por 3 dias.
> O primeiro fim de semana de guerra é de **teste**: vale tudo, mas ninguém perde recurso.
>
> O manual completo está na Biblioteca do site. Bom reinado! 👑
