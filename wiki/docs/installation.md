---
sidebar_position: 2
title: Installation
---

# Installation

## Requirements

| Item               | Version    | Required                                       |
| ------------------ | ---------- | ---------------------------------------------- |
| Hytale server      | `^0.9.0`   | yes                                            |
| Caskara (database) | `>= 3.0.4` | yes                                            |
| RuneCore           | `>= 1.0.12` | yes — used to apply damage and healing to NPCs |
| Java               | 25         | only to build                                  |

:::info Where these numbers come from
`ServerVersion` and `Dependencies` come from the mod's `manifest.json`. RuneCore provides the NPC
health and damage calls used by SimTale, so both dependency jars must be present.
:::

## Install

1. Put the current SimTale jar, `Caskara.jar` (version 3.0.4 or newer) and `RuneCore-1.0.12.jar` into the server's `Mods/` folder. The current SimTale version is listed in `manifest.json`; its jar name includes that version.
2. Start the server.
3. Join a world and craft your first Immigration Contract.

When the world scan finds newly registered furniture, the server log starts with
`[SimTale] Scan found`. It reports beds, chests, work posts, crops, baths and other registered objects.

## Building from source

```bash
./gradlew deploy
```

The `deploy` task builds the jar and copies it into Hytale's `Mods` folder.

:::warning Close the game before building
The copy is atomic precisely to avoid this, but building with the game closed is still safer.
Hytale watches the `Mods` folder and reloads the mod by itself when the file changes — with an
11 MB jar, a reload fired mid-write produced `ZipException: invalid LOC header` and no NPC loaded
at all.
:::

## Verifying it works

Join the game, craft an **Immigration Contract**, and use it.

If an NPC shows up with a name of its own and a diamond floating above its head (the _plumbob_,
which shows mood), the mod is live.

## Uninstalling

Remove the jar from `Mods`. NPC data stays in the Caskara database; reinstalling brings everyone
back.
