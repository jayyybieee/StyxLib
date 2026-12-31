<p align="center">
  <img src="docs/styxlib-logo.png" width="160" alt="StyxLib logo: a dark river winding into a yellow moon">
</p>

<h1 align="center">StyxLib</h1>

<p align="center">
  A Minecraft library for hands-on workstations. Focus the camera on a block and work with tools and liquids directly in the world.
</p>

<p align="center">
  <a href="https://github.com/jayyybieee/StyxLib/tree/1.20.1"><img src="https://img.shields.io/badge/Forge-1.20.1-496470" alt="Forge for Minecraft 1.20.1"></a>
  <a href="https://github.com/jayyybieee/StyxLib/tree/1.21.1"><img src="https://img.shields.io/badge/NeoForge-1.21.1-c1642e" alt="NeoForge for Minecraft 1.21.1"></a>
  <a href="https://github.com/jayyybieee/StyxLib/tree/1.21.1"><img src="https://img.shields.io/badge/Fabric-1.21.1-786b53" alt="Fabric for Minecraft 1.21.1"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-4665a5" alt="MIT License"></a>
</p>

<p align="center">
  <a href="https://github.com/jayyybieee/immersive-alchemy"><img src="docs/showcase/potion-brewing.webp" width="640" alt="A player stirs ingredients into a cauldron, then fills and corks a potion"></a>
</p>

<p align="center"><em>The cauldron of Immersive Alchemy built with StyxLib</em></p>

## Features

- **Station camera** — Ease into a close-up and back out again, even when the player interrupts the transition. Adjust the framing for the viewport or move the camera clear of a wall.
- **World-space picking** — Use the rendered camera matrices to find the tool handle under the cursor. Compare hit depths when handles overlap.
- **Tool handling** — Support click-to-hold and drag-to-release, smooth a tool's motion, pivot it at its grip, or guide it over a vessel rim. Detect contact with floating objects during fast strokes.
- **Liquid simulation** — Stir currents, mix pigments, and draw ripples and wakes. Sample the surface to keep floating ingredients aligned with the rendered liquid.
- **Pouring** — Measure how much liquid moves between vessels and draw a tapered stream along a gravity-shaped arc.
- **Particles and inventory** — Draw animated, depth-sorted particles around the station and lay out a centered inventory strip with mouse picking.

## Quick start

### Add StyxLib to your mod

Check out the branch for your Minecraft version and loader. The [Getting started guide](docs/getting-started.md) for that checkout gives the exact Gradle dependency, Maven Local command, and loader metadata.

| Branch | Minecraft | Loader | Java |
| --- | --- | --- | --- |
| [`main`](https://github.com/jayyybieee/StyxLib/tree/main) | 1.21.1 | NeoForge 21.1.268+ | 21 |
| [`1.21.1`](https://github.com/jayyybieee/StyxLib/tree/1.21.1) | 1.21.1 | NeoForge 21.1.268+ or Fabric Loader 0.19.5+ | 21 |
| [`1.20.1`](https://github.com/jayyybieee/StyxLib/tree/1.20.1) | 1.20.1 | Forge 47.4.32 or later in the 47.x series | 17 |

### Focus on a workstation

Keep one transition per client session. Call `focus(true, nowSeconds)` on the transition when the station opens and `focus(false, nowSeconds)` when it closes. The camera and station positions below are in world-space blocks.

```java
import io.github.jayyybieee.styxlib.api.StationCamera;

// Store this with the client session.
StationCamera.Transition focus = new StationCamera.Transition(0.25);

// In your camera hook, use the same clock as the open and close callbacks.
StationCamera closeUp = StationCamera.lookingAt(closeUpPosition, stationCenter);
StationCamera pose = normalCamera.blend(closeUp, focus.amount(nowSeconds));
```

Apply `pose` through your camera hook. Then use the resulting render matrices to pick a tool.

### Pick up a tool

Pass the camera origin and camera-relative matrices used to render the tool. The cursor and viewport size must share the same units. The handle endpoints and pick radius are in world-space blocks.

```java
import io.github.jayyybieee.styxlib.api.PointerRay;
import java.util.Optional;

PointerRay ray = PointerRay.fromRenderMatrices(
        cameraOrigin, view, projection, mouseX, mouseY, viewportWidth, viewportHeight);
Optional<PointerRay.SegmentHit> hit = ray.hitSegment(handleStart, handleEnd, 0.06);
```

On mouse-down, take the closest hit and save its `anchor()` relative to the tool. As the player drags, intersect the pointer ray with a work plane and move the tool so that the same point follows the cursor. See [Workstation interactions](docs/workstation-interactions.md) for a complete drag example and a link to the cauldron implementation.

## Developer docs

| Guide | What it covers |
| --- | --- |
| [Getting started](docs/getting-started.md) | Loader setup, dependency metadata, and source build commands for this branch. |
| [Workstation interactions](docs/workstation-interactions.md) | Camera focus, pointer picking, tool dragging, pivots, and contact. |
| [Liquid simulation](docs/liquid-simulation.md) | Stir a vessel, mix pigment, sample waves, and draw a stream between vessels. |
| [Particles and inventory](docs/particles-and-inventory.md) | Spawn a steam effect and lay out a clickable station hotbar. |

## Installation

Put the StyxLib JAR for your Minecraft version and loader in the `mods` folder alongside the mod that requires it. For multiplayer, install both mods on the server and every client.

## License

StyxLib's original code is available under the [MIT License](LICENSE). The [NeoForge template](TEMPLATE_LICENSE.txt) retains its MIT license.
