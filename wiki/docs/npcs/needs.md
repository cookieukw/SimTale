---
sidebar_position: 1
title: Needs
---

# Needs

Every NPC carries five needs, all starting at 100 and decaying over time. They are saved with the
NPC and restored when the server starts again, so hunger is cumulative across sessions.

| Need | What it drives |
|---|---|
| <img className="wiki-ui-icon" src="/img/ui-icons/hunger.svg" alt="" aria-hidden="true" /> **Hunger** | Looks for food. At 5 or below, the NPC stops working and cries. |
| <img className="wiki-ui-icon" src="/img/ui-icons/energy.svg" alt="" aria-hidden="true" /> **Energy** | Sends the NPC to bed when it runs low. |
| <img className="wiki-ui-icon" src="/img/ui-icons/chat.svg" alt="" aria-hidden="true" /> **Social** | Prompts the NPC to seek someone to talk to. |
| <img className="wiki-ui-icon" src="/img/ui-icons/popcorn.svg" alt="" aria-hidden="true" /> **Fun** | Prompts the NPC to find a hobby. |
| <img className="wiki-ui-icon" src="/img/ui-icons/bathtub.svg" alt="" aria-hidden="true" /> **Hygiene** | Prompts the NPC to find water or a placed SimTale Bathtub. Residents sit in the tub while bathing. |

Traits change the rates. A `LAZY` NPC burns energy twice as fast; a `FUNNY` one loses fun at half
speed.

## Hunger in detail

Hunger is the need with the sharpest consequences, so it has clear thresholds:

| Hunger | What happens |
|---|---|
| below 70 | looks for food **when idle** |
| below 25 | **drops whatever it is doing** to eat |
| below 5 | stops working, turns sad and cries |

The interruption at 25 exists because a busy NPC would otherwise starve next to a full pantry —
hunger used to be checked only while idle.

### Timeline

Starting from full hunger:

| Milestone | Hunger | Elapsed |
|---|---|---|
| Looks for food when idle | 70 | ~4.2 h |
| Interrupts its task | 25 | ~10.4 h |
| Stops working and cries | 5 | ~13.2 h |

### Hunger does not kill

Hunger does not kill an NPC. At 5 Hunger or below, it stops working, becomes sad and cries. It can
recover once it finds food; aging and disease do not cause death.

It can still reach food on its own — being starving does not stop it from walking to a chest, and
normal hunger does not interrupt sleep. `/simtale forceeat` is the exception: it keeps the NPC on
the feeding task until she reaches the chest, even at night.

### Where the food comes from

An NPC first looks for a chest in her own house. If the house has no food (or she has no house),
she can use a **global chest**: a chest placed inside the village and outside every house. Those
belong to nobody and any resident may take food from them. Chests explicitly marked with
`/simtale chestshare` also work this way.

A chest outside the village, or a private chest inside someone else's house, is ignored.

### Adjusting the pace

`simtale-config.json` has `hungerDecayMultiplier` (default `1.0`). Raise it to make hunger arrive
sooner; `10.0` reaches the first threshold in roughly 25 minutes, while `0` freezes hunger. The
file is read at server boot, so restart after editing.

## What food restores

Food is graded by the game's own item data into three tiers. Raw meat, ingredients and harvested
crops are tier 1; anything cooked or assembled is tier 2 or 3.

| Tier | Hunger | Health |
|---|---|---|
| 1 (raw) | +25 | +6 |
| 2 | +45 | +14 |
| 3 (cooked) | +65 | +24 |

When choosing from a chest, tier wins over taste: a hated pie still beats a beloved slab of raw
beef.

## Feeding by hand

Give food to an NPC whose hunger is at 70 or below and she eats it on the spot instead of pocketing
it — restoring hunger and health, and earning you far more goodwill than an ordinary gift.

Hated food still feeds her. She eats it complaining, with a smaller gain and a hit to her mood.

## Seeing the numbers

Hunger and energy appear at the top of the interaction panel, colour-coded by severity. The colours
follow the same thresholds the routine uses, so the panel and the behaviour never disagree.
