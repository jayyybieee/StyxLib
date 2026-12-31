# Getting started on NeoForge or Fabric

Use Minecraft 1.21.1 and JDK 21 on both loaders. Use NeoForge 21.1.268 or later in the 21.1 series, or Fabric Loader 0.19.5 or later. Install Fabric API if your consuming mod uses it.

## Add the Gradle dependency

From the StyxLib checkout, publish to Maven Local with `sh ./gradlew :neoforge:publishToMavenLocal` or `sh ./gradlew :fabric:publishToMavenLocal`. In Windows PowerShell, use `.\gradlew.bat` in place of `sh ./gradlew`.

Add the dependency to your mod's build file. If the loaders have separate Gradle projects, use the corresponding project.

**NeoForge (ModDevGradle)**

```groovy
repositories {
    mavenLocal()
}

dependencies {
    implementation 'io.github.jayyybieee.styxlib:styxlib-neoforge-1.21.1:1.0.0'
}
```

The NeoForge project also publishes the legacy coordinate `io.github.jayyybieee.styxlib:styxlib:1.0.0`.

**Fabric (Loom)**

```groovy
repositories {
    mavenLocal()
}

dependencies {
    modImplementation 'io.github.jayyybieee.styxlib:styxlib-fabric-1.21.1:1.1.0'
}
```

## Declare the dependency for players

A Gradle dependency gives your development project access to StyxLib. Add loader metadata so a player who is missing the library gets a dependency error on startup. Distribute StyxLib as a separate mod JAR alongside your mod.

**NeoForge** · Add this entry to `META-INF/neoforge.mods.toml`, replacing `examplemod` with your mod ID.

```toml
[[dependencies.examplemod]]
modId = "styxlib"
type = "required"
versionRange = "[1.0.0,2.0.0)"
ordering = "NONE"
side = "BOTH"
```

**Fabric** · Add the `styxlib` entry to the existing `depends` object in `fabric.mod.json`.

```json
{
  "depends": {
    "styxlib": ">=1.1.0 <2.0.0"
  }
}
```

Set the lower bound to the oldest StyxLib version you have tested with the API your mod uses. The example ranges match the versions in this guide. Install the matching loader JAR on both sides for a mod that runs on the client and server.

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

Run `sh ./gradlew check` to run the simulation checks on both loaders without launching Minecraft. Use `sh ./gradlew :neoforge:check` or `sh ./gradlew :fabric:check` to check a single loader. Run `sh ./gradlew build` to package JARs in `neoforge/build/libs/` and `fabric/build/libs/`. In Windows PowerShell, use `.\gradlew.bat`.

Both loaders compile the shared Java API from [`common/src/main/java`](../common/src/main/java/io/github/jayyybieee/styxlib/api).
