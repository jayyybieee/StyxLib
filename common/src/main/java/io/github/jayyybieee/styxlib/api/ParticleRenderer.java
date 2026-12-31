package io.github.jayyybieee.styxlib.api;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionfc;

/** Camera-facing scene particles rendered using native transparent entity layers. */
public final class ParticleRenderer {
    private ParticleRenderer() {}

    public static void render(PoseStack pose, MultiBufferSource buffers, ParticleField field,
                              Quaternionfc cameraRotation, Vec3 viewDirection, int light) {
        field.visitBackToFront(viewDirection, (style, position, t, baseRadius, roll) -> {
            float fade = style.fadeIn() > 0 ? Math.min(1, t / style.fadeIn()) : 1;
            fade *= 1 - t * t;
            float radius = baseRadius * (1 + (style.growth() - 1) * t);
            int alpha = (int)((style.color() >>> 24) * fade);
            int frame = Math.min(style.frames().size() - 1, (int)(t * style.frames().size()));
            var texture = style.frames().get(frame);
            VertexConsumer consumer = buffers.getBuffer(style.emissive()
                    ? RenderType.entityTranslucentEmissive(texture) : RenderType.entityNoOutline(texture));
            billboard(pose, consumer, cameraRotation, position, radius, radius * style.aspect(), roll,
                    style.color(), alpha, style.emissive() ? LightTexture.FULL_BRIGHT : light, 0, 1, 1, 0);
        });
    }

    public static void billboard(PoseStack pose, VertexConsumer consumer, Quaternionfc cameraRotation,
                                 Vec3 position, float width, float height, float roll, int color, int alpha,
                                 int light, float u0, float v0, float u1, float v1) {
        pose.pushPose();
        pose.translate(position.x, position.y, position.z);
        pose.mulPose(new org.joml.Quaternionf(cameraRotation));
        if (roll != 0) pose.mulPose(Axis.ZP.rotationDegrees(roll));
        PoseStack.Pose p = pose.last();
        vertex(consumer,p,-width,-height,u0,v0,color,alpha,light);
        vertex(consumer,p,width,-height,u1,v0,color,alpha,light);
        vertex(consumer,p,width,height,u1,v1,color,alpha,light);
        vertex(consumer,p,-width,height,u0,v1,color,alpha,light);
        pose.popPose();
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v,
                               int color, int alpha, int light) {
        consumer.vertex(pose.pose(), x, y, 0)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, Mth.clamp(alpha, 0, 255))
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(pose.normal(), 0, 0, 1).endVertex();
    }
}
