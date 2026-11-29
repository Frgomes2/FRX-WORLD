# Testes automáticos

Jogadores falsos (sem cliente) que conferem os sistemas do servidor sem precisar de gente online. Código: `testes/Testes.java` (comandos, relatório, X1, XP, economia, classes, mesa, terrenos, raio-X) e `testes/TestesJogo.java` (habilidades, lojas, raças, missões).

## Quando rodam

- **Sozinhos, 2 minutos depois de o servidor ligar:** todos menos o de habilidades. O resultado vai para `<mundo>/frx_testes.json` e aparece no cartão "Testes automáticos" da Visão geral do painel (verde, ou vermelho com a lista do que falhou).
- **Na mão:** `/frx teste tudo` (o mesmo conjunto, grava o arquivo) ou um de cada vez. Comandos em [04-comandos.md](../04-comandos.md).

## O que cada um confere

| Teste | Confere |
|---|---|
| X1 | Para cada kit e para itens próprios, com e sem habilidades: golpe direto e com a mão nos dois sentidos tiram vida; com kit, ataque e armadura iguais para os dois. Com `x1 <a> <b>`, usa cópias de jogadores reais (do arquivo salvo, nunca salvas). Na falha, mostra em que etapa do dano o golpe sumiu |
| XP | Curva (incluindo o nível difícil) e subida exata de nível |
| Economia | Receber, pagar (troco não conta como ganho), recusa, mochila cheia, compra, venda e câmbio na loja e o registro de equilíbrio |
| Classes e escudos | Arma, escudo e Superior Shields acima do rank bloqueados; liberados no X1 com kit e no rank máximo |
| Mesa de Triagem | Categorias, placas, baú comum, com saque, Lootr e Ender, dentro e fora de terreno, Nether, craftar pela mochila; lista os itens sem categoria |
| Terrenos | Estranho não usa nem quebra; o dono pode |
| Raças | Cada raça sozinha e puro-sangue: vida, ataque, armadura, velocidade e XP como o configurado, sem valores absurdos |
| Missões | Catálogo (alvos, recompensas e pré-requisitos existem); uma de caça e uma de coleta do começo ao fim, pagamento certo, itens tirados, sem pagar duas vezes |
| Lojas | Sem desconto e com o desconto máximo: nenhum item mais barato na loja do que o comprador paga, nem receita (craftar ou fundir) que dê lucro com ingredientes comprados |
| Habilidades (só na mão) | Todas as habilidades do catálogo num boneco nível 60 contra um zumbi de teste em X 9500, Z 9500 (pula se houver jogador a menos de 128 blocos): erro = falha; lista as que não se aplicam ali |
| Raio-X | Vida, ataque, armadura, dureza e velocidade de ataque de cada jogador salvo, com e sem equipamento, e cada modificador pelo nome (bônus aplicados só ao entrar no jogo não aparecem) |

## Regras dos bonecos

- `Testes.Boneco` é um `FakePlayer` que leva dano e fere como jogador (o do Forge é invulnerável e não fere), sem a proteção de chegada, com os atributos de arma e armadura aplicados à mão (o jogador de verdade faz isso no tick).
- Nunca vão ao painel (`Progressao.enviarAoPainel` ignora `FakePlayer`) nem ao registro de equilíbrio (`Registro.TESTE` recebe o que geraria).
- O que não dá para testar assim: telas, teclas, movimento e o que só existe no cliente.

## Fenda (`/frx teste fenda`, entra no "tudo")

- Gera 7 fendas (uma por rank, umas azuis e outras vermelhas) com sementes novas, só no cálculo, sem pôr nada no mundo.
- Confere cada uma: todas as câmaras e os baús das chaves alcançáveis passando pelos selos e paredes rachadas; com os selos fechados, não dá para sair da primeira câmara; com as paredes rachadas inteiras, os baús escondidos ficam fechados.
- Mostra o tema, as câmaras, os blocos, os baús e o tempo de cálculo de cada uma, e quantos desafios de cada tipo saíram.
