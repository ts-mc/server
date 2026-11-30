#!/usr/bin/env python3
"""Generate a standalone TEST encounter; never read or write LIVE configuration."""
import argparse
import json
import math
import re
from pathlib import Path
import yaml


def generate(data):
    if data.get('confirmed_in_game') is not True:
        raise ValueError('Confirm all positions in game first; video OCR is insufficient.')
    if not re.fullmatch(r'[A-Za-z0-9_-]{1,48}', data.get('dungeon_id', '')) or data['dungeon_id'] == 'CHANGE_ME':
        raise ValueError('Set the actual MythicDungeons dungeon ID.')
    spawns = data.get('spawns')
    if not isinstance(spawns, list) or not 1 <= len(spawns) <= 6:
        raise ValueError('This test encounter allows 1–6 mobs only.')
    functions = []
    labels = set()
    for spawn in spawns:
        label = spawn.get('label')
        if not isinstance(label, str) or not label or label in labels:
            raise ValueError('Every spawn needs a unique non-empty label.')
        labels.add(label)
        mob = spawn.get('mob')
        if mob not in ('TSXMAS_FrostGuard', 'TSXMAS_IceArcher'):
            raise ValueError('Unknown draft mob ID.')
        coords = {}
        for key, limit in [('x', 29999984), ('y', 2048), ('z', 29999984), ('yaw', 360)]:
            value = spawn.get(key, 0 if key == 'yaw' else None)
            if type(value) not in (float, int) or not math.isfinite(value) or abs(value) > limit:
                raise ValueError(f'{label}: invalid {key}; enter a confirmed finite coordinate.')
            coords[key] = float(value)
        functions.append({
            '==': 'net.playavalon.mythicdungeons.dungeons.functions.FunctionSpawnMythicMob',
            'mob': mob, 'delay': 0, 'levelString': '1', 'interval': 0,
            'targetType': {'==': 'net.playavalon.mythicdungeons.api.parents.FunctionTargetType', 'value': 'NONE'},
            'location': {'==': 'org.bukkit.Location', **coords, 'pitch': 0.0},
            'trigger': {
                '==': 'net.playavalon.mythicdungeons.dungeons.triggers.TriggerDistance',
                'delayTicks': 40, 'forEachPlayer': False, 'count': 1,
                'allowRetrigger': False, 'radius': 6.0, 'conditions': []
            },
            'maxCount': 1, 'yaw': coords['yaw']
        })
    return {'Version': 1, 'Functions': functions}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('placements', type=Path)
    parser.add_argument('output', type=Path, help='A NEW standalone draft YAML file')
    args = parser.parse_args()
    # Keep output inside this inactive project folder, never plugin/runtime paths.
    root = Path(__file__).resolve().parent
    target = args.output.resolve()
    if not target.is_relative_to(root) or target.suffix not in ('.yml', '.yaml'):
        parser.error('Output must be a YAML file inside the mythic-draft folder.')
    try:
        data = generate(json.loads(args.placements.read_text()))
        with target.open('x') as handle:
            handle.write('# TEST ENCOUNTER ONLY. Review and test on an isolated dungeon copy.\n')
            yaml.safe_dump(data, handle, sort_keys=False)
    except (ValueError, OSError) as error:
        parser.exit(1, f'{error}\n')
    print(f'Created {len(data["Functions"])} one-shot spawns: {target.name}')


if __name__ == '__main__':
    main()
