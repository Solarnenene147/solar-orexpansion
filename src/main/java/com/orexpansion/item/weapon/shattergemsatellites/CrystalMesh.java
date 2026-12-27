package com.orexpansion.item.weapon.shattergemsatellites;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.orexpansion.OrExpansion;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Vẽ tinh thể hình bát diện. */
final class CrystalMesh {
    static final ResourceLocation TEXTURE =
            new ResourceLocation(OrExpansion.MOD_ID, "textures/entity/weapon/shattergem_satellites/crystal.png");

    static void draw(PoseStack pose, VertexConsumer out, float width, float height, float alpha) {
        float[][] side = {{width, 0}, {0, width}, {-width, 0}, {0, -width}};
        for (int i = 0; i < 4; i++) {
            float[] a = side[i];
            float[] b = side[(i + 1) % 4];
            float shade = i % 2 == 0 ? 1.0F : 0.75F;
            for (float tip : new float[] {height, -height}) {
                float s = tip > 0 ? shade : shade * 0.8F;
                // tam giác = quad có 2 đỉnh trùng nhau
                vertex(pose, out, 0, tip, 0, 0.5F, 0, s, alpha);
                vertex(pose, out, 0, tip, 0, 0.5F, 0, s, alpha);
                vertex(pose, out, a[0], 0, a[1], 0, 1, s, alpha);
                vertex(pose, out, b[0], 0, b[1], 1, 1, s, alpha);
            }
        }
    }

    static void vertex(PoseStack pose, VertexConsumer out, float x, float y, float z,
                       float u, float v, float shade, float alpha) {
        out.vertex(pose.last().pose(), x, y, z)
                .color(shade, shade, shade, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(), 0, 1, 0)
                .endVertex();
    }
}
