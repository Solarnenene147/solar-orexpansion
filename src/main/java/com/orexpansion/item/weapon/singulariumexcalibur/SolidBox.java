package com.orexpansion.item.weapon.singulariumexcalibur;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.orexpansion.OrExpansion;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Hộp đặc tô màu (toạ độ pixel). GlowBox cộng sáng nên không vẽ được màu tối. */
final class SolidBox {

    static final ResourceLocation WHITE =
            new ResourceLocation(OrExpansion.MOD_ID, "textures/entity/void_white.png");

    static void draw(PoseStack pose, MultiBufferSource buffers, int light, int rgb,
                     float x0, float y0, float z0, float x1, float y1, float z1) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        x0 /= 16; y0 /= 16; z0 /= 16; x1 /= 16; y1 /= 16; z1 /= 16;
        float[][] faces = {
                {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0},
                {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0},
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0},
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0}};
        for (float[] f : faces) {
            for (int i = 0; i < 4; i++) {
                out.vertex(m, f[i * 3], f[i * 3 + 1], f[i * 3 + 2])
                        .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
                        .uv(i < 2 ? 0 : 1, i == 1 || i == 2 ? 1 : 0)
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(n, f[12], f[13], f[14])
                        .endVertex();
            }
        }
    }
}
