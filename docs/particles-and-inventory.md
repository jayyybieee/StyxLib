# Particles and inventory

Add short-lived visual feedback and an inventory strip to a workstation. Keep rendering and pointer input on the client.

## Steam above a vessel

Keep one bounded `ParticleField` with the scene. Provide a texture in your mod's resources and reuse the `ParticleStyle` for each emission. The example uses one texture. To animate the sprite, pass the frame textures in playback order.

```java
ParticleField steam = new ParticleField(48);
ParticleStyle steamStyle = new ParticleStyle(
        List.of(ResourceLocation.fromNamespaceAndPath("examplemod", "textures/particle/steam.png")),
        new Vec3(0, 0.10, 0), 0.5, 0.01,
        1.6f, 0.15f, 1.0f, 0xBFFFFFFF, false);
```

Emit from a station event or a timed emission rate. Positions are in blocks, velocities are in blocks per second, and lifetime is in seconds. The radius is in blocks and roll is in degrees. `emit` returns false when the field is full.

```java
steam.emit(steamStyle, steamOrigin, new Vec3(0, 0.15, 0), 1.2f, 0.04f, 0f, seed);
steam.advance(elapsedSeconds);
```

Call `advance` once per scene update, including after emission stops. Render in your world draw hook with the pose stack and buffers for that pass.

```java
ParticleRenderer.render(poseStack, buffers, steam, cameraRotation, viewDirection, packedLight);
```

Use a camera view direction pointing forward in the same coordinate space as the particle positions. If positions are world-space, the pose stack should already account for the camera origin. If positions are station-local, translate the stack to the station first. Clear the field when discarding the scene.

## Pick a slot in the station hotbar

Construct a `HotbarLayout` with the current GUI-scaled viewport, number of slots, slot size, and bottom margin. Use the same layout to draw the items and resolve clicks.

```java
HotbarLayout layout = new HotbarLayout(guiWidth, guiHeight, visibleItems.size(), 20, 12);
for (int slot = 0; slot < visibleItems.size(); slot++) {
    graphics.renderItem(visibleItems.get(slot), layout.x(slot) + 2, layout.y() + 2);
}
int hoveredSlot = layout.slotAt(mouseX, mouseY);
```

Pass GUI-scaled mouse coordinates to `slotAt`. A result of `-1` means the pointer is outside the strip. Keep a mapping from displayed slots to the real inventory entries so the server can validate the selected item.
