# Events server architecture

Paper configuration is versioned at the root and under `config`. Plugin-specific settings and selected sources live under `plugins`. Geyser and Floodgate support Bedrock players. FancyNpcs and FancyHolograms provide paired presentation features.

BlueArcade3 owns normal minigames and their built-in rewards. [GAMES.md](GAMES.md) maps player-facing names to module IDs. The seasonal Maven project under [projects/tsxmas](projects/tsxmas/README.md) has its own logic and operating instructions.

Git stores reviewed configuration and source. Live worlds, databases, installed plugin binaries and credentials belong to the installation. `ts-sync.sh` retrieves a comparison snapshot. Follow [OPERATIONS.md](OPERATIONS.md) for the distinct staging and activation steps.
