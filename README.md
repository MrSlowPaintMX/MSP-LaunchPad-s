# MSP-LaunchPads

MSP-LaunchPads is a lightweight, configurable launch-pad plugin for Paper and Spigot 1.21.x servers. Administrators can turn pressure plates into persistent launch pads with individual direction, power and cooldown settings.

The project is open source, DRM-free and distributed under the MIT License.

## Features

- Persistent named launch pads stored in `pads.yml`
- Direction captured from the administrator's facing direction
- Individual horizontal and vertical power
- Individual cooldowns
- Automatic fall-damage cancellation after every successful launch
- Configurable particles, sounds and action-bar feedback
- Pressure-plate material allowlist
- Protection from breaking, pistons and explosions
- Enable or disable pads without deleting them
- Tab completion and granular permissions
- Public service API and cancellable activation event
- No required dependencies

## Requirements

- Paper or Spigot 1.21.x
- Java 21

The release is compiled against Paper 1.21.11 while using APIs available to both current Paper and Spigot servers.

## Installation

1. Stop the server.
2. Put `MSP-LaunchPads-1.0.2.jar` in the `plugins` directory.
3. Start the server.
4. Edit `plugins/MSP-LaunchPads/config.yml` and `messages.yml` if needed.
5. Run `/launchpad reload` after editing files.

## Quick start

1. Place an allowed pressure plate.
2. Stand on it.
3. Look toward the destination.
4. Run `/launchpad create spawn`.
5. Walk off the pressure plate and step onto it again.

The pad launches players in the direction you were facing when it was created.

## Commands

| Command | Description |
| --- | --- |
| `/launchpad help` | Display the command guide. |
| `/launchpad create <name>` | Create a pad beneath the player. |
| `/launchpad remove <name>` | Remove a registered pad. |
| `/launchpad setpower <name> <horizontal> <vertical>` | Change launch power. |
| `/launchpad setdirection <name>` | Capture the player's current facing direction. |
| `/launchpad setcooldown <name> <seconds>` | Set an individual cooldown. |
| `/launchpad enable <name>` | Enable a pad. |
| `/launchpad disable <name>` | Disable a pad. |
| `/launchpad test <name>` | Launch the command sender using a pad's settings. |
| `/launchpad info <name>` | Display all settings for one pad. |
| `/launchpad list` | List registered pads. |
| `/launchpad reload` | Reload configuration, messages and pad data. |

Aliases: `/launchpads`, `/mspad`.

## Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `msplaunchpads.use` | Everyone | Activate launch pads. |
| `msplaunchpads.admin` | OP | All administrative permissions. |
| `msplaunchpads.admin.create` | OP | Create pads. |
| `msplaunchpads.admin.remove` | OP | Remove pads. |
| `msplaunchpads.admin.edit` | OP | Edit pad settings. |
| `msplaunchpads.admin.test` | OP | Test pads. |
| `msplaunchpads.admin.list` | OP | List and inspect pads. |
| `msplaunchpads.admin.reload` | OP | Reload plugin files. |

## Files

- `config.yml`: global launch behavior, allowed materials, protection and effects
- `messages.yml`: every player-facing message
- `pads.yml`: generated persistent pad definitions

See [`docs/CONFIGURATION.md`](docs/CONFIGURATION.md) for the complete configuration reference.

## Developer API

MSP-LaunchPads registers `MSPLaunchPadsAPI` through Bukkit's services manager. Other plugins can inspect pads, launch players and listen for `LaunchPadActivateEvent`.

See [`docs/INTEGRATION_API.md`](docs/INTEGRATION_API.md) for examples.

## Building from source

```bash
mvn clean verify
```

The resulting plugin is written to `target/MSP-LaunchPads-1.0.2.jar`. GitHub Actions performs the same verification for every push and pull request.

## Support and bug reports

When reporting an issue, include:

- Server software and exact version
- Java version
- MSP-LaunchPads version
- Relevant console error
- Steps required to reproduce the problem

## License

Copyright (c) 2026 MrSlowPaint. Licensed under the [MIT License](LICENSE.txt).
