---
sidebar_position: 2
title: Beds and residents
---

# Beds and residents

## <img className="wiki-ui-icon" src="/img/ui-icons/bed.svg" alt="" aria-hidden="true" /> Claiming

An NPC without a bed looks for a free one nearby. When it finds one, it walks over, claims it, and
from then on that house is home.

Claiming is exclusive: one bed, one resident. Married couples are the exception — they share a home.

## Beds occupy six blocks

A bed is not one block. It spans **six**, and only one of them is the anchor.

This matters for a reason you can see in game: the sleeping pose is calculated from the anchor. When
the mod used to mount an NPC on one of the other five blocks, she slept crooked, floating beside the
bed, or lying across it like a cross.

The mod now resolves any of the six blocks back to the anchor before putting anyone to bed.

## Who is sleeping where

Use the **Innkeeper's Ledger**.

It opens a screen listing every registered bed with its coordinates and its owner.

The screen also shows the total count, so "no beds registered" is distinguishable from "the list
failed to draw".

## Breaking a bed {#breaking-a-bed}

Breaking the bed of a sleeping NPC wakes her up cleanly and releases the house. She will look for
another bed.

## <img className="wiki-ui-icon" src="/img/ui-icons/sleep.svg" alt="" aria-hidden="true" /> Sleep schedule

| Who | Sleeps |
|---|---|
| Everyone else | at night, the whole night |
| Guards | during the day |

An NPC with full energy still goes to bed at nightfall — the clock decides, not exhaustion. She
stays down until morning, so she will not pop out of bed the moment energy fills up.

Exhaustion is still a separate trigger: an NPC that runs out of energy during the day takes a nap
and wakes when rested.

### Hostiles and shelter

An ordinary resident does not mount the bed when a hostile alarm is active. Instead, she walks to
the recorded interior side of her home and waits there without sleeping. If the hostile gets close
enough to pursue her, she leaves the house and runs to the nearest available guard. This prevents
the resident from sealing herself inside a house with the hostile.

![An adult NPC sleeping](/img/npc_sleeping.png)

![A child NPC sleeping](/img/child_sleeping.png)

<p align="center">
  <img src="/img/npc_seated_child_sleeping.png" width="49%" alt="NPC seated while a child sleeps" />
  <img src="/img/child_sitting_chair.png" width="49%" alt="Child NPC sitting on a chair" />
</p>


:::tip Skipping the night wakes them
Running `time set day` wakes sleeping NPCs immediately, because waking follows the world clock
rather than a fixed timer.
:::
