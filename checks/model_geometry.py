"""Check shared container geometry, textures, meal stages and Blockbench projects."""
import base64
import itertools
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1]
models = root / 'models'
meals = ['fried_rice_bowl'] + (root / 'tools/meals.txt').read_text().splitlines()
trays = ['small_tray', 'medium_tray', 'large_tray']


def read(name):
    return json.loads((models / (name + '.json')).read_text())


def check_geometry(path, model, shell):
    boxes = model['elements']
    assert boxes[:len(shell)] == shell, path
    for i, box in enumerate(boxes):
        # The source bottle has a double-sided, zero-depth cutout handle.
        assert all(0 <= a <= b <= 16 for a, b in zip(box['from'], box['to'])), (path, i)
        for face in box['faces'].values():
            assert face['texture'][1:] in model['textures']
            assert all(0 <= u <= 16 for u in face['uv']), path
    # The glass encloses the liquid. Test intersections between food pieces only.
    food = boxes[len(shell):]
    for a, b in itertools.combinations(food, 2):
        overlap = [min(a['to'][k], b['to'][k]) - max(a['from'][k], b['from'][k]) for k in range(3)]
        assert min(overlap) <= 0, (path, 'overlap', a['name'], b['name'])
    if food:
        bottom = dict(bowl=1, plate=2, bottle=1.5)[path.split('_stage')[0].split('_')[-1]]
        assert min(e['from'][1] for e in food) == bottom, path


for name in meals + trays:
    kind = name.rsplit('_', 1)[1]
    shell = read(kind + '_template')['elements'] if name in meals else read(name)['elements']
    states = []
    for suffix in (['_leftovers', '_stage1', '_stage2', '_stage3', ''] if name in meals else ['']):
        model = read(name + suffix)
        elements = model['elements']
        check_geometry(name + suffix, model, shell)
        if suffix == '_leftovers':
            assert elements == shell
        assert elements not in states, name
        states.append(elements)
    project = (models / 'trays' if name in trays else models) / (name + '.bbmodel')
    source = json.loads(project.read_text())
    textures = source['textures']
    for texture in textures:
        png = (models / 'textures' / texture['name']).read_bytes()
        assert base64.b64decode(texture['source'].split(',')[1]) == png, project
    for part, cube in zip(elements, source['elements'], strict=True):
        assert all(part[key] == cube[key] for key in ('from', 'to')), project
        for side, face in part['faces'].items():
            mapped = cube['faces'][side]
            assert textures[mapped['texture']]['id'] == face['texture'][1:], project
            assert mapped['uv'] == face['uv'] and mapped.get('rotation', 0) == face.get('rotation', 0), project
print(f'Passed {len(meals)*5 + len(trays)} models and {len(meals)+len(trays)} projects')
