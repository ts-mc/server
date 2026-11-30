# Numbered mob spawn centers — local 1.2.2 source

Not yet deployed. Build the JAR from this source and verify it before deployment.

Stand on the intended dungeon combat floor and run:

```text
/xmas dungeon mobspawn 1
/xmas dungeon mobspawn 2
...
/xmas dungeon mobspawn 70
```

IDs may be sparse; you do not have to fill all 70. Reusing an ID updates its
center. Each saves your current XYZ and facing, not the block you are looking at.
Requires tsxmas.staff and the exact world configured in competition.dungeon-world.
Works before the event opens and independently of competition menu routing.
It does not import worlds, change the player entrance, or spawn any entities.

```text
/xmas dungeon mobspawn list
/xmas dungeon mobspawn check 1
/xmas dungeon mobspawn remove 1
/xmas dungeon mobspawn radius 3
```

Radius is global for the saved centers: default 3, permitted 0–3. A square radius
3 covers 7×7 blocks, including corners. Set radius 2 for the user's 5×5 drawing.
Radius 0 uses only the center block. Candidate positions are block-centered and
at the saved floor height. There is no vertical search into other floors.

The check reports floor clearance in currently loaded chunks only. Full solid
opaque floor plus two air blocks are required. Partial blocks, liquids, magma,
cacti and unloaded chunks are excluded; world borders are respected. This
conservative check is for ordinary two-block-tall mobs. It does not certify
pathfinding, WorldGuard spawn permission, mob collisions, player separation or
large-mob clearance. Recheck at actual spawn time, skip points with no suitable
positions, and add those encounter-specific checks in the wave integration.

Storage: plugins/TSXMAS/dungeon-spawns.yml, created only after the first mutation.
Saves use atomic replacement; malformed existing data is rejected, not erased.
The TSXMAS backup command includes this file when present. Commands reload it
on use, so no restart is needed to update centers after the new build is installed.

## Integration boundary

This change implements authoring and candidate-position lookup. No existing
MythicDungeons or ADA wave script consumes these points yet. Seventy centers are
placement choices, NOT seventy simultaneous mobs. Future waves should pick a
bounded number of centers/candidates and retain the existing mob-count limit.
Instance mapping must be verified against the actual dungeon identity; do not
weaken world validation to an arbitrary prefix match.

## Validation still required

Run `mvn verify` with Java 25 in projects/tsxmas. Added tests cover ID bounds,
coordinate validation, save/update/remove/reload, radius geometry, and refusal
to overwrite malformed data. Then test staff/player permissions, tab completion,
restart persistence, unloaded chunks, slab floors and empty candidate areas on
an isolated server.
