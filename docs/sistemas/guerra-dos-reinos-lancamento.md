# Guerra dos Reinos — o que falta para abrir e o material da 4.0.0

Situação em 02/12/2026, versão 3.0.64. O sistema está no ar, fechado: só admin entra (`/frx reinos abrir` libera para todos).
No dia da abertura a atualização sai como **4.0.0**.

## 1. O que falta para abrir

### Bloqueia a abertura

1. **Empate na muralha (achado no diário de 02/12): causa achada, correção na 3.0.66, falta ver em jogo.** Na invasão do dia das 22:02, 4 saqueadores e 5 defensores ficaram parados do lado de fora do portão leste por quase 10 minutos. Estavam a mais de 128 blocos do jogador, fora da distância de simulação do servidor: ali nada anda nem luta, e o cliente nem mostra. Agora a área do reino fica ativa durante a batalha.
2. **Reino de teste do Flavio.** O HollywooD tem Castelo 12 e cerca de 180 mil de cada recurso, conseguidos com comandos de admin. Num mapa com outros jogadores isso vira vantagem injusta. Decidir: apagar, zerar recursos ou mover para fora do mapa.
3. **Teste com outro jogador.** Ser atacado, conserto de estrutura danificada, disputa de ponto com dono, saque e escudo só acontecem com dois reinos de verdade. Fazer num fim de semana, com "Guerra de teste" ligada.

### Já testado em jogo

Até a 3.0.50:
- Fundar o reino, construir com a planta, mudar de lugar, demolir, aldeões, coleta, loja de estruturas.
- Aba "Meu reino" no inventário, barra de recursos, NPC Arauto.
- Invasão de treino e a automática, muralha e portões, conserto pago do portão, decoração que não bloqueia.
- Cair na batalha e virar espectador até o fim.

Na noite de 01/12 e em 02/12 (diário das batalhas e relato do Flavio):
- Entrar e sair com o inventário inteiro (nenhum problema relatado).
- As 7 tropas treinadas e defendendo: Guerreiro, Arqueiro, Cavaleiro, Druida, Mago, Assassino e Engenheiro.
- Guerra contra o Reino de Treino: portão levando dano, soldados dos dois lados lutando, placar e fim da batalha com resultado.
- Invasão do dia com exército em casa, vencida pela defesa.
- Menu do reino novo, em todas as abas (aprovado em 02/12).

### No ar, mas nunca visto rodando

Os testes automáticos (157) conferem as contas; o que acontece no mundo ainda não foi visto.

| Item | Versão |
|---|---|
| Ataque com posicionamento: chegar voando, soltar grupos com as teclas, tropa da reserva volta inteira | 3.0.59 |
| Vigias no topo da Torre de Arqueiros: escada, arco, armadura, flechas com efeito | 3.0.59 |
| Coração do Castelo com teto de dano (pelo menos 1 minuto para cair) | 3.0.59 |
| Invocações do jogador dentro do reino | 3.0.59 |
| Dono atravessa o portão fechado; ordem "seguir" leva as tropas junto | 3.0.61 e 3.0.62 |
| Invasão do dia proporcional ao exército | 3.0.62 |
| Teclas de ordem em Controles (Grito, Cura, Guarda, reunir, defender, atacar, seguir) | 3.0.59 e 3.0.62 |
| Arsenal: dar armadura e arma aos soldados, com a trava de classe | 3.0.51 |
| Modo Comandante: ordens e construir pela visão de cima | 3.0.53 e 3.0.57 |
| Pontos de recurso pelo Mapa | 3.0.53 |
| Rank da Guilda travando o Castelo | 3.0.51 |
| Reino adormecido e a volta | 3.0.53 |
| Painel: Admin → Guerra dos Reinos (diário) e o ranking no site | 3.0.56 |

Roteiro: checklist da rodada 2, no projeto.

### Ainda não existe (pode ficar para depois da abertura)

- Câmera do Comandante travada em diagonal.
- Moral das tropas (recuar ao perder muita gente) e limite de tropas de elite.
- Missões de tutorial para os primeiros passos.
- Ajuda do clã na defesa.
- Pets e criaturas de cajado dentro do reino (hoje não entram; só as invocações de habilidade).

### Decisões para confirmar antes de abrir

- Rank F parado no Castelo 1 (o Castelo 2 pede rank E). Confirmado em 01/12; reavaliar com jogadores novos.
- Primeiro fim de semana oficial com "Guerra de teste" ligada (sem saque). Desligar no painel depois dele.
- Limite de 60 soldados por lado nas batalhas de Castelo alto: conferir o desempenho do servidor.
- Tempo até o rank S comparado com os cerca de 300 dias até o Castelo 15.
- Flechas entregues aos vigias são gastas também no treino de defesa.
- 45 segundos para posicionar as tropas no ataque.
- Invasão do dia: a força do Castelo é o teto, e cada 6 vagas de tropa liberam um ponto.

### No dia da abertura

1. Conferir os testes automáticos ao ligar (`/frx teste reino`).
2. Apagar o Reino de Treino (`/frx reinos apagar Treino`) e resolver o reino de teste do Flavio (item 2 acima).
3. Conferir Admin → Guerra dos Reinos: "Guerra de teste" ligada e janela de guerra em "Sábado e domingo".
4. Subir a versão para 4.0.0 (mod, notas e README), com a nota abaixo.
5. `/frx reinos abrir`. O aviso "Em breve" do livro some sozinho.
6. Colocar o Arauto dos Reinos nas capitais (`/frx npc aqui arauto`). Hoje não há nenhum colocado.
7. Mandar o anúncio no grupo.

## 2. Material da 4.0.0 (pronto, ainda não publicado)

### Nota para o site (`painel/src/lib/notas.ts`)

Título: **Guerra dos Reinos**

- Cada jogador agora tem o próprio reino na Terra dos Reinos: fale com o Arauto dos Reinos numa capital ou use /reino.
- Construa e melhore o Castelo, as Casas, a Serraria, a Pedreira, a Fazenda e a Mina. Os aldeões trabalham e a produção continua com você offline.
- O Castelo vai do nível 1 ao 15 e acompanha o seu rank na Guilda: para o Castelo subir, você precisa ter o rank do nível.
- Monte o exército no Quartel: Guerreiro, Arqueiro, Cavaleiro, Druida, Mago, Assassino e Engenheiro. As tropas nascem com equipamento da classe do seu Castelo, e você pode dar armaduras e armas suas a elas.
- Defenda o reino com Muralha e Torres de Arqueiros. Os vigias no topo das torres usam o arco, a armadura e as flechas que você entregar.
- De segunda a sexta, saqueadores atacam uma vez por dia, com força proporcional ao seu exército.
- No sábado e no domingo tem guerra: você chega voando ao reino inimigo, escolhe de onde cada grupo de tropas parte, destrói os corações das estruturas e leva parte dos recursos. Tropa que você não soltar volta inteira.
- Dê ordens às tropas por teclas próprias (Controles → FRX-WORLD) ou pelo modo Comandante, que mostra o reino de cima.
- Dispute os pontos de recurso do mapa: quem conquista recebe a produção a semana toda.
- Você entra no reino com o seu personagem inteiro: itens, habilidades e invocações valem lá dentro.
- Ninguém perde o reino nem os itens. Reino novo começa protegido por 3 dias, e quem perde feio ganha escudo.
- O primeiro fim de semana de guerra é de teste: tudo acontece, mas ninguém perde recursos.

### Livro da Biblioteca

Está na Biblioteca desde a 3.0.58, como prévia, com o aviso "Em breve" na primeira página. O texto fica em `painel/src/lib/livros.ts` (livro "Guerra dos Reinos", grupo Mundo) e é a referência: ele é atualizado a cada mudança de regra. Em 02/12 ele já fala do ataque com posicionamento, dos vigias, do portão em batalha, da ordem de seguir e da invasão do dia proporcional ao exército.

### Anúncio para o grupo

> ⚔️ **GUERRA DOS REINOS ESTÁ NO AR — FRX-WORLD 4.0.0**
>
> A partir de hoje cada um de vocês tem o próprio reino.
>
> 🏰 Fale com o **Arauto dos Reinos** em qualquer capital, ou use `/reino`, e funde o seu.
> 🔨 Construa, melhore o Castelo e ponha os aldeões para trabalhar. A produção continua com você offline.
> 🛡️ Monte o exército, levante a muralha e arme os vigias das torres: de segunda a sexta os saqueadores aparecem.
> ⚔️ Sábado e domingo é guerra entre reinos. Chegue voando, posicione as tropas, destrua os corações do inimigo e leve o saque.
>
> Vocês entram no reino com o personagem de vocês: itens, habilidades e invocações. E o Castelo só sobe com o rank da Guilda, então quem upa no mundo normal sai na frente.
>
> Ninguém perde o reino nem os itens, e reino novo começa protegido por 3 dias.
> O primeiro fim de semana de guerra é de **teste**: vale tudo, mas ninguém perde recurso.
>
> O manual completo está na Biblioteca do site. Bom reinado! 👑
