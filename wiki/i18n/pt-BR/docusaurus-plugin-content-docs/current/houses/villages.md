---
sidebar_position: 3
title: Vilas
---

# Vilas

Casas próximas formam uma vila. Não é preciso colocar nenhum bloco especial.

## Como se forma

Duas casas fazem parte da mesma vila quando suas camas ficam a até **64 blocos** uma da outra. Essa
ligação pode continuar em cadeia: se A está perto de B, e B está perto de C, as três formam uma vila,
mesmo que A e C fiquem longe entre si.

Assim, uma rua de casas separadas por 30 blocos continua sendo uma única vila, por mais que cresça.

O centro fica no meio das camas, e a vila se estende dali até a casa mais distante
acrescida de uma margem de 24 blocos.

Uma cama válida colocada a até 64 blocos de uma vila existente registra uma **casa sem morador**. Ela
aparece no mapa antes de alguém se mudar. A primeira casa válida do mundo também pode iniciar uma
vila; casas distantes aguardam um NPC reivindicar a cama.

Ao entrar no mundo, o mod corrige a lista de moradores das casas que já têm alguém dormindo e depois
encaminha o adulto sem casa mais próximo para uma casa registrada e vazia.

## <img className="wiki-ui-icon" src="/img/ui-icons/storage-chest.svg" alt="" aria-hidden="true" /> Baús da vila

Um baú colocado dentro da vila e fora de todas as casas é um **baú global**. Ninguém é dono dele e
qualquer morador pode pegar comida nele — inclusive NPCs que não têm casa. Se você colocar o baú
dentro de uma casa, ele volta a ser privado.

Os moradores também usam o baú global para o excedente. Eles preferem o baú da própria casa, mas às
vezes escolhem o da vila mesmo quando ainda há espaço em casa, o que mantém o estoque comunitário
em movimento.

## <img className="wiki-ui-icon" src="/img/ui-icons/location.svg" alt="" aria-hidden="true" /> Zona segura

A fronteira da vila também é uma **zona segura**. Enquanto um NPC do SimTale estiver dentro dela,
todo dano é cancelado — mobs hostis, queda, fogo e ataques de jogador. `/simtale forcekill` continua
funcionando porque ignora o sistema de dano.

A proteção acompanha a vila: cresce quando a vila cresce e desaparece se a vila for destruída. Para
desativar, use `villageSafeZoneEnabled: false` no `simtale-config.json`.

Entrar na vila também concede um efeito de **regeneração** via RuneCore. Ele é renovado enquanto você
fica dentro e some alguns segundos depois de sair. Estar dentro de uma casa registrada conta mesmo
que ela esteja um pouco fora do raio calculado da vila. Para desativar, use
`villageRegenEnabled: false`.

## Marcadores no mapa

O mapa usa três marcadores relacionados:

| Ícone | Significado |
|---|---|
| Ícone de Spawn | Centro da vila |
| Casa verde | Casa registrada com pelo menos um morador |
| Casa azul | Casa registrada, mas ainda sem morador |
| Casa cinza | Cama registrada que não pertence a nenhuma casa — ninguém a pegou ainda |

O marcador da casa fica no **centro do interior**, não na primeira cama, então uma extensão ou asa
nova move o marcador junto com a construção. Uma casa separada só ganha marcador quando um NPC pega
a cama; até lá ela aparece como cama sem dono.

Uma casa conta como ocupada se tiver donos **ou** se a cama de algum NPC estiver dentro dela. O nome
do dono só aparece quando o NPC está carregado; um dono ausente ainda deixa o marcador verde em vez
de azul.

## A cama define a casa

Quebre a cama e a casa deixa de existir; a vila é recalculada sem ela. Sem camas registradas, não há vila.

:::info A vila é calculada pelas casas
O SimTale não guarda um objeto separado para a vila. Ela é recalculada a partir das casas registradas;
por isso, quebrar todas as camas também remove a vila.
:::

## O que ela muda

### Moradores sem casa

NPCs sem casa passeiam pela vila em vez de se afastarem sem parar. Ainda podem sair para trabalhar,
pescar ou buscar comida.

### Guardas

Guardas sem inimigos por perto patrulham a borda da vila. Sem vila, ficam onde estão.

### Moradores se abrigam

Quando um hostil entra na vila, moradores comuns esperam no lado interno da própria casa. Se o inimigo
se aproximar para persegui-los, eles correm para o guarda disponível mais próximo.
