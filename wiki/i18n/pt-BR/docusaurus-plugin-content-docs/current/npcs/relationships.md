---
sidebar_position: 4
title: Relacionamentos
---

# Relacionamentos

Cada NPC mantém um relacionamento separado com cada jogador e com outros NPCs.

## O que cada valor mede

| Valor | Significado |
|---|---|
| <img className="wiki-ui-icon" src="/img/ui-icons/relationship.svg" alt="" aria-hidden="true" /> **Amizade** (Friendship) | Proximidade geral |
| <img className="wiki-ui-icon" src="/img/ui-icons/flirt-heart.svg" alt="" aria-hidden="true" /> **Romance** | Interesse romântico |
| <img className="wiki-ui-icon" src="/img/ui-icons/follow.svg" alt="" aria-hidden="true" /> **Confiança** (Trust) | Disposição para aceitar pedidos |
| <img className="wiki-ui-icon" src="/img/ui-icons/chat.svg" alt="" aria-hidden="true" /> **Afinidade** (Affinity) | Reação de curto prazo às suas últimas ações |

## Níveis de relacionamento

`DESCONHECIDO` (`UNKNOWN`) → `ESTRANHO` (`STRANGER`) → `CONHECIDO` (`ACQUAINTANCE`) → `AMIGO` (`FRIEND`) → `BOM AMIGO` (`GOOD_FRIEND`) → `MELHOR AMIGO` (`BEST_FRIEND`)

Ramo romântico: `NAMORANDO` (`DATING`) → `NOIVOS` (`ENGAGED`) → `CASADOS` (`MARRIED`).
Ramo negativo: `RIVAL` e `INIMIGO` (`ENEMY`).
Ramo filial (Filhos): `FILHO` / `FILHA` (gerenciado por `FamilyBonds`, com títulos próprios de afeição parental em vez de progressão de amizade comum ou romance).

O status muda o que ela diz a você. A mesma saudação tem palavras diferentes para um estranho e para
um cônjuge.

## Como aumentar

| Ação | Efeito |
|---|---|
| <img className="wiki-ui-icon" src="/img/ui-icons/chat.svg" alt="" aria-hidden="true" /> Conversar | Aumenta um pouco, mas de forma consistente |
| <img className="wiki-ui-icon" src="/img/ui-icons/joke.svg" alt="" aria-hidden="true" /> Contar uma piada | Depende do senso de humor |
| <img className="wiki-ui-icon" src="/img/ui-icons/flirt-heart.svg" alt="" aria-hidden="true" /> Flertar | Aumenta o Romance se o NPC aceitar |
| <img className="wiki-ui-icon" src="/img/ui-icons/gift.svg" alt="" aria-hidden="true" /> Dar um presente favorito | Aumenta bastante |
| <img className="wiki-ui-icon" src="/img/ui-icons/eat.svg" alt="" aria-hidden="true" /> Alimentar quando está com fome | Aumenta bastante, mais que um presente comum |
| Insultar | Perda, e ela se lembra disso |

## Ela se lembra

Os NPCs guardam a memória dos eventos. Insultar alguém tem um efeito que dura além do momento: por um tempo
depois disso, ela te cumprimentará de forma diferente.

## Entre NPCs

Quando a necessidade Social baixa, NPCs conversam por conta própria. A conversa recupera Social e aumenta a amizade dos dois. Esse vínculo continua salvo depois que o servidor reinicia.

Essas conversas também afetam o humor. Um NPC `AGRESSIVO` (`AGGRESSIVE`) ou dois NPCs que já são inimigos podem começar uma discussão. Os dois saem de pior humor e passam a gostar menos um do outro.

Uma conversa agradável entre dois NPCs adultos também aumenta um pouco o Romance. Quando ambos chegam
a **80 de Romance** e **70 de Amizade**, podem se casar por conta própria, sem aliança nem ajuda do
jogador. Quem estiver por perto recebe um aviso.

Isso nunca acontece entre menores de idade, entre parentes próximos (pais e filhos, ou irmãos), ou
com alguém já casado com outra pessoa — o SimTale não modela casos extraconjugais.

:::note Conversas não interrompem o sono nem o trabalho
NPCs que estão dormindo ou trabalhando não são chamados para conversar. Se a energia acabar durante
uma conversa, o NPC vai dormir; a outra pessoa retoma a rotina normalmente.
:::

## Casamento

Dê uma aliança (`WeddingRing`) quando a relação tiver pelo menos **80 de Romance** e **70 de
Amizade**. Se aceitar, o NPC se casa com você. NPCs casados dividem a mesma casa.

Se os números não forem altos o suficiente, ela te rejeitará.
