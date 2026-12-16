---
sidebar_position: 6
title: Tools and items
---

# Tools and items

SimTale adds a set of craftable tools. They exist so the village can be understood from inside the game, without typing a debug command.

## What they do

| Item | Point at | What happens |
|---|---|---|
| <img src="/img/PregnancyTest.png" width="32" align="absmiddle"/> Pregnancy Test | a female villager or female player | Says whether she is expecting, and how far along |
| <img src="/img/HouseBlueprint.png" width="32" align="absmiddle"/> House Blueprint | a bed | Reports whether that room counts as a house, and outlines it |
| <img src="/img/InnkeepersLedger.png" width="32" align="absmiddle"/> Innkeeper's Ledger | anything | Lists every registered bed and who sleeps in it. (The sacred texts!) |
| <img src="/img/QuartermastersGlass.png" width="32" align="absmiddle"/> Quartermaster's Glass | anything | Lists every village chest and what is inside. (Enhance... Enhance... Enhance) |
| <img src="/img/InspectorsJournal.png" width="32" align="absmiddle"/> Inspector's Journal | a villager | Her needs, mood, job and what she is doing right now |
| <img src="/img/ImmigrationContract.png" width="32" align="absmiddle"/> Immigration Contract | anything | Invites a new resident to settle in the village |
| <img src="/img/TownBell.png" width="32" align="absmiddle"/> Town Bell | anything | Rings the town curfew bell (3 uses), calling villagers within 50 blocks to head home and sleep immediately |
| <img src="/img/WeddingRing.png" width="32" align="absmiddle"/> Wedding Ring | a villager | Proposes marriage (requires 80 Romance, 70 Friendship) |
| <img src="/img/Baby.png" width="32" align="absmiddle"/> Baby | nothing | A carried infant that will eventually spawn as a child NPC |
| <img src="/img/BirthdayCake.png" width="32" align="absmiddle"/> Birthday Cake | a nearby villager | Celebrates with a villager, maximizing happiness (Mood EXCITED), filling hunger, and boosting affinity |
| <img src="/img/SimTale_Bathtub.png" width="32" align="absmiddle"/> SimTale Bathtub | placed as furniture | A usable bathtub: NPCs sit in it while bathing and restoring Hygiene; players can use its seat interaction too |

## SimTale Bathtub

Craft the bathtub at a **Furniture Bench** in the `Furniture_Misc` category: **8 Softwood Planks, 4 Copper Bars and 2 Iron Bars**. Place it in the world; NPCs with low Hygiene can seek it out and sit in it while they bathe. The block also has a seat interaction for players.

## Town Bell

<div align="center">
  <img src="/img/TownBell.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

The Town Bell is a handheld brass bell used as a village curfew signal. Ringing it plays an authentic town bell chime in 3D audio and instructs all non-reaper villagers within a 50-block radius to drop their activities and head home to sleep immediately.
- **Uses:** A newly crafted bell has 3 uses. Each ring displays the remaining uses in chat; it breaks after the third ring.
- **Crafted at:** Workbench.

## Wedding Ring

<div align="center">
  <img src="/img/WeddingRing.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

The Wedding Ring is used to propose marriage to a villager. To successfully propose, you need to have a high relationship with the villager (at least 80 Romance and 70 Friendship). If they accept, they become your spouse! If they reject you, keep trying to improve your relationship before trying again.

## Baby

<div align="center">
  <img src="/img/Baby.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

The Baby is a unique item that represents a newborn child. It cannot be crafted. When a villager gives birth, a Baby is generated. After a certain amount of time passes, the Baby item will naturally "grow up" and transform into a new child NPC in the world! 

## Birthday Cake

<div align="center">
  <img src="/img/BirthdayCake.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

A festive celebratory cake that can be shared with villagers. Stand near an NPC and right-click with the cake in hand to celebrate together:
- **Effects:** The villager eats a generous slice, completely satisfying hunger and boosting their emotional state to maximum happiness (**Mood: EXCITED** with 1.0 intensity), sparking joyful particle effects and granting an affinity boost.
- **Crafted at:** Cookingbench (Baked goods).

## Currency and the travelling merchant

<div align="center">
  <img src="/img/SimTale_Coin_Copper.png" width="96" style={{imageRendering: 'pixelated', margin: '0 8px'}} />
  <img src="/img/SimTale_Coin_Thorium.png" width="96" style={{imageRendering: 'pixelated', margin: '0 8px'}} />
  <img src="/img/SimTale_Coin_Gold.png" width="96" style={{imageRendering: 'pixelated', margin: '0 8px'}} />
  <img src="/img/SimTale_PiggyBank.png" width="96" style={{imageRendering: 'pixelated', margin: '0 8px'}} />
</div>

SimTale uses a three-tier coin currency. Every price in the merchant screen is shown in **copper**, and larger coins are worth a fixed number of copper coins:

| Coin | Value |
|---|---|
| <img src="/img/SimTale_Coin_Copper.png" width="24" align="absmiddle"/> Copper Coin (`SimTale_Coin`) | 1 copper |
| <img src="/img/SimTale_Coin_Thorium.png" width="24" align="absmiddle"/> Thorium Coin (`SimTale_Coin_Thorium`) | 100 copper |
| <img src="/img/SimTale_Coin_Gold.png" width="24" align="absmiddle"/> Gold Coin (`SimTale_Coin_Gold`) | 10,000 copper |

### Bar conversion

Metal bars can be turned into coins at a Workbench:

- 1 Copper Bar → 100 Copper Coins
- 1 Thorium Bar → 100 Thorium Coins
- 1 Gold Bar → 10 Gold Coins

The reverse exchanges are also available at the Workbench, so the conversion is lossless:

- 100 Copper Coins → 1 Copper Bar
- 100 Thorium Coins → 1 Thorium Bar
- 10 Gold Coins → 1 Gold Bar

The coins themselves can be exchanged upward:

- 100 Copper Coins → 1 Thorium Coin
- 100 Thorium Coins → 1 Gold Coin

### Recovering gold from decorative blocks

Gold does not have to remain decorative. The gold-brick building pieces can be broken back down
at a Workbench:

- 1 `Rock_Gold_Brick` or gold-brick variant → 1 Gold Bar (`Ingredient_Bar_Gold`)

This includes walls, beams, pillars, roofs, stairs, smooth pieces, ornate pieces and half-blocks.

The merchant gives change automatically. If a purchase costs 16 copper and you pay with one Thorium Coin, the remaining 84 copper comes back in smaller coins.

### Piggy Bank

<div align="center">
  <img src="/img/SimTale_PiggyBank.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

The <img src="/img/SimTale_PiggyBank.png" width="24" align="absmiddle"/> **Piggy Bank** is a placeable furniture item. Place it in the world, then interact with it to deposit every coin in your inventory, or withdraw 100, 1,000 or everything.

The balance is stored per player and per world. When you open a merchant and your inventory does not hold enough coins, the merchant draws the difference straight from your Piggy Bank — no need to withdraw first. If a sale would overflow your inventory, the payment goes into savings instead of being lost.

### Travelling merchant

A merchant visits the village for about **30 minutes**, then leaves. Visits are random and need at least three residents. The merchant arrives on ground already used by villagers and never spawns right next to the player.

Each visit rolls:

- a different name, gender and appearance;
- one specialty: general goods, provisions, ore, remedies, curiosities or seeds;
- five offers drawn from a pool of roughly 400 items, with at least one premium entry when the specialty has one;
- a stock that stays fixed for that visit.

Interacting with the merchant opens the trade screen directly — no resident sheet, no needs panel and no chat actions. In the trade screen you can buy stock or sell goods back; selling replenishes the merchant's stock and pays you in coins. Stock, visit identity and the remaining time are saved with Caskara, so restarting the world does not duplicate the merchant or reset what was already sold.

Admins can force a test visit with:

```text
/simtale merchant
```

## Crafting Recipes

Craftable tools and items use their respective workstations. The Baby is generated by birth and is not craftable:

| Item | Bench | Ingredients |
|---|---|---|
| **Pregnancy Test** | <img src="/img/Bench_Alchemy.png" width="24" align="absmiddle"/> Alchemybench | 1x <img src="/img/Plant_Flower_Common_White.png" width="24" align="absmiddle"/> White Flower, 1x <img src="/img/Wood_Softwood_Planks.png" width="24" align="absmiddle"/> Softwood Planks, 1x <img src="/img/Ingredient_Life_Essence_Cauliflower.png" width="24" align="absmiddle"/> Cauliflower |
| **House Blueprint** | Inventory (Fieldcraft) | 2x <img src="/img/Deco_Scroll.png" width="24" align="absmiddle"/> Old Scroll, 1x <img src="/img/Deco_Inkwell.png" width="24" align="absmiddle"/> Inkwell |
| **Innkeeper's Ledger** | Inventory (Fieldcraft) | 1x <img src="/img/Deco_Scrap_Book_Pile_Small.png" width="24" align="absmiddle"/> Small Book Pile, 1x <img src="/img/Wood_Softwood_Planks.png" width="24" align="absmiddle"/> Softwood Planks, 1x <img src="/img/Ingredient_Leather_Light.png" width="24" align="absmiddle"/> Light Leather |
| **Quartermaster's Glass** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Workbench | 1x <img src="/img/Rock_Crystal_White.png" width="24" align="absmiddle"/> White Crystal, 1x <img src="/img/Ingredient_Copper_Bar.png" width="24" align="absmiddle"/> Copper Bar |
| **Inspector's Journal** | Inventory (Fieldcraft) | 1x <img src="/img/Deco_Scrap_Book_Pile_Small.png" width="24" align="absmiddle"/> Small Book Pile, 1x <img src="/img/Deco_Inkwell.png" width="24" align="absmiddle"/> Inkwell |
| **Immigration Contract** | Inventory (Fieldcraft) | 1x <img src="/img/Deco_Scroll.png" width="24" align="absmiddle"/> Old Scroll, 1x <img src="/img/Deco_Inkwell.png" width="24" align="absmiddle"/> Inkwell, 1x <img src="/img/Ingredient_Leather_Light.png" width="24" align="absmiddle"/> Light Leather |
| **Town Bell** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Workbench | 3x <img src="/img/Ingredient_Bar_Gold.png" width="24" align="absmiddle"/> Gold Bar, 2x <img src="/img/Wood_Softwood_Planks.png" width="24" align="absmiddle"/> Softwood Planks |
| **100 Copper Coins** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Workbench | 1x <img src="/img/Ingredient_Copper_Bar.png" width="24" align="absmiddle"/> Copper Bar |
| **100 Thorium Coins** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Workbench | 1x <img src="/img/Ingredient_Bar_Thorium.png" width="24" align="absmiddle"/> Thorium Bar |
| **10 Gold Coins** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Workbench | 1x <img src="/img/Ingredient_Bar_Gold.png" width="24" align="absmiddle"/> Gold Bar |
| **1 Thorium Coin** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Workbench | 100x <img src="/img/SimTale_Coin_Copper.png" width="24" align="absmiddle"/> Copper Coins |
| **1 Gold Coin** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Workbench | 100x <img src="/img/SimTale_Coin_Thorium.png" width="24" align="absmiddle"/> Thorium Coins |
| **Piggy Bank** | <img src="/img/Bench_WorkBench.png" width="24" align="absmiddle"/> Workbench | 4x <img src="/img/Wood_Softwood_Planks.png" width="24" align="absmiddle"/> Softwood Planks, 2x <img src="/img/Ingredient_Copper_Bar.png" width="24" align="absmiddle"/> Copper Bars, 1,000x <img src="/img/SimTale_Coin_Gold.png" width="24" align="absmiddle"/> Gold Coins, 25x <img src="/img/Ingredient_Bar_Gold.png" width="24" align="absmiddle"/> Gold Bars |
| **Birthday Cake** | Cookingbench | 1x <img src="/img/Food_Pie_Apple.png" width="24" align="absmiddle"/> Apple Pie, 1x <img src="/img/Build_Lightsource_Orange.png" width="24" align="absmiddle"/> Orange Light Source / Candle |

### Item Icons

![Pregnancy Test](/img/PregnancyTest.png) ![House Blueprint](/img/HouseBlueprint.png) ![Innkeeper Ledger](/img/InnkeepersLedger.png) ![Quartermaster Glass](/img/QuartermastersGlass.png) ![Inspector's Journal](/img/InspectorsJournal.png) ![Immigration Contract](/img/ImmigrationContract.png) ![Town Bell](/img/TownBell.png) ![Wedding Ring](/img/WeddingRing.png) ![Baby](/img/Baby.png) ![Birthday Cake](/img/BirthdayCake.png) ![SimTale Bathtub](/img/SimTale_Bathtub.png) ![Copper Coin](/img/SimTale_Coin_Copper.png) ![Thorium Coin](/img/SimTale_Coin_Thorium.png) ![Gold Coin](/img/SimTale_Coin_Gold.png) ![Piggy Bank](/img/SimTale_PiggyBank.png)

## House Blueprint

<div align="center">
  <img src="/img/HouseBlueprint.png" width="128" style={{imageRendering: 'pixelated'}} />
</div>

Right-click a **registered bed** — the bed is what makes a room a house, so anywhere else the tool has no way to know which room you mean.

You get a verdict (valid, or the list of what is missing), a summary of interior size, doors and chests, and the floor of the room lit up for about twelve seconds: green if the house is valid, red if it is not. The outline is the floor only — filling the whole interior would replace the room with a coloured brick and hide what you are looking at.

:::note It deliberately does not register anything
A tool for checking should not change what it checks. If the blueprint registered the house, you would create residences by accident while inspecting them. Houses are still created by an NPC claiming the bed.
:::

The one thing it does perfectly: it knows exactly which bed you mean. Checking proximity by yourself stops being good enough the moment two houses share a wall.

## Utility inspection tools

<div align="center">
  <img src="/img/InnkeepersLedger.png" width="128" style={{imageRendering: 'pixelated', margin: '0 10px'}} />
  <img src="/img/QuartermastersGlass.png" width="128" style={{imageRendering: 'pixelated', margin: '0 10px'}} />
  <img src="/img/InspectorsJournal.png" width="128" style={{imageRendering: 'pixelated', margin: '0 10px'}} />
</div>

The Ledger, the Glass and the Journal are three read-only utility tools over data the mod already keeps. The first two open the bed and chest overview screens.

:::warning Why Teleport is not on them
The bed and chest registries hold every entry in the world. A craftable item with a teleport button next to each one is not a village tool, it is the fastest travel in the game. Same reasoning, less dramatically, for Unclaim and Remove: these items are lenses, never levers.
:::

The Journal does not simply dump internal debug state. A raw dump would show role state, animation slots, movement flags and search cooldowns — what you want when the AI is misbehaving, and noise when you just want to know if someone is hungry. The Journal reports the five needs, mood, job, where she lives, and what she is doing in plain words rather than the internal task name.
