# Release notes

## 1.1.0

Port StyxLib to Minecraft 1.20.1 on Forge 47.4.32 or later in the 47.x series. Requires Java 17. The API signatures used by Immersive Alchemy are unchanged.

ForgeGradle projects can use `io.github.jayyybieee.styxlib:styxlib-forge-1.20.1:1.1.0` with `fg.deobf`.

## 1.0.0

First public release for Minecraft 1.21.1 on NeoForge 21.1.268 or later in the 21.1 series. Requires Java 21.

- Focus the camera on a workstation and pick tools from their rendered positions.
- Drag, pivot, and throw objects with reusable motion and collision primitives.
- Simulate vessel currents, waves, pigment mixing, and tool wakes. Track transfers between vessels and render a pouring stream.
- Render scene-local particles and lay out inventory strips with pointer picking.

This release keeps the Java API from the 0.6.0 development version. Update the Gradle dependency and NeoForge version range when migrating.
