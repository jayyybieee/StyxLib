# Getting started on NeoForge

The `main` branch uses Minecraft 1.21.1, NeoForge 21.1.268 or later in the 21.1 series, and JDK 21. For Fabric, use the [1.21.1 branch](https://github.com/jayyybieee/StyxLib/tree/1.21.1).

## Add the Gradle dependency

Run `sh ./gradlew publishToMavenLocal` from the StyxLib checkout. In Windows PowerShell, use `.\gradlew.bat publishToMavenLocal`. Add the following to your mod's ModDevGradle build.

```groovy
repositories {
    mavenLocal()
}

dependencies {
    implementation 'io.github.jayyybieee.styxlib:styxlib:1.0.0'
}
```

## Declare the dependency for players

Add this entry to `META-INF/neoforge.mods.toml`, replacing `examplemod` with your mod ID. Distribute StyxLib as a separate mod JAR. Install it on both sides for a mod that runs on the client and server.

```toml
[[dependencies.examplemod]]
modId = "styxlib"
type = "required"
versionRange = "[1.0.0,2.0.0)"
ordering = "NONE"
side = "BOTH"
```

## Connect your first workstation

1. In your client interaction hook, open a station session for a block your mod recognizes. Keep its camera transition, current grab, and visual state with that session.
2. In your camera hook, apply the focus pose. In the world render hook, draw the tools and capture the camera origin and matrices used by the interaction.
3. In your input hook, pick a rendered handle and update the dragged pose. The [workstation interaction recipe](workstation-interactions.md) shows the coordinate conversions and grab lifecycle.
4. When a gesture changes an item or recipe, send the action through your mod's networking. Validate the station, player, item, and action on the server before changing inventory or persistent state.
5. Clear the grab and transient effects when the player leaves the station, changes world, or loses access to the block.

The shared API is in `io.github.jayyybieee.styxlib.api`. Camera, cursor, and rendering hooks belong in client code. Your mod owns its station state, rendering hooks, networking, and gameplay validation.

## Try it in game

Open the station, grab a handle near one end, and drag across the work area. Check that the same point follows the cursor. Resize the window or change GUI scale and pick the handle again. While still dragging, leave the station and reopen it. The camera and input should return to the player, and the new session should start with the tool released.

See Immersive Alchemy's [cauldron implementation](https://github.com/jayyybieee/immersive-alchemy/blob/main/common/src/main/java/io/github/jayyybieee/immersivealchemy/client/StirringFocus.java) for a working station.

## Build from source

Run `sh ./gradlew check` to run the simulation checks without launching Minecraft. Run `sh ./gradlew build` to also package the NeoForge mod JAR in `build/libs/`. In Windows PowerShell, use `.\gradlew.bat`.

The Java API lives in [`src/main/java`](../src/main/java/io/github/jayyybieee/styxlib/api).
