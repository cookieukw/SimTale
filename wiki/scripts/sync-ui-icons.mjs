import { copyFileSync, mkdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, resolve } from "node:path";

const scriptDir = dirname(fileURLToPath(import.meta.url));
const repoRoot = resolve(scriptDir, "../..");
const sourceDir = resolve(repoRoot, "src/main/ui-icons/svg/color");
const outputDir = resolve(repoRoot, "wiki/static/img/ui-icons");

// Keep the wiki on the mod's SVG source files instead of maintaining hand-copied variants.
const icons = [
  "bed",
  "sleep",
  "location",
  "storage-chest",
  "hunger",
  "energy",
  "eat",
  "chat",
  "popcorn",
  "bathtub",
  "traits",
  "like",
  "dislike",
  "mood-happy",
  "profession",
  "profession-unemployed",
  "profession-miner",
  "profession-farmer",
  "profession-fisherman",
  "profession-lumberjack",
  "profession-guard",
  "profession-explorer",
  "profession-builder",
  "profession-hunter",
  "joke",
  "flirt-heart",
  "gift",
  "insult",
  "follow",
  "relationship",
  "family",
  "pregnancy",
  "children",
  "guide-book",
  "merchant-stall",
  "coin-stack",
];

mkdirSync(outputDir, { recursive: true });
for (const name of new Set(icons)) {
  copyFileSync(resolve(sourceDir, `${name}.svg`), resolve(outputDir, `${name}.svg`));
}
console.log(`Synced ${new Set(icons).size} SimTale UI SVGs into wiki/static/img/ui-icons.`);
