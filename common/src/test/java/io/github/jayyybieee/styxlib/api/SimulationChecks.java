package io.github.jayyybieee.styxlib.api;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class SimulationChecks {
    public static void main(String[] args) {
        PointerRay ray = new PointerRay(new Vec3(0, 3, 0), new Vec3(0, -2, 0));
        check(ray.intersectPlane(Vec3.ZERO, new Vec3(0, 1, 0)).orElseThrow().length() < 1e-8, "Plane hit");
        check(ray.grabSegment(new Vec3(-1, 1, 0), new Vec3(1, 1, 0), 0.1).isPresent(), "Handle hit");
        check(ray.grabSegment(new Vec3(-1, 1, 1), new Vec3(1, 1, 1), 0.1).isEmpty(), "Handle miss");

        PointerRay parallel = new PointerRay(Vec3.ZERO, new Vec3(0, 0, 1));
        var front = parallel.hitSegment(new Vec3(0.03, 0, 3), new Vec3(0.03, 0, 1), 0.1).orElseThrow();
        var back = parallel.hitSegment(new Vec3(0, 0, 4), new Vec3(0, 0, 5), 0.1).orElseThrow();
        check(front.distance() < back.distance() && front.anchor().z == 1, "Overlapping parallel handles sort by depth");
        check(parallel.grabSegment(new Vec3(0.03, 0, 3), new Vec3(0.03, 0, 1), 0.1)
                        .orElseThrow().equals(front.anchor())
                && Math.abs(front.distance() - (1 - Math.sqrt(0.1 * 0.1 - 0.03 * 0.03))) < 1e-9,
                "Anchor-only picking matches the capsule hit");
        GrabGesture gesture = new GrabGesture();
        gesture.begin(10, 10, 0);
        check(gesture.release(12, 12, 100_000_000, true) && gesture.latched(), "Click latches");
        gesture.clear();
        gesture.begin(10, 10, 0);
        check(!gesture.release(20, 10, 100_000_000, true) && !gesture.held(), "Drag releases");

        PivotGrip grip = new PivotGrip(Vec3.ZERO, new Vec3(-1, 1, 0), new Vec3(0, 0, 1));
        check(Math.abs(grip.angleDegrees(new Vec3(0, 1.41421356, 0)) + 45) < 1e-6, "Anchored pivot rotation");
        LiquidTransfer transfer = new LiquidTransfer();
        transfer.advance(0.5, 1);
        transfer.advance(0, 2);
        check(Math.abs(transfer.fraction() - 0.5) < 1e-8, "Transfer pauses");
        transfer.advance(2, 1);
        check(transfer.complete() && transfer.remaining() == 0, "Transfer caps at one portion");
        PourArc pour = new PourArc(new Vec3(0, 1, 0), Vec3.ZERO, 0.02);
        check(pour.point(0).equals(new Vec3(0, 1, 0)) && pour.point(1).equals(Vec3.ZERO), "Stream joins vessels");
        check(pour.radius(1) < pour.radius(0) && pour.tangent(0.5).y < 0, "Gravity stream tapers");

        Vec3 target = new Vec3(1, 2, 3);
        SpringMotion a = new SpringMotion(Vec3.ZERO, 4);
        SpringMotion b = new SpringMotion(Vec3.ZERO, 4);
        a.update(target, 0.5);
        for (int i = 0; i < 50; i++) b.update(target, 0.01);
        check(a.position().distanceTo(b.position()) < 1e-9, "Spring frame invariance");
        check(a.position().distanceTo(target) < 0.001, "Spring convergence");

        LiquidSurface surface = new LiquidSurface(25);
        surface.impulse(0.5, 0.5, 0.1, 1);
        surface.advance(0.1);
        check(Math.abs(surface.height(0.5, 0.5)) > 1e-5, "Liquid responds");
        check(Math.abs(surface.height(0.65, 0.5)) > 1e-5, "Liquid propagates");
        check(surface.height(0, 0.5) == 0, "Pinned edge");
        for (int i = 0; i < 600; i++) surface.advance(1.0 / 60);
        check(Math.abs(surface.height(0.5, 0.5)) < 0.0001, "Liquid settles");
        LiquidCurrent current = new LiquidCurrent();
        current.advance(new Vec3(0.2, 0, 0), new Vec3(-1, 0, 0), 0.3);
        check(current.angularVelocity() == 0, "Radial motion does not start circulation");
        current.advance(new Vec3(0.2, 0, 0), new Vec3(0, 0, 1), 0.3);
        check(current.angularVelocity() > 0 && current.velocityAt(0.2, 0).z > 0, "Positive circulation");
        for (int i = 0; i < 30; i++) current.advance(new Vec3(0.2, 0, 0), new Vec3(0, 0, -1), 0.02);
        check(current.angularVelocity() < 0 && current.velocityAt(0.2, 0).z < 0, "Reversed circulation");
        for (int i = 0; i < 600; i++) current.advance(Vec3.ZERO, Vec3.ZERO, 0.02);
        check(Math.abs(current.angularVelocity()) < 0.001, "Circulation settles");

        surface.clear();
        surface.wake(0.3, 0.5, 0.7, 0.5, 0.13, -2);
        check(surface.height(0.5, 0.5) == 0, "Impulse waits for simulation");
        surface.advance(0.07);
        check(Math.abs(surface.height(0.5, 0.5)) > 1e-6, "Wake propagates");
        surface.clear();
        check(surface.height(0.5, 0.5) == 0, "Liquid reset");
        surface.impulse(-0.02, 0.5, 0.1, -1);
        surface.advance(1.5 / 120);
        double edgeWeight = 1 - (1.0 / 24 + 0.02) / 0.1;
        check(Math.abs(surface.height(1.0 / 24, 0.5) + edgeWeight * edgeWeight / 240) < 1e-12
                && surface.height(3.0 / 24, 0.5) == 0 && surface.height(0, 0.5) == 0,
                "Off-center impulse retains its falloff next to the pinned edge");
        surface.clear();

        PointerRay center = PointerRay.fromViewport(Vec3.ZERO, new Vec3(0, 0, 1),
                new Vec3(1, 0, 0), new Vec3(0, 1, 0), 400, 200, 800, 400, 45);
        PointerRay left = PointerRay.fromViewport(Vec3.ZERO, new Vec3(0, 0, 1),
                new Vec3(1, 0, 0), new Vec3(0, 1, 0), 0, 200, 800, 400, 45);
        check(center.direction().distanceTo(new Vec3(0, 0, 1)) < 1e-8 && left.direction().x > 0, "Viewport picker");
        HotbarLayout layout = new HotbarLayout(400, 240, 4, 22, 7);
        check(layout.slotAt(layout.x() + 1, layout.y() + 1) == 0, "Inventory first slot");
        check(layout.slotAt(layout.x() + 88, layout.y() + 1) == -1, "Inventory outer edge");

        StationCamera from = new StationCamera(Vec3.ZERO, 179, 0);
        StationCamera to = new StationCamera(new Vec3(2, 0, 0), -179, 40);
        StationCamera midpoint = from.blend(to, StationCamera.ease(0.125, 0.25));
        check(midpoint.position().x == 1 && midpoint.yaw() == 180 && midpoint.pitch() == 20, "Camera shortest transition");
        StationCamera.Transition transition = new StationCamera.Transition(0.3);
        transition.focus(true, 1);
        double entering = transition.amount(1.15);
        transition.focus(false, 1.15);
        check(Math.abs(transition.amount(1.15) - entering) < 1e-9 && transition.amount(1.5) == 0, "Interrupted camera entry eases out");
        check(StationCamera.framingFov(2, 1, 2, 0.7, 44) > 44, "Narrow viewport fits station");
        check(StationCamera.avoidObstruction(Vec3.ZERO, new Vec3(0, 0, 2), new Vec3(0, 0, 0.05), 0.12).equals(Vec3.ZERO), "Obstruction clearance stays on segment");
        check(LiquidMesh.normal(surface, 0.5, 0.5, 1, 1, 0.1).distanceTo(new Vec3(0, 1, 0)) < 1e-9, "Flat liquid normal");
        check(Math.abs(pour.normal(0.5, 0.25).dot(pour.tangent(0.5))) < 1e-9, "Stream normal orthogonal");

        LiquidTrails trails = new LiquidTrails(40);
        trails.deposit(0.74, 0.5, 0.13, 1);
        for (int i = 0; i < 60; i++) trails.advance(1.0 / 60, Math.PI / 2, 10);
        check(trails.sample(0.5, 0.74) > trails.sample(0.74, 0.5), "Trail follows circulation");
        LiquidTrails highFps = new LiquidTrails(40);
        highFps.deposit(0.74, 0.5, 0.13, 1);
        for (int i = 0; i < 240; i++) highFps.advance(1.0 / 240, Math.PI / 2, 10);
        for (int i = 0; i <= 20; i++) for (int j = 0; j <= 20; j++)
            check(Math.abs(trails.sample(i / 20.0, j / 20.0) - highFps.sample(i / 20.0, j / 20.0)) < 1e-6, "Trail frame invariance");
        trails.clear();
        check(trails.sample(0.5, 0.74) == 0, "Trail reset");
        check(LiquidPattern.shade(0.2, 0.3, 0) == LiquidPattern.shade(0.2, 0.3, 2 * Math.PI), "Pattern rotation continuity");
        ItemFlight flight = new ItemFlight(new Vec3(0, 1, 0), new Vec3(0.4, 0, 0.3), 0.4, 0.1);
        check(flight.position(0).equals(flight.start()), "Flight starts under pointer");
        check(flight.position(0.4).distanceTo(flight.landing()) < 1e-9, "Flight reaches target");
        check(flight.position(0.2).y > flight.landing().y, "Flight arc");
        Matrix4f view = new Matrix4f().rotateY(0.4f).rotateX(-0.3f);
        Matrix4f projection = new Matrix4f().perspective((float)Math.toRadians(44), 1.8f, 0.05f, 100);
        Vec3 camera = new Vec3(10, 20, 30);
        Vec3 point = new Vec3(10.25, 19.7, 27.4);
        Vec3 relative = point.subtract(camera);
        Vector4f clip = new Matrix4f(projection).mul(view)
                .transform(new Vector4f((float)relative.x, (float)relative.y, (float)relative.z, 1));
        double screenX = (clip.x / clip.w + 1) * 450;
        double screenY = (1 - clip.y / clip.w) * 250;
        PointerRay projected = PointerRay.fromRenderMatrices(camera, view, projection, screenX, screenY, 900, 500);
        check(point.subtract(projected.origin()).cross(projected.direction()).length() < 1e-5, "Render projection round trip");
        BasinConstraint basin = new BasinConstraint(0.375, 0.15, 1.055, 0.07);
        Vec3 constrained = basin.constrain(new Vec3(0.26, 0.78, 0), 0.7);
        check(constrained.x <= 0.2251 && constrained.y > 0.78, "Basin guides the ladle over its rim");
        check(basin.constrain(new Vec3(0.4, 0.78, 0), 0.7).y >= 1.055, "Basin releases lifted tool");
        SweptContact.Hit hit = SweptContact.circle(new Vec3(-0.3, 0, 0), new Vec3(0.3, 0, 0),
                new Vec3(0, 0, 0.02), 0.1);
        check(hit != null && hit.normal().z > 0.9 && hit.penetration() > 0.07, "Swept contact catches fast tools");
        check(SweptContact.circle(Vec3.ZERO, new Vec3(0.2, 0, 0), new Vec3(0, 0, 0.3), 0.1) == null,
                "Swept contact rejects a miss");
        ParticleStyle style = new ParticleStyle(java.util.List.of(net.minecraft.resources.ResourceLocation.tryParse("minecraft:smoke")),
                new Vec3(0, 0.25, 0), 1, 0, 1.5f, 0.2f, 1, 0xffffffff, false);
        ParticleField field = new ParticleField(2);
        check(field.emit(style, Vec3.ZERO, Vec3.ZERO, 1, 0.1f, 0, 0), "Particle emission");
        check(field.emit(style, new Vec3(0, 0, 1), Vec3.ZERO, 1, 0.1f, 0, 0), "Particle emission");
        check(!field.emit(style, Vec3.ZERO, Vec3.ZERO, 1, 0.1f, 0, 0), "Bounded particle budget");
        field.advance(0.5);
        var samples = field.backToFront(new Vec3(0, 0, 1));
        check(samples.get(0).position().z > samples.get(samples.size() - 1).position().z, "Particles sorted back to front");
        check(samples.get(0).position().y > 0, "Buoyant particle rises");
        field.advance(0.6);
        check(field.isEmpty(), "Expired particles removed");
        field.emit(style, Vec3.ZERO, Vec3.ZERO, 1, 0.1f, 0, 0);
        field.advance(1_000_000);
        check(field.isEmpty(), "Frame stall expires particles without unbounded simulation");
        spatialLiquids();
        movingContacts();
        System.out.println("StyxLib simulation checks passed");
    }


    private static void spatialLiquids() {
        LiquidCurrent flow = new LiquidCurrent();
        LiquidCurrent isolated = new LiquidCurrent();
        flow.stir(new Vec3(-0.15, 0, 0), new Vec3(0.15, 0, 0), 0.1, 1);
        check(flow.velocityAt(0, 0).x > 0.05, "Center movement pushes liquid sideways");
        check(flow.velocityAt(0, 0.25).length() == 0, "Flow remains localized");
        double speed = flow.velocityAt(0, 0).x;
        flow.advance(0.2);
        check(flow.velocityAt(0, 0).x < speed && flow.velocityAt(0, 0.12).x > 0, "Momentum diffuses and decays");
        check(flow.velocityAt(0.375, 0).x == 0 && flow.velocityAt(0, -0.375).z == 0, "Impermeable walls");
        check(isolated.velocityAt(0, 0).equals(Vec3.ZERO), "Current instances are independent");

        LiquidPigments pigments = new LiquidPigments();
        pigments.deposit(0.3, 0.5, 0.09, 0xff0000, 1);
        pigments.deposit(0.7, 0.5, 0.09, 0xffff00, 2);
        check(pigments.sample(0.3, 0.5).color() == 0xff0000
                && pigments.sample(0.7, 0.5).color() == 0xffff00, "Independent pigment colors");
        double initial = pigments.sample(0.3, 0.5).concentration();
        for (int i = 0; i < 120; i++) {
            flow.advance(1.0 / 60);
            pigments.advance(1.0 / 60, flow);
        }
        check(Math.abs(pigments.totalMass() - 3) < 1e-9, "Pigment mass is conserved");
        check(pigments.sample(0.3, 0.5).concentration() < initial, "Pigment spreads");
        check(pigments.sample(0.5, 0.5).concentration() > 0, "Pigment reaches neighboring cells");

        LiquidPigments transported = new LiquidPigments();
        LiquidPigments still = new LiquidPigments();
        transported.deposit(0.4, 0.5, 0.06, 0xff0000, 1);
        still.deposit(0.4, 0.5, 0.06, 0xff0000, 1);
        flow.clear();
        flow.stir(new Vec3(-0.2, 0, 0), new Vec3(0.2, 0, 0), 0.16, 3);
        for (int i = 0; i < 15; i++) {
            flow.advance(1.0 / 60);
            transported.advance(1.0 / 60, flow);
            still.advance(1.0 / 60, isolated);
        }
        check(transported.sample(0.6, 0.5).concentration() > still.sample(0.6, 0.5).concentration(),
                "Local flow transports pigment");
        pigments.initialize(0x336699, 0.4);
        pigments.advance(0.2, isolated);
        check(Math.abs(pigments.sample(0.1, 0.9).concentration() - 0.4) < 1e-9
                && pigments.sample(0.1, 0.9).color() == 0x336699, "Uniform pigment initialization");
        pigments.clear();
        pigments.advance(12.5 * LiquidCurrent.STEP, isolated);
        double cellCenter = 20.5 / 40;
        pigments.deposit(cellCenter, cellCenter, 0.001, 0xff0000, 1);
        pigments.advance(0.5 * LiquidCurrent.STEP, isolated);
        check(pigments.sample(cellCenter + 1.0 / 40, cellCenter).concentration() > 0,
                "First deposit after an empty period uses the remaining fractional step");

        flow.clear();
        LiquidSurface surface = new LiquidSurface(25);
        for (int i = 0; i < 180; i++) {
            double angle = i * 0.1;
            Vec3 from = new Vec3(0.18 * Math.cos(angle), 0, 0.18 * Math.sin(angle));
            Vec3 to = new Vec3(0.18 * Math.cos(angle + 0.1), 0, 0.18 * Math.sin(angle + 0.1));
            flow.stir(from, to, 0.12, 2);
            flow.advance(1.0 / 60);
            surface.advance(1.0 / 60, flow);
        }
        check(flow.angularVelocity() > 0, "Circular path establishes circulation");
        check(surface.height(0.5, 0.5) < -0.0001
                && surface.height(0, 0) > surface.height(0.5, 0.5), "Vortex depresses center");
        var sample = surface.sample(0.4, 0.6, flow);
        check(sample.height() == surface.height(0.4, 0.6)
                && Math.abs(sample.normal().length() - 1) < 1e-9
                && sample.velocity().distanceTo(flow.velocityAt(flow.bounds().x(0.4), flow.bounds().z(0.6))) < 1e-9,
                "Shared surface sampling");
        for (int i = 0; i < 120; i++) {
            double angle = -i * 0.15;
            flow.stir(new Vec3(0.18 * Math.cos(angle), 0, 0.18 * Math.sin(angle)),
                    new Vec3(0.18 * Math.cos(angle - 0.15), 0, 0.18 * Math.sin(angle - 0.15)), 0.12, 2);
            flow.advance(1.0 / 60);
            surface.advance(1.0 / 60, flow);
        }
        check(flow.angularVelocity() < 0, "Reversed circular path reverses circulation");
        for (int i = 0; i < 600; i++) {
            flow.advance(1.0 / 60);
            surface.advance(1.0 / 60, flow);
        }
        check(Math.abs(surface.height(0.5, 0.5)) < 0.0001, "Vortex recovers");
        flow.clear();
        surface.clear();
        pigments.clear();
        check(flow.phase() == 0 && flow.velocityAt(0, 0).equals(Vec3.ZERO)
                && surface.height(0.5, 0.5) == 0 && pigments.totalMass() == 0, "Liquid simulations reset");

        LiquidSurface baselineSurface = new LiquidSurface(25);
        LiquidCurrent baselineFlow = new LiquidCurrent();
        LiquidPigments baselinePigment = new LiquidPigments();
        simulateAtRate(60, baselineFlow, baselineSurface, baselinePigment);
        for (int fps : new int[]{30, 144}) {
            LiquidCurrent otherFlow = new LiquidCurrent();
            LiquidSurface otherSurface = new LiquidSurface(25);
            LiquidPigments otherPigment = new LiquidPigments();
            simulateAtRate(fps, otherFlow, otherSurface, otherPigment);
            check(otherFlow.velocityAt(0, 0).distanceTo(baselineFlow.velocityAt(0, 0)) < 1e-9, "Flow frame invariance");
            check(Math.abs(otherSurface.height(0.5, 0.5) - baselineSurface.height(0.5, 0.5)) < 0.001,
                    "Surface frame invariance");
            check(Math.abs(otherPigment.sample(0.5, 0.5).concentration()
                    - baselinePigment.sample(0.5, 0.5).concentration()) < 0.001, "Pigment frame invariance");
        }

        LiquidCurrent movingBaseline = stirAtRate(60);
        for (int fps : new int[]{30, 144}) {
            LiquidCurrent moving = stirAtRate(fps);
            check(Math.abs(moving.angularVelocity() - movingBaseline.angularVelocity()) < 0.03,
                    "Continuous stirring frame comparability");
            check(moving.velocityAt(0.15, 0.05).distanceTo(movingBaseline.velocityAt(0.15, 0.05)) < 0.05,
                    "Local moving-tool flow frame comparability");
        }

        LiquidProperties viscous = new LiquidProperties(10, 0, 0, 10, 20, 1, 0.01);
        LiquidCurrent damped = new LiquidCurrent(24, flow.bounds(), viscous);
        damped.stir(new Vec3(-0.15, 0, 0), new Vec3(0.15, 0, 0), 0.1, 1);
        double before = damped.velocityAt(0, 0).x;
        damped.advance(0.25);
        check(damped.velocityAt(0, 0).x < before * 0.1, "Custom current damping");
        LiquidSurface bounded = new LiquidSurface(25, viscous);
        bounded.impulse(0.5, 0.5, 0.1, 100);
        bounded.advance(0.25);
        check(Math.abs(bounded.height(0.5, 0.5)) <= 0.01, "Configured maximum displacement");

        LiquidCurrent stalled = stirAtRate(60);
        LiquidCurrent shortStep = stirAtRate(60);
        stalled.advance(1_000_000);
        shortStep.advance(0.25);
        check(stalled.velocityAt(0.15, 0.05).distanceTo(shortStep.velocityAt(0.15, 0.05)) < 1e-9,
                "Frame stall bounds simulation work");
    }

    private static LiquidCurrent stirAtRate(int fps) {
        LiquidCurrent flow = new LiquidCurrent();
        for (int i = 0; i < fps * 2; i++) {
            double a = i * 5.0 / fps, b = (i + 1) * 5.0 / fps;
            flow.stir(new Vec3(0.18 * Math.cos(a), 0, 0.18 * Math.sin(a)),
                    new Vec3(0.18 * Math.cos(b), 0, 0.18 * Math.sin(b)), 0.12, 2);
            flow.advance(1.0 / fps);
        }
        return flow;
    }

    private static void simulateAtRate(int fps, LiquidCurrent flow, LiquidSurface surface, LiquidPigments pigment) {
        flow.stir(new Vec3(-0.15, 0, 0), new Vec3(0.15, 0, 0), 0.1, 1);
        surface.impulse(0.5, 0.5, 0.15, 1);
        pigment.deposit(0.4, 0.5, 0.1, 0x123456, 1);
        for (int i = 0; i < fps; i++) {
            flow.advance(1.0 / fps);
            surface.advance(1.0 / fps, flow);
            pigment.advance(1.0 / fps, flow);
        }
    }

    private static void movingContacts() {
        var hit = SweptContact.circles(new Vec3(-1, 0, 0), new Vec3(1, 0, 0), 0.1,
                new Vec3(1, 0, 0), new Vec3(-1, 0, 0), 0.2, 0.5);
        check(hit != null && Math.abs(hit.time() - 0.425) < 1e-9 && hit.normal().x > 0.99,
                "Moving bodies collide at first impact");
        check(hit.relativeVelocity().x == -8 && hit.bounce(1).x == 16, "Relative impact and restitution");
        var overlap = SweptContact.circles(Vec3.ZERO, Vec3.ZERO, 0.1,
                new Vec3(0.15, 0, 0), new Vec3(0.15, 0, 0), 0.1);
        check(overlap != null && overlap.time() == 0 && Math.abs(overlap.separation().x - 0.05) < 1e-9,
                "Initial overlap separates");
        check(SweptContact.circles(new Vec3(-1, 0, 0), new Vec3(1, 0, 0), 0.1,
                new Vec3(0, 0, 0.2), new Vec3(0, 0, 0.2), 0.1) != null, "Grazing contact");
        check(SweptContact.circles(Vec3.ZERO, Vec3.ZERO, 0.1,
                new Vec3(1, 0, 0), new Vec3(1, 0, 0), 0.1) == null, "Stationary miss");

        SpringMotion motion = new SpringMotion(Vec3.ZERO, 4);
        motion.applyImpulse(new Vec3(1, 0, 0));
        check(motion.velocity().x == 1, "Spring velocity impulse");
        motion.update(Vec3.ZERO, 0.1, new Vec3(0, -1, 0));
        check(motion.position().x > 0 && motion.position().y < 0, "External spring acceleration");
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
