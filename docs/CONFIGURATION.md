# Configuration reference

MSP-LaunchPads creates three files in `plugins/MSP-LaunchPads`:

- `config.yml` contains global behavior.
- `messages.yml` contains player-facing text.
- `pads.yml` stores registered pads and should normally be managed with commands.

Run `/launchpad reload` after editing configuration files.

## Launch defaults

```yaml
launch:
  require-permission: true
  default-horizontal-power: 2.2
  default-vertical-power: 1.05
  default-cooldown-seconds: 2.5
  ignored-game-modes:
    - SPECTATOR
```

- `require-permission`: requires `msplaunchpads.use` to activate pads.
- `default-horizontal-power`: horizontal velocity assigned to newly created pads. Valid range: `0` to `10`.
- `default-vertical-power`: upward velocity assigned to newly created pads. Valid range: `0` to `5`.
- `default-cooldown-seconds`: delay before the same player can reuse the same pad. Valid range: `0` to `300`.
- `ignored-game-modes`: players in these modes do not activate pads.

Every successful launch automatically cancels its landing fall damage. This safety behavior has no timeout and cannot be disabled per pad. The obsolete `default-prevent-fall-damage`, `fall-protection-seconds` and stored `prevent-fall-damage` values from 1.0.0 are safely ignored.

Changing a default does not modify existing pads. Use the administration commands for existing definitions.

## Allowed materials

```yaml
creation:
  allowed-materials:
    - LIGHT_WEIGHTED_PRESSURE_PLATE
    - STONE_PRESSURE_PLATE
```

The block beneath an administrator must match this list when a pad is created. Use Bukkit material names. An empty list permits any block.

## Block protection

```yaml
protection:
  protect-pad-blocks: true
```

When enabled, registered pad blocks are protected from manual breaking, pistons and explosion block damage. Remove a registration with `/launchpad remove <name>` before changing the block.

## Particles

```yaml
effects:
  particles:
    enabled: true
    type: CLOUD
    count: 20
    offset: 0.35
    extra: 0.03
```

- `type`: Bukkit particle name.
- `count`: particles spawned per activation.
- `offset`: horizontal random spread.
- `extra`: particle-specific speed or extra data value.

An invalid particle disables particle effects and writes a warning to the console.

## Sound

```yaml
effects:
  sound:
    enabled: true
    type: ENTITY_BREEZE_WIND_BURST
    volume: 1.0
    pitch: 1.1
```

Use a current Bukkit sound name. Pitch is limited to the valid server range.

## Action bar

```yaml
effects:
  action-bar:
    enabled: true
    message: '&b&lLAUNCH!'
```

Messages use legacy ampersand color codes to preserve compatibility with both supported server implementations.

## Pad storage

A generated pad entry resembles the following:

```yaml
pads:
  spawn:
    world: world
    x: 10
    y: 64
    z: -5
    direction:
      x: 0.0
      z: 1.0
    horizontal-power: 2.2
    vertical-power: 1.05
    cooldown-millis: 2500
    enabled: true
```

Pad names are lowercase and may contain letters, numbers, underscores and hyphens. The maximum length is 32 characters.

Back up `pads.yml` before editing it manually. Invalid or duplicate entries are skipped with a console warning.
