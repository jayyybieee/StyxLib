# Liquid simulation

Give each vessel a current, a pigment field, and a surface. Share the vessel bounds between the simulation, rendered surface, and floating objects.

```java
LiquidBounds bounds = new LiquidBounds(0.75, 0.75);
LiquidProperties properties = LiquidProperties.DEFAULT;
LiquidCurrent flow = new LiquidCurrent(24, bounds, properties);
LiquidPigments pigments = new LiquidPigments(40, properties);
LiquidSurface surface = new LiquidSurface(25, properties);
```

When an ingredient releases pigment, convert its center-relative position in blocks to normalized surface coordinates.

```java
pigments.deposit(bounds.u(ingredientX), bounds.v(ingredientZ), 0.08, 0xD42A36, 0.2);
```

Each update, pass the previous and current tool positions to the current while the tool crosses the liquid. Advance all three simulations with the same elapsed time. Keep advancing after the tool leaves so the current and waves can settle.

```java
flow.stir(previousToolPosition, toolPosition, 0.08, 1);
flow.advance(seconds);
pigments.advance(seconds, flow);
surface.advance(seconds, flow);
```

Sample the same coordinates for the rendered surface and for an object floating at that point.

```java
LiquidSurface.Sample liquid = surface.sample(0.5, 0.5, flow);
LiquidPigments.Sample pigment = pigments.sample(0.5, 0.5);
```

## Coordinates and time

| Value | Convention |
| --- | --- |
| Tool position and stirring radius | Center-relative X/Z in blocks. |
| Wave and pigment position | Normalized U/V from 0 to 1. `LiquidBounds` converts between these and vessel-relative X/Z. |
| Pigment radius and amount | Radius is normalized. Amount is total mass distributed across the affected cells. |
| Surface height | Displacement in blocks from the resting liquid level. |
| Current velocity | Blocks per second. Angular velocity is in radians per second. Positive circulation moves +X toward +Z. |

`LiquidSurface.Sample` includes height, a block-space normal, and horizontal velocity. Reuse the height and normal when placing floating objects. `LiquidPigments.Sample` reports local cell mass and mass-weighted RGB. The `color()` method quantizes that RGB to an integer.

The current and pigment fields step at 60 Hz. Waves step at 120 Hz. Each advance processes at most 0.25 seconds after a stall. Scale continuous pigment deposits by elapsed time. Call `clear()` on all three instances when resetting the vessel.

## Tuning and contact

- Use `LiquidPigments.initialize(color, concentration)` to fill the field uniformly or `depositPath` to release pigment along a path.
- `LiquidProperties` sets damping and diffusion rates per second, wave speed in grid intervals per second, dimensionless tool coupling, and the maximum surface displacement in blocks. The simulation caps diffusion per step for stability.
- Use `SweptContact.circles` for fast-moving tools and floating ingredients. It takes each body's start and end positions and its radius in blocks. The result gives the first impact time as a fraction of the step, a normal from A to B, the contact point, penetration, and B's relative velocity in the X/Z plane. Pass elapsed seconds for velocity in blocks per second. The default returns blocks per step. The bounce and separation helpers apply to B against a driven A.
- `LiquidTrails` tracks scalar disturbances. `SweptContact.circle` handles a sweep against a stationary circle.

## Pour between vessels

Keep one `LiquidTransfer` for a pour. Your mod decides when the spout is over a valid target and how fast liquid should leave the vessel. If one transfer represents 250 mB, advancing at 0.8 portions per second moves up to 200 mB per second.

```java
// Create once when beginning a pour.
LiquidTransfer pour = new LiquidTransfer();

// Update while the pour is active.
double movedFraction = pour.advance(aligned ? 0.8 : 0.0, elapsedSeconds);
double movedMillibuckets = 250 * movedFraction;
```

`advance` returns only the fraction moved during this update. A zero rate pauses the transfer. `complete()` tells you when it has reached the full portion, and `reset()` clears progress before reuse. Validate any real transfer against the server's source amount and destination capacity. If your storage uses whole units, retain the fractional remainder between updates.

For the visual stream, use the world-space spout and landing point to create a `PourArc`. `LiquidMesh.stream` emits quad vertices as pairs of normalized length and circumference coordinates.

```java
PourArc stream = new PourArc(spout, landingPoint, 0.025);
LiquidMesh.stream(12, 6, (t, side) -> {
    Vec3 normal = stream.normal(t, side);
    Vec3 position = stream.point(t).add(normal.scale(stream.radius(t)));
    // Send position, normal, and UVs to your renderer.
});
```

For the vessel itself, `LiquidMesh.cell` emits UVs for each surface quad. Convert the UVs with `LiquidBounds` and add the sampled height to the resting liquid level. Reuse those samples when drawing floating ingredients. A working renderer is available in Immersive Alchemy's [BrewingCauldronRenderer](https://github.com/jayyybieee/immersive-alchemy/blob/1.20.1/common/src/main/java/io/github/jayyybieee/immersivealchemy/client/BrewingCauldronRenderer.java).
