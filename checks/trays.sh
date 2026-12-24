#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf -- "$out"' EXIT
javac -d "$out" src/main/java/dev/servingsystem/tray/TrayLayout.java checks/TrayLayoutTest.java
java -cp "$out" dev.servingsystem.tray.TrayLayoutTest
python3 - <<'PY'
import json
from pathlib import Path

assets = Path("src/main/resources/assets/serving_system")
data = Path("src/main/resources/data/serving_system")

def read(path):
    return json.loads(path.read_text(encoding="utf-8"))

def model(ref):
    namespace, path = ref.split(":")
    assert namespace == "serving_system"
    return read(assets / "models" / (path + ".json"))

for size, width, depth in [("small", 6, 6), ("medium", 11, 11), ("large", 16, 11)]:
    name = size + "_tray"
    variants = read(assets / "blockstates" / (name + ".json"))["variants"]
    block = variants["facing=south"]["model"]
    for turn, direction in enumerate(("south", "west", "north", "east")):
        assert variants["facing=" + direction] == {"model": block, "y": turn * 90}
    assert block == read(assets / "items" / (name + ".json"))["model"]["model"]
    base = model(block)["elements"][0]
    assert base["from"] == [8 - width / 2, 0, 8 - depth / 2]
    assert base["to"] == [8 + width / 2, 1, 8 + depth / 2]
    recipe = read(data / "recipe" / (name + ".json"))
    drop = read(data / "loot_table/blocks" / (name + ".json"))["pools"][0]["entries"][0]
    assert recipe["result"]["id"] == drop["name"] == "serving_system:" + name

states = read(assets / "blockstates/fried_rice_bowl.json")["variants"]
for servings in range(5):
    ref = states[f"facing=north,servings={servings}"]["model"]
    if 0 < servings < 4:
        assert ref == read(assets / "items" / f"rice_portion_{servings}.json")["model"]["model"]
    elements = model(ref)["elements"]
    for axis in (0, 2):
        assert min(e["from"][axis] for e in elements) == 1
        assert max(e["to"][axis] for e in elements) == 15
print("Passed tray dimensions, recipes, loot references and all five bowl footprints")
PY
