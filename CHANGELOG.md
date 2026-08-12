# Changelog

All notable changes to MSP-LaunchPads are documented here.

## 1.0.2 - 2026-08-10

### Fixed

- Pressure plates are now detected when the player's feet occupy the thin plate block
- Creation no longer checks the support block beneath a valid pressure plate

## 1.0.1 - 2026-08-10

### Changed

- Fall damage is now cancelled automatically after every successful launch
- Protection remains active for long jumps instead of expiring after a fixed timeout
- Removed the per-pad fall-protection toggle and `/launchpad setfall` command

### Compatibility

- Existing 1.0.0 pad files remain compatible; obsolete fall-protection values are ignored

## 1.0.0 - 2026-08-10

### Added

- Persistent launch pads with unique names and locations
- Direction capture based on the administrator's facing direction
- Per-pad horizontal power, vertical power and cooldown
- Per-pad fall-damage protection and enabled state
- Configurable pressure-plate allowlist
- Configurable particle, sound and action-bar effects
- Optional protection from block breaking, pistons and explosions
- Complete administration command with tab completion
- Granular Bukkit permissions
- Public `MSPLaunchPadsAPI` service
- Cancellable `LaunchPadActivateEvent` with mutable velocity
- Paper and Spigot 1.21.x compatibility
- Automated model and integration tests
- GitHub Actions verification workflow
- English configuration, documentation and messages
