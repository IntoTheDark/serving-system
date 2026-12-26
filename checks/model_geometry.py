"""Audit axis-aligned Harvest models, including editable Blockbench projects."""
import base64
import itertools
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1]
models = root / 'models'
atlas = (models / 'textures/harvest.png').read_bytes()
meals = ['fried_rice_bowl'] + (root / 'tools/meals.txt').read_text().splitlines()
trays = ['small_tray', 'medium_tray', 'large_tray']


def check_geometry(path, boxes):
    connected = [set() for _ in boxes]
    for i, box in enumerate(boxes):
        assert all(0 <= a < b <= 16 for a, b in zip(box['from'], box['to'])), (path, i)
        assert len(box['faces']) == 6
        for face in box['faces'].values():
            assert face['texture'] == '#harvest' and all(0 <= u <= 16 for u in face['uv'])
    for i, j in itertools.combinations(range(len(boxes)), 2):
        a, b = boxes[i], boxes[j]
        overlap = [min(a['to'][k], b['to'][k]) - max(a['from'][k], b['from'][k]) for k in range(3)]
        assert min(overlap) <= 0, (path, 'overlap', i, j)
        if min(overlap) == 0 and overlap.count(0) == 1:
            connected[i].add(j)
            connected[j].add(i)
    reached = set()
    pending = [0]
    while pending:
        index = pending.pop()
        reached.add(index)
        pending.extend(connected[index] - reached)
    assert len(reached) == len(boxes), (path, 'disconnected', set(range(len(boxes))) - reached)


for name in meals + trays:
    empty = []
    states = []
    for suffix in (['_leftovers', '_stage1', '_stage2', '_stage3', ''] if name in meals else ['']):
        path = models / (name + suffix + '.json')
        elements = json.loads(path.read_text())['elements']
        check_geometry(path, elements)
        if suffix == '_leftovers':
            empty = elements
        assert elements[:len(empty)] == empty and elements not in states, path
        states.append(elements)
    project = (models / 'trays' if name in trays else models) / (name + '.bbmodel')
    source = json.loads(project.read_text())
    assert base64.b64decode(source['textures'][0]['source'].split(',')[1]) == atlas, project
    for part, cube in zip(elements, source['elements'], strict=True):
        assert all(part[key] == cube[key] for key in ('from', 'to')), project
        for side, face in part['faces'].items():
            mapped = cube['faces'][side]
            assert mapped['texture'] == 0 and mapped['uv'] == face['uv'], project
print(f'Passed {len(meals)*5 + len(trays)} models and {len(meals)+len(trays)} projects')
