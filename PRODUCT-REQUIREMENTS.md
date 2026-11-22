# Events server requirements

Players on Java and Bedrock need to join the same Events community, open the player menu and enter a configured minigame. Staff need separate administrative commands and a reproducible way to review configuration changes.

- Keep the normal BlueArcade3 games and their module IDs aligned with [GAMES.md](GAMES.md). Preserve the player entry point `/ts` and staff entry point `/tsa`.
- Preserve Floodgate authentication, configured Bedrock item handling and the existing credits and XP reward flow.
- Keep TSXMAS seasonal activities independent of normal minigames. Operators should be able to review and stage a seasonal change using the project-specific runbook.

For gameplay changes, exercise the affected join, game and return path with the appropriate player permissions. Record which client editions and reward paths were checked.
