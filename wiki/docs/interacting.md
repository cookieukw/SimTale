---
sidebar_position: 4
title: Interacting with NPCs
---

# Interacting with NPCs

Aim at an NPC and press **F**, or right-click. The interaction panel opens.

<div style={{textAlign: 'center'}}>
  <img src="/img/interacting_panel.png" alt="Painel de Interação do NPC" />
</div>

## What the panel shows

| Section | Contents |
|---|---|
| Header | Name, job, mood, and **Life Stage** (`BABY`, `TODDLER`, `CHILD`, `TEEN`, `ADULT`) |
| Needs | Hunger and energy, colour-coded by severity |
| Traits | Personality traits |
| Identity | Job and hobby, as item icons |
| Tastes | Showcase of items they love and hate, as interactive icons. More are revealed as affinity grows; a `+N` at the end of a row counts the ones still hidden |
| Family | Parents, spouses, and children |
| Status | Relationship, friendship, affinity, or **Filial Kinship** (for your children, showing son/daughter bond tiers instead of romantic levels) |

The colors on the hunger line follow the thresholds the routine actually uses: green at 70 or above,
yellow below 70, orange below 25, red below 5. At 5, the NPC cries and abandons all tasks.

### Dynamic Camera Framing
When the interaction panel opens, the camera dynamically adjusts its distance, height offset, and pitch based on the NPC's actual bounding box and growth stage scale. This ensures toddlers and children are centered perfectly in frame without pointing awkwardly at the empty air above them.

## Actions

| Button | What it does |
|---|---|
| <img className="wiki-ui-icon" src="/img/ui-icons/chat.svg" alt="" aria-hidden="true" /> **Chat** | Raises Friendship by 5 and Affinity by 5–10. With Generative AI enabled, the NPC writes a reply. |
| <img className="wiki-ui-icon" src="/img/ui-icons/joke.svg" alt="" aria-hidden="true" /> **Tell joke** | The reaction depends on the NPC's sense of humour. Enemies reject jokes; a successful joke can cheer up a sad or angry NPC. The `FUNNY` trait grants +15 Affinity. |
| <img className="wiki-ui-icon" src="/img/ui-icons/flirt-heart.svg" alt="" aria-hidden="true" /> **Flirt** | Requires a positive relationship and is unavailable for children. Strangers, enemies and angry NPCs reject it and the relationship worsens. A successful flirt can trigger a blush, a kiss emote and heart particles. |
| <img className="wiki-ui-icon" src="/img/ui-icons/gift.svg" alt="" aria-hidden="true" /> **Give gift** | Gives the NPC the item you are holding. See [Gifts](#gifts) for how each NPC reacts. |
| <img className="wiki-ui-icon" src="/img/ui-icons/insult.svg" alt="" aria-hidden="true" /> **Insult** | Can lower Trust and Affinity by up to 30 points. The NPC remembers the insult; highly offended or aggressive NPCs may shove you. |
| **Scold** | Specific to your children. Reactions vary by age: Teens become angry, Adults become bored, and Babies/Toddlers become sad. Repeated scolding drops trust and affinity. |
| **Pick Up / Carry** | Allows carrying toddlers or children on your back or shoulders. Release by crouching and right-clicking a block or typing `/simtale putdown`. |
| <img className="wiki-ui-icon" src="/img/ui-icons/profession.svg" alt="" aria-hidden="true" /> **Assign job** | Assigns a job based on the tool you are holding, such as a hoe for Farmer. Young children refuse adult jobs. |
| <img className="wiki-ui-icon" src="/img/ui-icons/follow.svg" alt="" aria-hidden="true" /> **Follow / Stop following** | Starts or stops following you. The NPC walks using normal pathfinding and stops about 2.5 blocks away. Sleep and hunger can pause following; it resumes afterward. NPCs can climb stairs and small ledges, but not roofs or tall walls. Guards always offer this action. |
| **View pregnancy** | Opens the gestation panel |
| **Inventory** | Opens her inventory |

You can also make the nearest NPC follow you with `/simtale follow`. Use `/simtale follow stop` to stop every NPC currently following you.

### Celebrations & Ambient Interactions
- **Birthday Celebration**: Holding a **Birthday Cake** (`BirthdayCake`) and interacting/right-clicking next to a villager triggers an immediate celebration! The NPC eats a slice, completely refilling hunger, sparkling with joyous particles, boosting affinity, and setting their mood to maximum happiness (**EXCITED** at 1.0 intensity).
- **Player Proximity Greetings**: Approaching an NPC ($\le 4.5m$) prompts them to turn toward you, smile, wave, and send a contextual greeting in chat based on your relationship tier (Partner, Friend, Stranger, Enemy). Includes a per-player anti-spam rate limiter (15s window) so that approaching a crowded village square only triggers one greeting at a time instead of a flood of simultaneous messages. Fully configurable via `/simtale proximity` and `simtale-config.json` (supports disabling chat text while keeping visual waves).
- **Emote & Thought Bubbles**: NPCs express their feelings, routine events, and reactions through animated 3D thought bubbles hovering near their heads (over 36 expressive emoji icons, such as romantic hearts, sleepy Zzz, food cravings, and mischievous smug expressions).
- **NPC-to-NPC Conversations**: When two NPCs meet during their daily routines, they stop, face each other, and converse turn-by-turn. Dialogue topics adapt to their actual context (farmers talk about crops, exhausted NPCs talk about sleep, starving NPCs discuss food, and enemies trade insults before shoving each other). Conversations have balanced cooldowns (40–60s between talks) so villagers don't stay glued together, and villagers take leisurely strolls across village streets (up to 48 blocks) while respecting each other's personal space (1.15m separation). NPCs actively walking on a stroll are protected and won't be interrupted by distant social calls. Chatter is audible in chat within a 4-block radius.

<p align="center">
  <img src="/img/player_interacting_children.png" width="49%" alt="Player interacting with children" />
  <img src="/img/children_playing.png" width="49%" alt="Children interacting and playing together" />
</p>


## Gifts

What she thinks of a gift depends, in this order:

1. **Is it on her favourites list?** Big gain (+30 affinity).
2. **Is it on her hated list?** Big loss (-25 affinity).
3. **Is it hobby-related?** Solid gain (+22 affinity) — below an explicit favourite, above anything generic.
4. **Is it junk?** (dirt, sand, stone, cobweb, bones, poison, scrap) Loss (-20 affinity).
5. **Personality**: `GREEDY` values it more (+25 affinity); `PARANOID` reacts badly (-10 affinity).
6. **Anything else**: small polite gain (+15 affinity).

### Food is a special case

If her hunger is at 70 or below and the gift is edible, she eats it right there instead of putting it away. That restores hunger and health, cancels any starvation, and alters her fun based on her tastes.

Above 70 hunger, food goes back to being just a gift.

### The Baby Item

<div style={{textAlign: 'center'}}>
  <img src="/img/baby_care.png" alt="Baby Item" />
</div>

The <img src="/img/Baby.png" width="24" align="absmiddle"/> **Baby** is initially an item. After some time, it will transform and spawn into a child NPC. (Just make sure you don't leave it inside a chest, unless you want a very confused child spawning in your storage!)

## Marriage

To propose to an NPC, you must gift them a **Wedding Ring**. (One Ring to rule them all... wait, wrong franchise).
The proposal will only be accepted if your relationship with them is at least **80 Romance** and **70 Friendship**. If accepted, the NPC will become your spouse.

![Wedding Ring](/img/WeddingRing.png)

## Talking with AI

The mod can route conversation through a generative AI so replies are written on the fly instead of picked from a list. It has to be enabled in the server config — see
[Generative AI](/admin/generative-ai).

:::note Only through the panel
AI replies currently work through the interaction panel. Typing in the normal chat always gives the built-in scripted responses, even with AI enabled.
:::
