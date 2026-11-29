# TheySix Christmas competition

The competition uses Europe/Bucharest time and closes at midnight after December 25. The public entry is /xmas. Competition mode replaces the village menu and old activity commands. The three configured world names are proposed import names. The previous village world, saved progress and server spawn remain on disk.

## Venue setup

Import the owned Winter Countryside hub, Holiday Shopping Hunt Java world and ice arena separately on a test server. Set the safe world spawn for the hub and the hunt. Register physical present blocks as quoted x,y,z triples in competition.presents. Set competition.hill to the lobby hill center. Protect all three worlds and enable player combat only within the intended hill region. Test map command blocks, built-in scoring, inventories and scoreboard effects in isolation before enabling a downloaded adventure map. Protect the hunt entrance against external portals and alternate respawn paths. The plugin gates its travel command and normal teleport entry by date.

## Standings and rewards

| Track | Places | Rule |
| --- | ---: | --- |
| Hunt | 5 | Opens December 24. Unique present blocks, then shortest wall time from first entry to the most recent new find. Leaving, logout and restart do not reset the timer. |
| Ice dungeon | 3 | Highest wave cleared alive, then fastest elapsed run to that wave, including breaks. Death, logout or leaving the world ends eligibility for further waves on that run. |
| Voting | 3 | Most distinct VotifierPlus receipts during December 1–25. Test a genuine online and offline vote before opening. |
| Advent | 3 | Complete an hour each day on December 1–25. Ten-second samples count after recent movement or turning, across the server. Daily rewards enter the reward ledger automatically. First to complete the 25th day wins ties. |
| Lobby KOTH | 1 | Most time as the sole occupant within four blocks horizontally and two vertically of the center, sampled every ten seconds. Contested intervals award nobody. |

All other exact ties use earliest achievement, then UUID. The five GUI boards show raw rankings. /tsxmas roster lists distinct Minecraft winners, rolling duplicates down the later track in the order above. Staff should review the final roster after December 25, verify each winner's DiscordSRV link and grant the Xmas role in Discord. A category with too few eligible finishers reports vacant places. The standings do not create a Discord role or send Discord messages.

## Ice arena

Use AdvancedDungeonArena 8.6.0. Configure a single-life arena in the named ice world, create its level and spawn, and configure the ice_gate mob spawner and ice_cache loot chest with survival supplies. Use the supplied arena/ice_dungeon/stages files and select opening as the start stage. The fight stage spawns six mobs and credits each living player when the wave clears. The chest refills between waves. The rest stage counts down approximately fifteen seconds before repeating. The local repo contains no installed AdvancedDungeonArena JAR. The stage files require validation against the purchased version and actual map.

Verify successive clears, death, contested hill time, duplicate vote delivery, daily reward replay after restart, and two simultaneous hunt players before opening. Record tick times during a full arena wave and while opening standings. The new public placeholder pattern is %tsxmas_top_TRACK_POSITION_name% with score, rank or elapsed in place of name. Elapsed time is in milliseconds.

[AdvancedDungeonArena stages](https://nightexpressdev.com/dungeon-arena/dungeons/features/levels-stages/) · [Script actions](https://nightexpressdev.com/dungeon-arena/dungeons/scripts/actions/)
