# Working on the Events server

Start with [CONTRIBUTING.md](CONTRIBUTING.md), [OPERATIONS.md](OPERATIONS.md) and [SECURITY.md](SECURITY.md). Locate the plugin that owns the setting before making a targeted change. Preserve owner edits and legacy line endings.

Parse changed YAML, inspect the staged paths and run `git diff --cached --check`. For TSXMAS use Java 25 and Maven 3.9+ and run `mvn verify` from `projects/tsxmas`. The contributing guide includes Python checks and shell syntax checks for the associated tools.

Keep runtime data and credentials outside Git. Merge reviewed settings into an existing installation. Live deployment requires separate authorization. Report build results separately from the gameplay and cross-edition checks actually performed.
