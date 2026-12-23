#!/usr/bin/env python3
"""Validate SimTale item references and item translation keys."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ITEMS = ROOT / "Server/Item/Items"
LANGUAGES = ROOT / "Server/Languages"

def lang_keys(path: Path) -> set[str]:
    return {
        match.group(1)
        for match in re.finditer(r"^\s*([\w.]+)\s*=", path.read_text(), re.MULTILINE)
    }

locales = {}
for locale_dir in LANGUAGES.iterdir():
    if not locale_dir.is_dir():
        continue
    keys = set()
    general = locale_dir / "general.lang"
    server = locale_dir / "server.lang"
    if general.exists():
        keys.update(lang_keys(general))
    if server.exists():
        # TranslationProperties uses the language asset filename as its namespace:
        # server.lang's "items.X.name" is referenced as "server.items.X.name".
        keys.update(f"server.{key}" for key in lang_keys(server))
    locales[locale_dir.name] = keys
errors: list[str] = []

# SimTale's item definitions live at this level. Nested folders are imported
# RuneCore/vanilla definitions and may intentionally reference Hytale assets
# supplied by the game rather than files bundled by SimTale.
for item_file in ITEMS.glob("*.json"):
    try:
        item = json.loads(item_file.read_text())
    except json.JSONDecodeError as exc:
        errors.append(f"{item_file}: invalid JSON: {exc}")
        continue

    translations = item.get("TranslationProperties", {})
    for field, value in translations.items():
        if not isinstance(value, str) or "." not in value:
            continue  # Literal debug/template names are intentionally allowed.
        for locale, keys in locales.items():
            if value not in keys:
                errors.append(f"{item_file}: {field} '{value}' missing in {locale}/general.lang")

    # Only validate mod-owned paths. Vanilla paths are supplied by Hytale's asset pack.
    for field in ("Icon", "Model", "Texture"):
        value = item.get(field)
        if not isinstance(value, str) or not value.startswith(("Icons/Items/", "Resources/", "Blocks/", "NPC/")):
            continue
        if not (ROOT / "Common" / value).exists() and not (ROOT / "Server" / value).exists():
            errors.append(f"{item_file}: {field} asset does not exist: {value}")

if errors:
    print("Item asset validation failed:")
    print("\n".join(f"- {error}" for error in errors))
    sys.exit(1)

print(f"Item assets and translations verified: {sum(1 for _ in ITEMS.glob('*.json'))} item files")
