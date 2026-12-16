---
sidebar_position: 6
title: Ferramentas e itens
---

# Ferramentas e itens

SimTale adiciona um conjunto de ferramentas craftáveis. Elas existem para que a vila possa ser compreendida de dentro do jogo, sem a necessidade de digitar comandos de debug.

## O que elas fazem

| Item | Apontar para | O que acontece |
|---|---|---|
| <img src="/img/PregnancyTest.png" width="24" align="absmiddle"/> Teste de Gravidez (Pregnancy Test) | uma aldeã ou jogadora | Diz se ela está esperando um bebê e de quanto tempo |
| <img src="/img/HouseBlueprint.png" width="24" align="absmiddle"/> Projeto de Casa (House Blueprint) | uma cama | Informa se o cômodo conta como uma casa e mostra seus contornos |
| <img src="/img/InnkeepersLedger.png" width="24" align="absmiddle"/> Livro do Estalajadeiro (Innkeeper's Ledger) | qualquer coisa | Lista todas as camas registradas e quem dorme nelas. (Os textos sagrados!) |
| <img src="/img/QuartermastersGlass.png" width="24" align="absmiddle"/> Lupa do Intendente (Quartermaster's Glass) | qualquer coisa | Lista todos os baús da vila e o que há dentro deles. (Enhance... Enhance... Enhance) |
| <img src="/img/InspectorsJournal.png" width="24" align="absmiddle"/> Diário do Inspetor (Inspector's Journal) | um morador | Mostra suas necessidades, humor, trabalho e o que está fazendo agora |
| <img src="/img/ImmigrationContract.png" width="32" align="absmiddle"/> Contrato de Imigração (Immigration Contract) | qualquer coisa | Convida um novo residente para se estabelecer na vila |
| <img src="/img/TownBell.png" width="32" align="absmiddle"/> Sino da Cidade (Town Bell) | qualquer coisa | Toca o toque de recolher (3 usos) e manda os moradores em até 50 blocos para casa dormir |
| <img src="/img/WeddingRing.png" width="32" align="absmiddle"/> Aliança de Casamento (Wedding Ring) | um morador | Pede em casamento (requer 80 Romance, 70 Amizade) |
| <img src="/img/Baby.png" width="32" align="absmiddle"/> Bebê (Baby) | nada | Um bebê carregado no inventário que eventualmente nascerá como um NPC criança |
| <img src="/img/BirthdayCake.png" width="32" align="absmiddle"/> Bolo de Aniversário (Birthday Cake) | um morador próximo | Comemora com o morador, enche fome e diversão, aumenta afinidade e coloca o humor em EXCITED |
| <img src="/img/SimTale_Bathtub.png" width="32" align="absmiddle"/> Banheira SimTale | colocada como mobília | Banheira funcional: NPCs sentam nela para tomar banho e recuperar Higiene; jogadores também podem usar a interação de assento |

## Banheira SimTale

Faça a banheira na **Bancada de Mobília** (Furniture Bench), na categoria `Furniture_Misc`: **8 Tábuas de Madeira Macia, 4 Barras de Cobre e 2 Barras de Ferro**. Coloque-a no mundo; NPCs com pouca Higiene podem procurá-la e sentar nela para tomar banho. O bloco também oferece interação de assento para jogadores.

## Sino da Cidade (Town Bell)

O sino de mão chama os moradores que estão a até 50 blocos para casa e manda que durmam imediatamente.
Um sino recém-criado tem **3 usos**. O chat avisa quantos restam a cada toque; no terceiro, ele quebra.

## Aliança de Casamento (Wedding Ring)

<div align="center">
  <img src="/img/WeddingRing.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

A Aliança de Casamento é usada para pedir um morador em casamento. Para que o pedido seja aceito, você precisa ter um relacionamento muito bom com o aldeão (pelo menos 80 de Romance e 70 de Amizade). Se aceitarem, vocês se casam! Caso recusem, continue melhorando a relação de vocês antes de tentar de novo.

## Bebê (Baby)

<div align="center">
  <img src="/img/Baby.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

O Bebê é um item único que representa um recém-nascido. Ele não pode ser craftado. Quando uma moradora dá à luz, um Bebê é gerado no inventário. Após algum tempo, o item do Bebê "cresce" naturalmente e se transforma em um novo NPC criança no mundo!

## Bolo de Aniversário (Birthday Cake)

<div align="center">
  <img src="/img/BirthdayCake.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

Um bolo festivo feito na Bancada de Culinária. Use-o perto de um morador para celebrar: ele enche fome e diversão, aumenta amizade/afinidade, gera partículas e coloca o humor em EXCITED.

## Moedas e o mercador viajante

<div align="center">
  <img src="/img/SimTale_Coin_Copper.png" width="96" style={{imageRendering: 'pixelated', margin: '0 8px'}} />
  <img src="/img/SimTale_Coin_Thorium.png" width="96" style={{imageRendering: 'pixelated', margin: '0 8px'}} />
  <img src="/img/SimTale_Coin_Gold.png" width="96" style={{imageRendering: 'pixelated', margin: '0 8px'}} />
  <img src="/img/SimTale_PiggyBank.png" width="96" style={{imageRendering: 'pixelated', margin: '0 8px'}} />
</div>

O SimTale usa uma moeda de três níveis. Todos os preços na tela do mercador são mostrados em **cobre**, e as moedas maiores valem uma quantidade fixa de moedas de cobre:

| Moeda | Valor |
|---|---|
| <img src="/img/SimTale_Coin_Copper.png" width="24" align="absmiddle"/> Moeda de Cobre (`SimTale_Coin`) | 1 cobre |
| <img src="/img/SimTale_Coin_Thorium.png" width="24" align="absmiddle"/> Moeda de Tório (`SimTale_Coin_Thorium`) | 100 cobre |
| <img src="/img/SimTale_Coin_Gold.png" width="24" align="absmiddle"/> Moeda de Ouro (`SimTale_Coin_Gold`) | 10.000 cobre |

### Conversão de barras

Barras de metal podem ser transformadas em moedas na Bancada de Trabalho:

- 1 Barra de Cobre → 100 Moedas de Cobre
- 1 Barra de Tório → 100 Moedas de Tório
- 1 Barra de Ouro → 10 Moedas de Ouro

As conversões inversas também estão disponíveis na Bancada de Trabalho, sem perda:

- 100 Moedas de Cobre → 1 Barra de Cobre
- 100 Moedas de Tório → 1 Barra de Tório
- 10 Moedas de Ouro → 1 Barra de Ouro

As próprias moedas podem ser trocadas para cima:

- 100 Moedas de Cobre → 1 Moeda de Tório
- 100 Moedas de Tório → 1 Moeda de Ouro

### Recuperando ouro de blocos decorativos

O ouro não precisa continuar apenas decorativo. As peças de construção de tijolo de ouro podem ser
desmontadas na Bancada de Trabalho:

- 1 `Rock_Gold_Brick` ou variante de tijolo de ouro → 1 Barra de Ouro (`Ingredient_Bar_Gold`)

Isso inclui paredes, vigas, pilares, telhados, escadas, peças lisas, ornamentadas e meios-blocos.

O mercador dá troco automaticamente. Se uma compra custa 16 cobre e você paga com uma Moeda de Tório, os 84 cobre restantes voltam em moedas menores.

### Porquinho

<div align="center">
  <img src="/img/SimTale_PiggyBank.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

O <img src="/img/SimTale_PiggyBank.png" width="24" align="absmiddle"/> **Porquinho** é um móvel colocável. Coloque-o no mundo e interaja com ele para depositar todas as moedas do inventário, ou sacar 100, 1.000 ou tudo.

O saldo fica salvo por jogador e por mundo. Quando você abre o mercador e não tem moedas suficientes no inventário, ele desconta a diferença direto do Porquinho — sem precisar sacar antes. Se uma venda encher o inventário, o pagamento vai para as economias em vez de sumir.

### Mercador viajante

O mercador visita a vila por cerca de **30 minutos** e depois vai embora. As visitas são aleatórias e exigem pelo menos três moradores. Ele chega em chão já usado pelos moradores e nunca aparece colado no jogador.

Cada visita sorteia:

- nome, gênero e aparência diferentes;
- uma especialidade: mercadorias gerais, mantimentos, minérios, remédios, curiosidades ou sementes;
- cinco ofertas sorteadas de um catálogo de cerca de 400 itens, com pelo menos um item premium quando a especialidade tem um;
- um estoque que fica fixo durante aquela visita.

Interagir com o mercador abre a tela de comércio diretamente — sem ficha de morador, sem painel de necessidades e sem ações de conversa. Na tela de comércio você pode comprar do estoque ou vender itens de volta; vender repõe o estoque do mercador e paga em moedas. O estoque, a identidade da visita e o tempo restante são salvos com Caskara, então reiniciar o mundo não duplica o mercador nem reseta o que já foi vendido.

Administradores podem forçar uma visita de teste com:

```text
/simtale merchant
```

## Receitas de Criação (Crafting)

As ferramentas e os itens com receita podem ser craftados em suas respectivas bancadas. O Baby é gerado pelo nascimento e não é craftável:

| Item | Bancada | Ingredientes |
|---|---|---|
| **Teste de Gravidez** | <img src="/img/Bench_Alchemy.png" width="24" align="absmiddle"/> Bancada de Alquimia (Alchemybench) | 1x <img src="/img/Plant_Flower_Common_White.png" width="24" align="absmiddle"/> Flor Branca (White Flower), 1x <img src="/img/Wood_Softwood_Planks.png" width="24" align="absmiddle"/> Tábuas de Madeira Macia (Softwood Planks), 1x <img src="/img/Ingredient_Life_Essence_Cauliflower.png" width="24" align="absmiddle"/> Couve-flor (Cauliflower) |
| **Projeto de Casa** | Inventário (Fieldcraft) | 2x <img src="/img/Deco_Scroll.png" width="24" align="absmiddle"/> Pergaminho Antigo (Old Scroll), 1x <img src="/img/Deco_Inkwell.png" width="24" align="absmiddle"/> Tinteiro (Inkwell) |
| **Livro do Estalajadeiro** | Inventário (Fieldcraft) | 1x <img src="/img/Deco_Scrap_Book_Pile_Small.png" width="24" align="absmiddle"/> Pilha de Livros Pequena (Small Book Pile), 1x <img src="/img/Wood_Softwood_Planks.png" width="24" align="absmiddle"/> Tábuas de Madeira Macia (Softwood Planks), 1x <img src="/img/Ingredient_Leather_Light.png" width="24" align="absmiddle"/> Couro Leve (Light Leather) |
| **Lupa do Intendente** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Bancada de Trabalho (Workbench) | 1x <img src="/img/Rock_Crystal_White.png" width="24" align="absmiddle"/> Cristal Branco (White Crystal), 1x <img src="/img/Ingredient_Copper_Bar.png" width="24" align="absmiddle"/> Barra de Cobre (Copper Bar) |
| **Diário do Inspetor** | Inventário (Fieldcraft) | 1x <img src="/img/Deco_Scrap_Book_Pile_Small.png" width="24" align="absmiddle"/> Pilha de Livros Pequena (Small Book Pile), 1x <img src="/img/Deco_Inkwell.png" width="24" align="absmiddle"/> Tinteiro (Inkwell) |
| **Contrato de Imigração** | Inventário (Fieldcraft) | 1x <img src="/img/Deco_Scroll.png" width="24" align="absmiddle"/> Pergaminho Antigo (Old Scroll), 1x <img src="/img/Deco_Inkwell.png" width="24" align="absmiddle"/> Tinteiro (Inkwell), 1x <img src="/img/Ingredient_Leather_Light.png" width="24" align="absmiddle"/> Couro Leve (Light Leather) |
| **Sino da Cidade** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Bancada de Trabalho (Workbench) | 3x <img src="/img/Ingredient_Bar_Gold.png" width="24" align="absmiddle"/> Barras de Ouro (Gold Bar), 2x <img src="/img/Wood_Softwood_Planks.png" width="24" align="absmiddle"/> Tábuas de Madeira Macia (Softwood Planks) |
| **100 Moedas de Cobre** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Bancada de Trabalho | 1x <img src="/img/Ingredient_Copper_Bar.png" width="24" align="absmiddle"/> Barra de Cobre |
| **100 Moedas de Tório** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Bancada de Trabalho | 1x <img src="/img/Ingredient_Bar_Thorium.png" width="24" align="absmiddle"/> Barra de Tório |
| **10 Moedas de Ouro** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Bancada de Trabalho | 1x <img src="/img/Ingredient_Bar_Gold.png" width="24" align="absmiddle"/> Barra de Ouro |
| **1 Moeda de Tório** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Bancada de Trabalho | 100x <img src="/img/SimTale_Coin_Copper.png" width="24" align="absmiddle"/> Moedas de Cobre |
| **1 Moeda de Ouro** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Bancada de Trabalho | 100x <img src="/img/SimTale_Coin_Thorium.png" width="24" align="absmiddle"/> Moedas de Tório |
| **Porquinho** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Bancada de Trabalho | 4x <img src="/img/Wood_Softwood_Planks.png" width="24" align="absmiddle"/> Tábuas de Madeira Macia, 2x <img src="/img/Ingredient_Copper_Bar.png" width="24" align="absmiddle"/> Barras de Cobre, 1.000x <img src="/img/SimTale_Coin_Gold.png" width="24" align="absmiddle"/> Moedas de Ouro, 25x <img src="/img/Ingredient_Bar_Gold.png" width="24" align="absmiddle"/> Barras de Ouro |
| **Bolo de Aniversário** | Bancada de Culinária (Cookingbench) | 1x <img src="/img/Food_Pie_Apple.png" width="24" align="absmiddle"/> Torta de Maçã, 1x <img src="/img/Build_Lightsource_Orange.png" width="24" align="absmiddle"/> Fonte de Luz / Vela Laranja |

### Ícones dos Itens

![Teste de Gravidez](/img/PregnancyTest.png) ![Projeto de Casa](/img/HouseBlueprint.png) ![Livro do Estalajadeiro](/img/InnkeepersLedger.png) ![Lupa do Intendente](/img/QuartermastersGlass.png) ![Diário do Inspetor](/img/InspectorsJournal.png) ![Contrato de Imigração](/img/ImmigrationContract.png) ![Sino da Cidade](/img/TownBell.png) ![Aliança de Casamento](/img/WeddingRing.png) ![Bebê](/img/Baby.png) ![Bolo de Aniversário](/img/BirthdayCake.png) ![Banheira SimTale](/img/SimTale_Bathtub.png) ![Moeda de Cobre](/img/SimTale_Coin_Copper.png) ![Moeda de Tório](/img/SimTale_Coin_Thorium.png) ![Moeda de Ouro](/img/SimTale_Coin_Gold.png) ![Porquinho](/img/SimTale_PiggyBank.png)

## Projeto de Casa (House Blueprint)

<div align="center">
  <img src="/img/HouseBlueprint.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

Clique com o botão direito em uma **cama registrada** — a cama é o que faz um cômodo ser uma casa, então em qualquer outro lugar a ferramenta não tem como saber de qual cômodo você está falando.

Você recebe um veredito (válida, ou a lista do que está faltando), um resumo do tamanho interior, portas e baús, e o chão do cômodo se ilumina por cerca de doze segundos: verde se a casa for válida, vermelho se não for. O contorno é apenas no chão — preencher todo o interior substituiria o cômodo por um bloco colorido gigante e esconderia o que você está tentando ver.

:::note Ele de propósito não registra nada
Uma ferramenta de verificação não deve alterar o que ela verifica. Se o projeto registrasse a casa, você criaria residências por acidente enquanto as inspeciona. Casas continuam sendo criadas quando um NPC reivindica a cama.
:::

A única coisa que ele faz com perfeição: ele sabe exatamente a qual cama você se refere. Checar apenas por proximidade deixa de ser bom o suficiente no momento em que duas casas dividem uma parede.

## Ferramentas de consulta

<div align="center">
  <img src="/img/InnkeepersLedger.png" width="128" style={{imageRendering: 'pixelated', margin: '0 10px'}} />
  <img src="/img/QuartermastersGlass.png" width="128" style={{imageRendering: 'pixelated', margin: '0 10px'}} />
  <img src="/img/InspectorsJournal.png" width="128" style={{imageRendering: 'pixelated', margin: '0 10px'}} />
</div>

O Livro (Ledger), a Lupa (Glass) e o Diário (Journal) são três ferramentas de consulta apenas de leitura dos dados que o mod já guarda. Os dois primeiros abrem as telas de visão geral de camas e baús.

:::warning Por que não há botão de Teleporte neles
Os registros de camas e baús contêm cada entrada existente no mundo. Um item craftável com um botão de teleporte ao lado de cada entrada não seria uma ferramenta de vila, seria a viagem rápida mais quebrada do jogo. O mesmo raciocínio, embora menos dramático, vale para os botões de Desvincular e Remover: esses itens são lentes, nunca alavancas.
:::

O Diário não faz simplesmente um despejo de estado interno de debug. Um dump bruto mostraria o estado do papel (role state), slots de animação, flags de movimento e tempos de recarga de busca — o que você quer ver quando a IA está com problemas, mas que é puro ruído quando você só quer saber se alguém está com fome. O Diário relata as cinco necessidades, humor, trabalho, onde ela mora e o que está fazendo em palavras claras, em vez do nome interno da tarefa.
