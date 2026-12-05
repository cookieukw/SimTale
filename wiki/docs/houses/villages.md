---
sidebar_position: 3
title: Villages
---

# Villages

Build houses close together and they become a village. You do not place anything to make it happen,
and there is no marker to lose.

## How one forms

Two houses belong to the same village when their beds are within **64 blocks** of each other, and
that chains: if A is near B and B is near C, all three are one village, even when A and C are far
apart.

So a village grows the way you build — outward from what is already there. A long street of houses
30 blocks apart is one village, however long the street gets.

The centre sits at the middle of the beds, and the village reaches from there to its furthest house
plus a 24-block margin.

A valid bed placed within 64 blocks of an existing village registers an **ownerless house**
immediately, so you can see it on the map before an NPC moves in. The first valid house in a world
can also start a village on its own. Rooms far from every existing village still wait for an NPC to
claim the bed.

Empty registered houses are also assigned at join: the mod first repairs the owner list of any house
that already has an NPC sleeping in it, then moves the nearest homeless adult into a genuinely empty
house. You no longer have to wait for the idle bed-claim loop.

## Village chests

A chest placed inside the village and outside every house is a **global chest**. Nobody owns it and
any resident can take food from it — including NPCs who have no house of their own. Put it inside a
house and it becomes private again.

Villagers use the global chest for surplus too. They prefer their own house chest, but sometimes
they choose the village one even when home still has room, which is what keeps the communal stock
moving.

## Safe zone

The village boundary is also a **safe zone**. While a SimTale NPC is inside it, all damage is
cancelled — hostile mobs, fall damage, fire and player hits. `/simtale forcekill` still works because
it bypasses the damage system.

The protection follows the village: it expands when the village grows and disappears if the village
is torn down. Disable it with `villageSafeZoneEnabled: false` in `simtale-config.json`.

Entering the village also grants a **regeneration** status effect through RuneCore. It refreshes
while you stay inside and fades a few seconds after you leave. Standing inside a registered house
counts even if the house is just outside the computed village radius. Disable it with
`villageRegenEnabled: false`.

## Map markers

The map uses three related markers:

| Icon | Meaning |
|---|---|
| Spawn icon | Village centre |
| Green Home icon | Registered house with at least one resident |
| Blue Home icon | Registered house with no resident yet |
| Grey Home icon | Registered bed that belongs to no house — nobody has claimed it yet |

House markers sit at the **centre of the house interior**, not on the first bed, so an extension or
new wing moves the marker with the building. A separate house only gets a marker once an NPC claims
its bed; until then it appears as an unclaimed bed.

A house counts as occupied if it has owners **or** if any NPC's bed is inside it. The owner name is
only shown when that NPC is loaded; an owner who is away still leaves the marker green instead of
turning it blue.

## It disappears if you tear it down

A house exists because of its bed. Break the bed and the house is gone, and the village recalculates
without it. Break every bed and there is no village left.

:::info Different from other games on purpose
In other block-building games, the village centre is often a thing that stays put. Flatten every building and the game still
treats the ruins as a village. Here the village is worked out from the houses that exist at that
moment, so there is nothing left behind to be wrong.
:::

## What it changes

**NPCs without a house stop wandering off.** Previously a homeless NPC drifted — each stroll started
from wherever the last one ended, so it got further away indefinitely and you had to go and find it.
Now it strolls around the village instead.

The limit is loose on purpose: an NPC still leaves the village to work, to fish, or to fetch food.
It just will not wander away for no reason.

**Guards patrol the edge.** A guard with nothing to fight walks a circuit around the village
boundary, which is where trouble comes from. A guard with no village stays where it is.

**Residents take shelter.** When a hostile enters village territory, ordinary residents walk to the
interior side of their own home and wait there without sleeping. If the hostile gets close enough to
pursue one of them, that resident leaves the house and runs to the nearest available guard.
