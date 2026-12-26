"""Generate registrations and variants from an append-only list of model names."""
import json
import re
import zipfile
from pathlib import Path


def generate(assets, outputs):
    names = Path('tools/meals.txt').read_text().splitlines()
    if len(names) > 63 or len(set(names)) != len(names):
        raise ValueError('Invalid meal IDs')
    unknown = {p.stem for p in Path('models').glob('*.bbmodel')} - set(names) - {'fried_rice_bowl'}
    if unknown:
        raise ValueError(f'Append new meals to tools/meals.txt: {unknown}')
    loot = assets.parents[1] / 'data/serving_system/loot_table/blocks'
    languages = {p: json.loads(p.read_text()) for p in (assets/'lang').glob('*.json')}
    with zipfile.ZipFile('libs/FarmersDelight-26.4-3.6.32+refabricated.jar') as fd:
        translations = {p: json.loads(fd.read('assets/farmersdelight/lang/'+p.name)) for p in languages}

    def save(path, value):
        outputs[path] = (json.dumps(value, ensure_ascii=False, indent=2)+'\n').encode()

    calls, ids, widths = [], [], ['BowlGeometry.WIDTH']
    for kind, base in enumerate(names, 1):
        if not re.fullmatch(r'[a-z0-9_]+_(plate|bowl|bottle)', base):
            raise ValueError(base)
        item, vessel = base.rsplit('_', 1)
        source_item = "milk_bottle" if item == "milk" else item
        ids.append(json.dumps(item))
        widths.append(dict(plate='14', bowl='8', bottle='10')[vessel])
        states = {}
        height = 0
        for n, suffix in enumerate(('_leftovers', '_stage1', '_stage2', '_stage3', '')):
            path = assets/'models/block'/(base+suffix+'.json')
            elements = json.loads(outputs[path])['elements']
            height = max(height, max(e['to'][1] for e in elements))
            ref = 'serving_system:block/'+base+suffix
            for turn, direction in enumerate(('north','east','south','west')):
                states[f'facing={direction},servings={n}'] = dict(model=ref, y=90*turn)
            if 0 < n < 4:
                save(assets/f'items/{item}_portion_{n}.json', dict(model=dict(type='minecraft:model', model=ref)))
        save(assets/f'blockstates/{base}.json', dict(variants=states))
        template = (loot/'fried_rice_bowl.json').read_text()
        template = template.replace('fried_rice_bowl', base).replace('farmersdelight:fried_rice', 'farmersdelight:'+source_item)
        if vessel == 'bottle':
            template = template.replace('minecraft:bowl','minecraft:glass_bottle')
        save(loot/(base+'.json'), json.loads(template))
        for p, lang in languages.items():
            title = translations[p].get('item.farmersdelight.'+source_item, item.replace('_',' ').title())
            lang['block.serving_system.'+base] = title
            for n in range(1,4):
                lang[f'item.serving_system.{item}_portion_{n}'] = f'{title} ({n}/4)'
        calls.append(f'        Trays.registerMeal({kind}, "{item}", ModItems.{source_item.upper()}, "{vessel}", {height});')
    for p, lang in languages.items():
        save(p, lang)
    outputs[Path('src/main/java/dev/servingsystem/tray/MealCatalog.java')] = ('''package dev.servingsystem.tray;

import dev.servingsystem.block.BowlGeometry;
import java.util.List;
import vectorwing.farmersdelight.common.registry.ModItems;

// Generated from tools/meals.txt. IDs are part of the world save format.
public final class MealCatalog {
    private MealCatalog() {}
    static final float[] WIDTH = {%s};
    public static float width(int kind) { return WIDTH[kind]; }
    public static List<String> names() {
        return List.of(%s);
    }

    static void register() {
%s
    }
}
''' % (', '.join(widths), ',\n            '.join(ids), '\n'.join(calls))).encode()
