package com.orexpansion.item.weapon.magmaritelauncher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Lưỡi liềm đỏ đen phát sáng. */
public class MagmaSlashRenderer extends EntityRenderer<MagmaSlashEntity> {

    private static final ResourceLocation WHITE = new ResourceLocation(
            OrExpansion.MOD_ID, "textures/entity/weapon/magmarite_launcher/white.png");

    public MagmaSlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MagmaSlashEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float fade = Mth.clamp(1.0F - (entity.tickCount + partialTick - 4) / (MagmaSlashEntity.LIFE - 3.0F), 0, 1);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot())); // +Z local = hướng chém
        pose.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(12.0F));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        band(out, pose, 1.5F, 2.4F, 20, 0, 5, fade * 0.90F);   // lõi đen
        band(out, pose, 2.4F, 2.9F, 210, 12, 12, fade);        // viền đỏ
        band(out, pose, 2.9F, 3.05F, 255, 150, 60, fade);      // mép cam
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private static void band(VertexConsumer out, PoseStack pose, float inner, float outer,
                             int r, int g, int b, float alpha) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        int parts = 24;
        for (int i = 0; i < parts; i++) {
            float a0 = -1.4F + 2.8F * i / parts;
            float a1 = -1.4F + 2.8F * (i + 1) / parts;
            vertex(out, m, n, a0, inner, outer, r, g, b, alpha);
            vertex(out, m, n, a0, outer, outer, r, g, b, alpha);
            vertex(out, m, n, a1, outer, outer, r, g, b, alpha);
            vertex(out, m, n, a1, inner, outer, r, g, b, alpha);
        }
    }

    // Hai đầu lưỡi thu nhọn về mép ngoài.
    private static void vertex(VertexConsumer out, Matrix4f m, Matrix3f n, float angle, float radius, float outer,
                               int r, int g, int b, float alpha) {
        float taper = Mth.cos(angle / 1.4F * Mth.HALF_PI);
        float real = outer - (outer - radius) * Math.max(0, taper);
        out.vertex(m, Mth.sin(angle) * real, 0, Mth.cos(angle) * real - 2.0F)
                .color(r, g, b, (int) (alpha * 255)).uv(0.5F, 0.5F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 1, 0).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(MagmaSlashEntity entity) {
        return WHITE;
    }
}
