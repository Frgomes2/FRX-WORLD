# Mesa de Triagem

Bloco `frxworld:mesa_triagem` que guarda itens nos baús certos, mostra tudo o que há nos baús em volta, deixa pegar e craftar com o que está guardado.

Código: `blocos/Triagem.java` (categorias, baús, guardar), `blocos/MesaTela.java` (dados da tela, pegar, depositar), `blocos/MenuMesa.java` (menu com o inventário), `blocos/MesaCraft.java` (craftar), `blocos/BlocoTriagem.java` (bloco e modo automático), `blocos/TriagemEventos.java` (botão nos baús, colocação), `cliente/TelaMesa.java` e `cliente/ClienteTriagem.java`.

## Onde funciona

- Receita: funil em cima, mesa de trabalho no meio, baú embaixo e 4 tábuas nas laterais.
- Só pode ser posta e só funciona **dentro de um terreno comprado** (de qualquer dono, com permissão de construir), no mundo normal.
- **Acesso:** a mesma regra dos baús do terreno. Quem não pode abrir baú ali não abre a mesa; a tela fecha se o acesso cair ou se o jogador se afastar mais de 10 blocos.
- **Baús do alcance:** até 48 blocos para cada lado, 8 abaixo e 16 acima, até 400 baús, só dentro de terrenos e só os que o jogador pode usar. Contam baús, barris e armazéns do Sophisticated Storage. Ficam de fora: baús do Lootr (um por jogador), baús de estrutura nunca abertos (o tesouro não é gerado) e baús do Ender.
- **Botão Triagem** no alto dos baús e barris comuns (nas duas metades do baú duplo): com pelo menos um baú marcado no alcance, a mesa usa só os marcados.

## O que cada baú guarda

Na ordem em que a mesa decide:

1. **Placa** colada no baú: uma ou mais categorias ("Livros e Poções"). Quando um nome está dentro de outro maior, vale o maior ("Armadura de cavalo" é Montaria, não Armaduras).
2. **Moldura** com um item: item de pilha, ou item sem categoria própria = baú só daquele item; item de unidade com categoria = baú da categoria.
3. **Classificado pela mesa:** baú vazio que virou continuação de outro que encheu (`frx_triagem_item` ou `frx_triagem_cat` nos dados do baú), ou o baú de outros itens (`frx_triagem_outros`, vale como Diversos).
4. **Pelo conteúdo:** só um tipo de item = baú daquele item; 60% ou mais de uma categoria = baú da categoria.

Categorias de placa: Espadas, Machados, Picaretas, Pás, Enxadas, Arcos (e bestas), Flechas, Escudos, Lanças e tridentes, Outras armas, Capacetes, Peitorais, Calças, Botas, Anéis, Acessórios, Minérios, Lingotes, Gemas (ou Diamantes), Comida, Poções, Livros, Restos de monstros, Plantas, Montaria, Madeira, Pedras, Blocos; grupos **Armas**, **Ferramentas**, **Armaduras**; e **Diversos**.

Itens de mod que não herdam das classes do jogo são reconhecidos pelo que fazem: escudo (bloqueia), armadura (espaço do corpo), espada, picareta, machado, pá e enxada (ações de ferramenta), arma de unidade com dano de ataque (Outras armas). Tomos e livros de mods vão para Livros. `/frx teste mesa` lista quantos itens do jogo caem em cada categoria e os de unidade que ainda ficam sem categoria.

## Para onde vai cada item ao guardar

1. Baú daquele item.
2. Baú da categoria.
3. Os certos encheram: o baú vazio e sem placa mais perto da mesa vira mais um igual (mesmo item ou mesmas categorias).
4. Baú que já tem o mesmo item.
5. Diversos.
6. Sem baú certo nem Diversos: o baú vazio mais perto vira o **baú de outros itens**.

O que não couber volta para onde estava. Moedas, mochilas e caixas de shulker nunca são guardadas. Nada duplica: o item sai da origem antes e o que sobra volta.

## Tela

- **Cabeçalho:** baús ao alcance, itens guardados, espaços livres (casas vazias) e barra de ocupação (verde até 70%, amarela até 90%, vermelha acima), com dica.
- **Baús:** busca, abas com ícone (Tudo, Armas, Armaduras, Ferramentas, Minérios, Comida, Poções e livros, Blocos, Outros) e a grade com tudo que há nos baús (4 linhas, roda do mouse rola). Clique pega uma pilha; Shift+clique pega tudo que couber; a dica mostra em quais baús está.
- **Guardar nos baús:** **Inventário** (tudo menos a barra rápida), **Mochila** (a que o jogador usa: Traveler's Backpack ou Sophisticated Backpacks nas costas, no peito ou na mão) e **Mochila da mesa** (a mochila ou baú em cima da mesa).
- **Inventário embaixo**, como num baú: soltar um item no espaço "Arraste para cá", ou Shift+clique nele, guarda na hora no baú certo.
- **Craftar:** receitas de mesa de trabalho do jogo e dos mods com o que há nos baús e na mochila; mostra o que tem e o que falta; 1, 8 ou o máximo. Ingrediente que falta e tem receita: clique nele para craftar ele primeiro.
- Shift+clique na mesa (sem abrir a tela) guarda o inventário direto.

## Automático

Mochila (ou baú) em cima da mesa: tudo que entra nela vai para os baús em 1 ou 2 segundos, sem abrir nada, com os baús que o **dono do terreno da mesa** pode usar. A mesa olha de novo a cada 1 s com itens, 2 s sem bloco em cima e 10 s se nada coube. Mesa colocada antes da 3.0.28 começa quando o bloco de cima muda.
