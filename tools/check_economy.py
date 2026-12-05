#!/usr/bin/env python3
"""Guard the lossless SimTale bar/coin conversion recipes."""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/Server/Item/Recipes"

expected = {
    "SimTale_Coin_Copper_Recipe.json": ("Ingredient_Bar_Copper", 1, "SimTale_Coin", 100),
    "SimTale_Coin_Copper_Bar_Exchange_Recipe.json": ("SimTale_Coin", 100, "Ingredient_Bar_Copper", 1),
    "SimTale_Coin_Thorium_Recipe.json": ("Ingredient_Bar_Thorium", 1, "SimTale_Coin_Thorium", 100),
    "SimTale_Coin_Thorium_Bar_Exchange_Recipe.json": ("SimTale_Coin_Thorium", 100, "Ingredient_Bar_Thorium", 1),
    "SimTale_Coin_Gold_Recipe.json": ("Ingredient_Bar_Gold", 1, "SimTale_Coin_Gold", 10),
    "SimTale_Coin_Gold_Bar_Exchange_Recipe.json": ("SimTale_Coin_Gold", 10, "Ingredient_Bar_Gold", 1),
}

errors = []
for filename, (input_id, input_qty, output_id, output_qty) in expected.items():
    path = ROOT / filename
    if not path.exists():
        errors.append(f"missing recipe: {filename}")
        continue
    data = json.loads(path.read_text())
    actual_input = data.get("Input", [{}])[0]
    actual_output = data.get("PrimaryOutput", {})
    if (actual_input.get("ItemId"), actual_input.get("Quantity"),
            actual_output.get("ItemId"), actual_output.get("Quantity")) != (
                input_id, input_qty, output_id, output_qty):
        errors.append(f"wrong conversion in {filename}")

if errors:
    print("Economy validation failed:\n- " + "\n- ".join(errors))
    sys.exit(1)
print("Economy conversions verified: copper, thorium and gold are lossless")
