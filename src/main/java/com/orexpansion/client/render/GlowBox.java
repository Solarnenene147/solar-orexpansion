package com.orexpansion.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/** Hộp phát sáng trong mờ, nhìn thấy cả từ bên trong. Toạ độ tính theo pixel (1/16 khối). */
public final class GlowBox {

    public static void draw(PoseStack pose, MultiBufferSource buffers, float x0, float y0, float z0,
                            float x1, float y1, float z1, float r, float g, float b, float a) {
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        x0 /= 16; y0 /= 16; z0 /= 16; x1 /= 16; y1 /= 16; z1 /= 16;
        float[][] faces = {
                {x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                {x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0},
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
                {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1}};
        for (float[] f : faces) {
            for (int i = 0; i < 4; i++) {
                out.vertex(m, f[i * 3], f[i * 3 + 1], f[i * 3 + 2]).color(r, g, b, a).endVertex();
            }
            for (int i = 3; i >= 0; i--) {
                out.vertex(m, f[i * 3], f[i * 3 + 1], f[i * 3 + 2]).color(r, g, b, a).endVertex();
            }
        }
    }

    private GlowBox() {}
}
