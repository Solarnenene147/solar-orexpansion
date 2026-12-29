package com.orexpansion.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Đẩy {@link Mesh} vào buffer của Minecraft. */
public final class MeshDrawer {

    private static final ResourceLocation WHITE =
            new ResourceLocation(OrExpansion.MOD_ID, "textures/entity/void_white.png");

    /** Xoay trục +Z của lưới theo hướng đang bay. */
    public static void faceMotion(PoseStack pose, Entity entity) {
        Vec3 v = entity.getDeltaMovement();
        if (v.lengthSqr() < 1.0E-5) v = entity.getLookAngle();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(v.x, v.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.atan2(v.y, v.horizontalDistance())));
    }

    public static void draw(Mesh mesh, PoseStack pose, MultiBufferSource buffers, int light) {
        // Vẽ theo từng lớp: mỗi lần đổi RenderType phải lấy lại buffer
        for (Mesh.Layer layer : Mesh.Layer.values()) {
            VertexConsumer out = null;
            for (Mesh.Face face : mesh.faces) {
                if (face.layer() != layer) continue;
                if (out == null) out = buffers.getBuffer(type(layer));
                solid(out, pose, face, layer == Mesh.Layer.SOLID ? light : LightTexture.FULL_BRIGHT);
            }
        }
    }

    private static RenderType type(Mesh.Layer layer) {
        return switch (layer) {
            case SOLID, BRIGHT -> RenderType.entityCutoutNoCull(WHITE);
            case CLEAR -> RenderType.entityTranslucent(WHITE);
        };
    }

    private static void solid(VertexConsumer out, PoseStack pose, Mesh.Face face, int light) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float[] v = face.v();
        int c = face.argb();
        for (int i = 0; i < 4; i++) {
            out.vertex(m, v[i * 3], v[i * 3 + 1], v[i * 3 + 2])
                    .color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24)
                    .uv(0.5F, 0.5F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(n, face.n()[0], face.n()[1], face.n()[2])
                    .endVertex();
        }
    }

    private MeshDrawer() {}
}
