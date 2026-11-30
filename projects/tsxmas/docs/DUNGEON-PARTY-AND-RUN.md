# Christmas dungeon party and run setup

`/xmas dungeon` opens the party and run controls. Players can create a party,
invite or accept an invitation, inspect members, transfer leadership, kick,
leave, disband, queue, ready, cancel the ready check, and leave a run. Party
creation works before a dungeon map is installed.

The intended run is **8 players maximum, 50 waves maximum**. The Christmas
plugin enforces the party cap and rejects wave score callbacks beyond 50. When
the MythicDungeons map is ready, set its `Requirements.MaxPartySize` to 8 and
connect the wave 50 clear to a **Finish Dungeon** function. That function must
end the instance and emit `PlayerFinishDungeonEvent`; the plugin does not
invent wave progression or modify the map. Set `competition.mythicdungeons-id`
to the map's exact ID in the active TSXMAS config before allowing queueing.
The wave script should call `tsxmas wave <player> start` on entry and
`tsxmas wave <player> <cleared-wave>` in order after each cleared wave. The
plugin rejects skipped waves and values beyond 50.

MythicDungeons owns instances. For a second simultaneous run, configure its
instance limit and map capacity after the second map or instance space is
ready. A second world folder alone does not create a second instance.

Every player who dies in the configured run or completes it receives a two
hour entry cooldown. Queueing through `/xmas dungeon` checks every party
member; direct MythicDungeons entry is removed on start while a cooldown is
active. Completion once per run awards **40 Christmas tokens, 250 XP, and one
Ice Dungeon Trophy amethyst shard**. Rewards are held until the player leaves
the instance so inventory restoration cannot erase them. A normal leave has
no cooldown or completion reward.

The active `plugins/TSXMAS/config.yml` and `rewards.yml` must be deployed
together with the new JAR. Test party commands, the 8 player cap, wave 50
finish, death and win cooldowns, and reward delivery in game before opening
the map to players.
