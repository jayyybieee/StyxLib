# Workstation interactions

This recipe focuses the camera on a block, picks the handle of a tool, and drags the tool across a horizontal plane. The Java helpers work on both loaders. Call them from your mod's client hooks.

## Frame the workstation

Use `StationCamera.lookingAt` with the desired camera position and aim point in world-space blocks. The result uses Minecraft yaw and pitch in degrees. If the shot can land inside a wall, adjust the camera position with `StationCamera.avoidObstruction` before constructing the pose. For a shot that needs to fit the same work area at several aspect ratios, use `StationCamera.framingFov` to compute a vertical field of view in degrees.

Keep one `StationCamera.Transition` with the client session. Call `focus(true, nowSeconds)` on entry and `focus(false, nowSeconds)` on exit. Blend the normal pose toward the station pose using `amount(nowSeconds)` each frame. Continue sampling during exit so the transition can finish. On a level change or disconnect, discard the session and restore the normal camera and input immediately.

## Drag a tool without changing its rotation

Build a `PointerRay` from the camera origin and camera-relative view and projection matrices that drew the tool. Read the cursor and viewport size in the same units. Use world-space positions for the handle endpoints, the tool origin, and the drag plane. If several handles overlap, compare `SegmentHit.distance()` and pass the nearest hit to `begin`.

```java
import io.github.jayyybieee.styxlib.api.PointerRay;
import io.github.jayyybieee.styxlib.api.SpringMotion;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

final class ToolDrag {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private SpringMotion motion;
    private Vec3 grip;
    private Vec3 gripOffset;
    private Vec3 target;

    void begin(PointerRay.SegmentHit hit, Vec3 toolOrigin) {
        grip = hit.anchor();
        gripOffset = grip.subtract(toolOrigin);
        target = toolOrigin;
        motion = new SpringMotion(toolOrigin, 10);
    }

    Optional<Vec3> update(PointerRay ray, double elapsedSeconds) {
        if (motion == null) {
            return Optional.empty();
        }

        // A ray parallel to the work plane leaves the previous target in place.
        ray.intersectPlane(grip, UP).ifPresent(point -> target = point.subtract(gripOffset));
        return Optional.of(motion.update(target, elapsedSeconds));
    }

    void release() {
        motion = null;
    }
}
```

On mouse-down, build the ray and call `ray.hitSegment(handleStart, handleEnd, radius)`. Begin the drag only when the result is present. Each frame, rebuild the ray and use the position returned by `update` to draw the translated tool. Pass elapsed seconds. On mouse-up or station exit, call `release` and let your mod decide where the tool rests.

The example keeps the tool's orientation fixed. If it can rotate, save the grip in the tool's local coordinates and transform that offset by the current rotation before subtracting it from the cursor point.

## Adapt the gesture

| Goal | API and inputs |
| --- | --- |
| Offer click-to-hold as well as drag-to-release | Pass the cursor position and a monotonic nanosecond clock to `GrabGesture.begin` and `release`. A true result from `release` means the tool stays held after a short click. Call `clear` on the next deliberate release or on station exit. |
| Swing a handle around a hinge | Create a `PivotGrip` from the world-space pivot, original grab point, and plane normal. Intersect each new ray with that plane. `angleDegrees` gives the signed rotation around the normal. Clamp it to your hinge limits before rendering. |
| Guide a tool over the vessel rim | Convert the tool position to vessel-local block coordinates, then pass it and the local floor height to `BasinConstraint.constrain`. Use the constrained position for drawing and contact checks. |
| Detect a fast tool brushing a floating ingredient | Pass the start and end positions and the radii for both objects to `SweptContact.circles`. The result gives the first impact as a fraction of the step. Pass elapsed seconds if you need relative velocity in blocks per second. |
| Animate an item toss | Construct an `ItemFlight` from the start and landing positions, duration in seconds, and arc height in blocks. Sample `position(elapsed)` to render the item. |

Immersive Alchemy connects these pieces to its own tool models and interaction state in [StirringFocus](https://github.com/jayyybieee/immersive-alchemy/blob/1.20.1/common/src/main/java/io/github/jayyybieee/immersivealchemy/client/StirringFocus.java).
