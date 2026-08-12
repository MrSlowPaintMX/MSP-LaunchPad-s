# Testing

Run the complete verification suite with Java 21:

```bash
mvn clean verify
```

The suite covers:

- Name and numeric validation
- Direction normalization and velocity calculation
- Immutable pad setting updates
- Plugin startup and command registration
- Bukkit service API registration
- Pad creation and YAML persistence
- API launching and cooldown enforcement
- Automatic fall-damage cancellation after a launch
- Cancellation through `LaunchPadActivateEvent`

Before publishing a release, also perform a server smoke test:

1. Start the latest supported Paper build with Java 21.
2. Confirm the plugin enables without warnings.
3. Create pads facing north, south, east and west.
4. Test different power and cooldown values.
5. Confirm landing fall damage is always cancelled after a launch, including jumps longer than 12 seconds.
6. Restart the server and confirm every pad remains registered.
7. Run `/launchpad reload` after changing effects.
8. Verify block, piston and explosion protection.
