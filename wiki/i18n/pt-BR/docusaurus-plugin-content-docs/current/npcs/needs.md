---
sidebar_position: 1
title: Necessidades
---

# Necessidades

Todo NPC possui cinco necessidades, todas começando em 100 e caindo com o tempo. Elas são salvas
com o NPC e restauradas quando o servidor reinicia, então a fome é cumulativa entre sessões.

| Necessidade | O que ela motiva a fazer |
|---|---|
| <img className="wiki-ui-icon" src="/img/ui-icons/hunger.svg" alt="" aria-hidden="true" /> **Fome** | Faz o NPC procurar comida. Com 5 ou menos, ele para de trabalhar e chora. |
| <img className="wiki-ui-icon" src="/img/ui-icons/energy.svg" alt="" aria-hidden="true" /> **Energia** | Quando baixa, faz o NPC procurar uma cama. |
| <img className="wiki-ui-icon" src="/img/ui-icons/chat.svg" alt="" aria-hidden="true" /> **Social** | Incentiva o NPC a procurar alguém para conversar. |
| <img className="wiki-ui-icon" src="/img/ui-icons/popcorn.svg" alt="" aria-hidden="true" /> **Diversão** | Leva o NPC a procurar um hobby. |
| <img className="wiki-ui-icon" src="/img/ui-icons/bathtub.svg" alt="" aria-hidden="true" /> **Higiene** | Faz o NPC procurar água ou uma Banheira SimTale. Ele senta na banheira para se lavar. |

Os traços mudam o ritmo das necessidades. Um NPC `PREGUIÇOSO` (`LAZY`) gasta energia duas vezes mais rápido; um `ENGRAÇADO` (`FUNNY`) perde diversão na metade da velocidade.

## Fome em detalhes

A fome tem três limiares importantes:

| Fome | O que acontece |
|---|---|
| abaixo de 70 | procura comida **quando está ocioso** |
| abaixo de 25 | **interrompe a tarefa** para comer |
| abaixo de 5 | para de trabalhar, fica triste e chora |

O limiar de 25 impede que um NPC ocupado passe fome ao lado de uma despensa cheia. Antes, ele só procurava comida quando estava ocioso.

### Linha do tempo

Começando de barriga cheia:

| Marco | Fome | Tempo decorrido |
|---|---|---|
| Procura comida se ocioso | 70 | ~4,2 h |
| Interrompe o que está fazendo | 25 | ~10,4 h |
| Para de trabalhar e chora | 5 | ~13,2 h |

### Fome não mata

Fome não mata o NPC. Com 5 ou menos, ele para de trabalhar, fica triste e chora. Pode se recuperar quando encontrar comida; envelhecimento e doenças não causam morte.

Ele ainda consegue pegar comida por conta própria — estar passando fome não o impede de caminhar até um baú, e
a fome normal não interrompe o sono. `/simtale forceeat` é a exceção: mantém o NPC na tarefa de
comer até ele chegar ao baú, mesmo à noite.

### De onde vem a comida

O NPC procura primeiro um baú na própria casa. Se a casa não tiver comida (ou ele não tiver casa),
pode usar um **baú global**: um baú colocado dentro da vila e fora de todas as casas. Esses baús não
têm dono e qualquer morador pode pegar comida neles. Baús marcados com `/simtale chestshare` também
funcionam assim.

Um baú fora da vila, ou um baú privado dentro da casa de outra pessoa, é ignorado.

### Ajustando o ritmo

O `simtale-config.json` tem `hungerDecayMultiplier` (padrão `1.0`). Aumente para a fome chegar mais
rápido; `10.0` alcança o primeiro limiar em cerca de 25 minutos, e `0` congela a fome. O arquivo é
lido no boot, então reinicie depois de editar.

## O que a comida restaura

A comida é classificada pelos próprios dados de item do jogo em três níveis. Carne crua, ingredientes e colheitas
são de nível 1; qualquer coisa cozida ou preparada é de nível 2 ou 3.

| Nível | Fome | Saúde |
|---|---|---|
| 1 (cru) | +25 | +6 |
| 2 | +45 | +14 |
| 3 (cozido) | +65 | +24 |

Ao escolher comida de um baú, o nível importa mais que o gosto. Uma torta que o NPC detesta ainda vale mais que um pedaço cru de carne de que ele gosta.

## Alimentando à mão

Dê comida a um NPC com Fome em 70 ou menos. Ele come na hora, recupera Fome e vida, e reage melhor do que a um presente comum.

Mesmo comida odiada alimenta. O NPC reclama, recebe menos benefício e fica de pior humor.

## Vendo os números

Fome e energia aparecem no topo do painel de interação, divididas em cores por gravidade. As cores
seguem os mesmos limites que a rotina usa, assim o painel e o comportamento nunca discordam.
