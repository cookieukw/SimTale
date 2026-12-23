---
sidebar_position: 5
title: Família e crescimento
---

# Família e crescimento

## <img className="wiki-ui-icon" src="/img/ui-icons/pregnancy.svg" alt="" aria-hidden="true" /> Gravidez

Um NPC casado pode engravidar. A gravidez se divide em três trimestres, e a velocidade de movimento cai
gradualmente conforme avança.

| Trimestre | Sintomas |
|---|---|
| 1º | Fome e energia caem um pouco mais rápido |
| 2º | Fome e energia caem mais rápido; movimento fica moderadamente lento |
| 3º | Fome e energia caem bastante; movimento fica bem mais lento |

Abra **Ver gravidez** no painel de interação para acompanhar o dia, a porcentagem e o tempo restante em minutos reais.

A gravidez para o jogador também existe e segue um caminho próprio.

NPCs adultos também podem se casar por conta própria. Veja [Relacionamentos](./relationships) para
entender como isso acontece. Depois do casamento, eles seguem o mesmo ciclo de gravidez, nascimento
e crescimento descrito aqui.

:::note Cada NPC tem seu próprio limite de filhos
Na primeira vez que a decisão importa, cada NPC define quantos filhos quer ter: de zero a quatro.
Esse número não muda. Um casal de NPCs só terá outra gravidez enquanto os dois ainda quiserem mais
um filho. Essa regra não se aplica a casais com o jogador.
:::

## Nascimento

No fim da gestação, o bebê nasce como um **item** no inventário. Você pode carregá-lo e entregá-lo ao outro responsável.

![Item Bebê](/img/Baby.png)

## <img className="wiki-ui-icon" src="/img/ui-icons/children.svg" alt="" aria-hidden="true" /> Fases de crescimento

| Fase | Notas |
|---|---|
| `BEBÊ` (`BABY`) | É um item no inventário ou pode ser colocado em um local de cuidado |
| `CRIANÇA PEQUENA` (`TODDLER`) | Anda, brinca e pode dormir na cama dos pais |
| `CRIANÇA` (`CHILD`) | Explora, pratica hobbies e pode dormir com os pais ou em sua própria cama |
| `ADOLESCENTE` (`TEEN`) | Tem o modelo um pouco menor e já pode receber um emprego formal |
| `ADULTO` (`ADULT`) | Segue a rotina adulta, pode reivindicar uma casa e iniciar relacionamentos |

As crianças avançam de fase com o tempo. O modelo cresce junto.

## <img className="wiki-ui-icon" src="/img/ui-icons/family.svg" alt="" aria-hidden="true" /> Vínculos familiares e sono compartilhado

O sistema `FamilyBonds` mantém os vínculos entre NPCs, seus pais biológicos e irmãos:

- Crianças pequenas (`TODDLER`) e crianças (`CHILD`) podem dormir na cama registrada dos pais. Se um dos pais já estiver dormindo, a criança se deita junto sem ocupar outra cama ou acordá-lo.
- Crianças que estão dormindo não são interrompidas durante as mudanças de fase.
- Ao interagir com seu filho, o painel mostra a fase da vida e o vínculo parental, como "Filho" ou "Filha".
- A forma como a criança chama você depende do vínculo atual. Pode dizer "mãe" ou "mamãe", "pai" ou "papai". Se a relação piorar muito, ela passa a usar seu nome. Por enquanto, isso aparece em algumas falas de crianças pequenas.

## <img className="wiki-ui-icon" src="/img/ui-icons/profession.svg" alt="" aria-hidden="true" /> Trabalho e hobbies

NPCs nas fases `BABY`, `TODDLER` e `CHILD` não aceitam empregos de adulto; ao tentar atribuir um, respondem: "I'm just a kid!". Ainda podem pescar ou cuidar da horta como hobby quando a Diversão está baixa.

## Cuidados

Bebês precisam de cuidados. Os pais podem revezar o colo, e o cuidado continua sendo simulado enquanto o servidor está desligado. Você também pode carregar crianças pequenas ou crianças nas costas e nos ombros. Dá para carregar até dez de uma vez.

![Várias crianças carregadas ao mesmo tempo](/img/child_carry_stack.png)

## Morte

Quando um NPC morre, o corpo fica no local e começa a sangrar. A Ceifadora aparece, realiza o ritual,
deixa uma lápide e arquiva o registro no cemitério. Durante o ritual, dê a ela um <img src="/img/Ingredient_Voidheart.png" width="20" style={{verticalAlign: "middle"}} /> Coração do Vazio (`Ingredient_Voidheart`) para interromper a coleta e reviver o NPC.

![NPC sangrando após a morte](/img/npc_bleeding.png)

![A Ceifadora (Grim Reaper)](/img/grim_reaper.png)

![Grim Reaper Ceremony](/img/reaper_ceremony.png)

:::note O que pode matar um NPC
A fome não mata: NPCs famintos choram e param de trabalhar. Por padrão, eles são protegidos contra dano. Se `hostileMobsCanAttackNpcs` estiver ativado, mobs hostis podem matá-los fora da zona segura da vila. Envelhecimento e doenças não causam morte. Administradores podem usar `/simtale forcekill` para testar a Ceifadora e o cemitério.
:::
