# Integration API

MSP-LaunchPads exposes a small read-and-launch API through Bukkit's services manager. No compile-time implementation classes are required beyond the public API package.

## Accessing the API

Add MSP-LaunchPads as a soft dependency or dependency in your plugin descriptor:

```yaml
softdepend: [MSP-LaunchPads]
```

Retrieve the service after both plugins are enabled:

```java
import com.mrslowpaint.launchpads.api.MSPLaunchPadsAPI;
import org.bukkit.Bukkit;

MSPLaunchPadsAPI launchPads = Bukkit.getServicesManager()
        .load(MSPLaunchPadsAPI.class);

if (launchPads == null) {
    getLogger().warning("MSP-LaunchPads is not available.");
    return;
}
```

## Reading pads

```java
launchPads.launchPad("spawn").ifPresent(pad -> {
    getLogger().info(pad.name() + " uses horizontal power " + pad.horizontalPower());
});

launchPads.launchPads().forEach(pad ->
        getLogger().info(pad.name() + " in " + pad.world()));
```

`LaunchPadView` is immutable and contains the pad settings without exposing internal storage objects. Its `preventFallDamage()` compatibility accessor always returns `true` in 1.0.1 and later.

## Launching a player

```java
boolean launched = launchPads.launch(player, "spawn");
```

The normal enabled state, ignored game modes, permission requirement, cooldown and activation event are respected. The method returns `true` only when velocity was applied.

## Activation event

`LaunchPadActivateEvent` is fired immediately before velocity is applied. It is cancellable and its velocity can be changed.

```java
import com.mrslowpaint.launchpads.event.LaunchPadActivateEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class LaunchListener implements Listener {
    @EventHandler
    public void onLaunch(LaunchPadActivateEvent event) {
        if (event.getPlayer().isSneaking()) {
            event.setCancelled(true);
            return;
        }

        event.setVelocity(event.getVelocity().multiply(1.15));
    }
}
```

An event listener must provide a finite velocity. Automatic fall protection and cooldown are only applied after an uncancelled event.

## API stability

Classes under `com.mrslowpaint.launchpads.api` and the activation event form the supported integration surface for the 1.x release line. Internal service, command and storage packages may change between versions.
