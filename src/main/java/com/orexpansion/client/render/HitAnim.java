package com.orexpansion.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;

/** Hoạt ảnh bị đánh / chết dùng chung cho các entity vẽ bằng model item. */
public final class HitAnim {

    /** 0 → 1 theo đường cong ngã giống mob vanilla. */
    public static float death(int deathTime, float partialTick) {
        if (deathTime <= 0) return 0.0F;
        return Math.min(1.0F, Mth.sqrt(Math.max(0.0F, deathTime + partialTick - 1) / 20.0F * 1.6F));
    }

    public static void shake(PoseStack pose, int hurtTime, float partialTick) {
        if (hurtTime <= 0) return;
        float t = hurtTime - partialTick;
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 2.4F) * t * 0.9F));
    }

    /**
     * Vẽ model có lớp phủ đỏ. ItemRenderer dùng render type bỏ qua overlay nên phải tự đẩy quad.
     * Dịch -0.5 giống ItemRenderer.
     */
    public static void drawRed(BakedModel model, PoseStack pose, MultiBufferSource buffers, int light) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(true));
        RandomSource random = RandomSource.create();
        pose.pushPose();
        pose.translate(-0.5, -0.5, -0.5);
        for (Direction side : Direction.values()) {
            random.setSeed(42L);
            for (BakedQuad quad : model.getQuads(null, side, random)) {
                out.putBulkData(pose.last(), quad, 1, 1, 1, light, overlay);
            }
        }
        random.setSeed(42L);
        for (BakedQuad quad : model.getQuads(null, null, random)) {
            out.putBulkData(pose.last(), quad, 1, 1, 1, light, overlay);
        }
        pose.popPose();
    }

    private HitAnim() {}
}
