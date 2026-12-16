---
sidebar_position: 2
title: Camas e moradores
---

# Camas e moradores

## <img className="wiki-ui-icon" src="/img/ui-icons/bed.svg" alt="" aria-hidden="true" /> Reivindicar uma cama

Um NPC sem cama procura uma cama vazia por perto. Quando encontra uma, ele vai até lá, reivindica a cama, e
a partir de então aquela casa passa a ser o seu lar.

A reivindicação é exclusiva: uma cama, um morador. Casais são a exceção — eles dividem a mesma casa.

## Camas ocupam seis blocos

Uma cama não é um único bloco. Ela ocupa **seis**, e apenas um deles é a âncora (anchor).

Isso importa por um motivo que você pode notar no jogo: a pose de dormir é calculada a partir da âncora. Quando
o mod montava um NPC em um dos outros cinco blocos, a pessoa dormia torta, flutuando ao lado da
cama, ou atravessada nela como uma cruz.

Hoje, o mod resolve qualquer um dos seis blocos de volta para a âncora antes de colocar alguém na cama.

## Quem está dormindo onde

Use o **Livro do Estalajadeiro** (Innkeeper's Ledger).

Ele abre uma tela listando cada cama registrada com suas coordenadas e seu dono.

A tela também mostra a contagem total, assim o aviso "nenhuma cama registrada" pode ser diferenciado de "a lista não carregou".

## Quebrando uma cama

Quebrar a cama de um NPC que está dormindo o acorda e libera a casa. Depois, ele procura outra cama.

## <img className="wiki-ui-icon" src="/img/ui-icons/sleep.svg" alt="" aria-hidden="true" /> Horários de sono

| Quem | Dorme |
|---|---|
| Demais moradores | à noite, até amanhecer |
| Guardas | durante o dia |

Mesmo com a energia cheia, o NPC vai para a cama quando anoitece. Ele dorme até de manhã; não levanta assim que a barra enche.

A exaustão ainda é um gatilho separado: um NPC que fica sem energia durante o dia tira um cochilo
e acorda quando estiver descansado.

### Hostis e abrigo

Um morador comum não vai para a cama enquanto um alarme de hostis está ativo. Em vez disso, ele
caminha para o lado interno registrado da própria casa e espera ali sem dormir. Se o bicho se
aproximar o bastante para persegui-lo, ele sai de casa e corre para o guarda disponível mais próximo.

![Uma NPC adulta dormindo](/img/npc_sleeping.png)

![Uma NPC criança dormindo](/img/child_sleeping.png)

<p align="center">
  <img src="/img/npc_seated_child_sleeping.png" width="49%" alt="NPC sentado enquanto uma criança dorme" />
  <img src="/img/child_sitting_chair.png" width="49%" alt="Criança NPC sentada na cadeira" />
</p>


:::tip Pular a noite os acorda
Executar o comando `time set day` acorda NPCs adormecidos imediatamente, porque acordar segue o relógio do mundo
em vez de um cronômetro fixo.
:::
