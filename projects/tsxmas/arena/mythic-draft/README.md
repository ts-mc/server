# Christmas dungeon — inactive draft

Player entrance confirmed by owner: world `dungeon`, XYZ **21.50, 56.00, 11.50**.
Facing and mob locations remain unconfirmed. World name is not necessarily the
MythicDungeons map ID. No LIVE files were changed.

## Video review and confidence

Source: https://youtu.be/Vo-C7GO3vEE. A single remote vidIQ visual-analysis pass
used 25 credits, without local video decoding. Its returned world names and
coordinates were inconsistent; none were adopted. The descriptions below are
remote-review leads, not independently verified frame observations:

- Around 0:36–1:15: gateways/elevated paths. Consider an entrance instruction
  sign and keep spawn pads on a connected, full-block floor behind the doorway.
- Around 2:01–4:00: corridors/chambers. Consider one small encounter at a time;
  avoid trapping players between mobs and the doorway.
- Around 4:01–5:00: elevated slabs/bridges. Test unreachable perches. Archers
  need line of sight and a route players can reach; do not spawn melee mobs on
  decorative slabs, inaccessible ledges, or below the play floor.
- The remote review reported rejected lobby teleports. Local TSXMAS blocks hub
  entry before December 1, a plausible explanation, not a confirmed diagnosis.
- No reliable custom-menu visual evidence was returned. Do not claim a verified
  GUI defect based on the pause-menu description.

## Files and how to use them

- `christmas-mobs.yml`: two restrained MythicMobs definitions, no random spawning.
- `gingerbread-totem.yml`: vanilla totem with festive name/lore; no custom texture.
- `placements.example.json`: survey worksheet. Fill in actual mob positions and
  MythicDungeons map ID, then set confirmed_in_game true. Player spawn is already
  recorded separately; it is NOT used as a mob spawn.
- `generate-spawns.py`: creates a standalone proximity-triggered TEST encounter.
  Requires Python/PyYAML; no network, Java, server start or deployment. Maximum
  six mobs, one-shot per spawn, two-second delay, no repeating spawn timers.

From the repository root:

```sh
python3 projects/tsxmas/arena/mythic-draft/generate-spawns.py \
  projects/tsxmas/arena/mythic-draft/placements.example.json \
  projects/tsxmas/arena/mythic-draft/test-functions.yml
```

It rejects placeholders, non-finite coordinates and overwriting existing output.
Output stays in this draft directory. Its local six-mob limit is not a global
server limit. Each proximity function fires independently; this is not a wave
controller or scoring integration. Test only in an isolated dungeon copy.
Do not overwrite an existing functions.yml with this generated document.

Potential deployment destinations after review: MythicMobs/Mobs and
MythicMobs/Items under plugins; MythicDungeons function entries belong to the
chosen map's functions.yml. The installed 2.1.0 JAR contains the generated
function/trigger class names, but deserialization/gameplay still needs testing.

## One life and gingerbread second chances

Owner rule: one life per player, with a found gingerbread totem granting another
chance in that run. Proposed implementation uses native totem death prevention:
held in either hand, one totem is consumed on a normally lethal hit. Actual death
still eliminates the player; the existing TSXMAS death listener removes their run.
A successful totem save does not start a new run or reset elapsed time.

Before enabling the item:

1. Set the dungeon's lives allowance to one and verify elimination/exit.
2. Define a finite find/loot opportunity, not a farmable recurring reward.
3. Bind item acquisition to the run; use Mythic item identity, not display name.
4. Enforce inventory isolation or explicit run-ID tagging/cleanup. Prevent bringing
   totems from outside, exporting them, storing them, or passing them to another
   run; cover death, exit, logout, reconnect and restart. The YAML alone DOES NOT
   implement these restrictions, and ordinary totems would otherwise work too.
5. Test hand-held activation, inventory-only non-activation, a second lethal hit,
   uninterrupted timing, and cleanup. Totems are not protection from every death
   cause; void/forced-death behavior needs explicit testing.

## Remaining integration work

- Confirm mob pad positions and real MythicDungeons map ID.
- Replace ADA entry with the selected backend, retaining calendar/staff gates.
- Validate run membership using actual dungeon instance identity; do not accept
  arbitrary world-prefix matches. Current TSXMAS requires the exact `dungeon`
  world, which is incompatible with differently named instance worlds.
- Connect run start and completed waves to console callbacks only. Start once,
  credit living eligible participants once, and count only this run's spawned mobs.
- Preserve the existing endless-wave competition design unless the owner changes
  it: six enemies, completion, supplies, roughly fifteen-second rest, next wave.
  The included proximity encounter only verifies mob placement/pathfinding.
- Prevent duplicate callbacks and resuming after death/logout/exit. Restart ends
  an unfinished run. Do not reconnect the old ADA stage YAML to MythicDungeons.
- Keep UI clear: one life; hold the found totem; next-wave timer; remaining enemies;
  /xmas top dungeon; safe exit; precise unavailable/backend-error messages.

## Sources

- [MythicDungeons function YAML](https://wiki.mythiccraft.io/mythicdungeons/Functions-YML)
- [MythicDungeons triggers](https://wiki.mythiccraft.io/mythicdungeons/Triggers)
- [MythicMobs options](https://wiki.mythiccraft.io/mythicmobs/Mobs/Options)
- [MythicMobs items](https://wiki.mythiccraft.io/mythicmobs/Items/Items)

Schemas were consulted as reference; installed-version runtime validation remains
outstanding. No compile, server process, world scan or LIVE modification was run.
