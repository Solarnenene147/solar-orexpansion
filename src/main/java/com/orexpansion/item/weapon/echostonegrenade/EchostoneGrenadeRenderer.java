package com.orexpansion.item.weapon.echostonegrenade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** Vẽ model 3D, cỡ khoảng con endermite; xoay khi bay. */
public class EchostoneGrenadeRenderer extends EntityRenderer<EchostoneGrenadeEntity> {

    private static final float SCALE = 0.7F;
    // Màu và độ trong của vòm (sửa ở đây)
    private static final int RED = 181, GREEN = 110, BLUE = 255;
    private static final int FILL_ALPHA = 38;
    private static final int LINE_ALPHA = 150;
    private static final ResourceLocation DOME_TEXTURE = new ResourceLocation(OrExpansion.MOD_ID,
            "textures/entity/weapon/echostone_grenade/dome.png");

    private final ItemRenderer itemRenderer;

    public EchostoneGrenadeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.2F;
    }

    @Override
    public void render(EchostoneGrenadeEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(0.0, 0.25, 0.0);
        if (!entity.isLanded()) {
            float spin = (entity.tickCount + partialTick) * 30.0F;
            pose.mulPose(Axis.YP.rotationDegrees(spin * 0.5F));
            pose.mulPose(Axis.XP.rotationDegrees(spin));
        }
        pose.scale(SCALE, SCALE, SCALE);
        itemRenderer.renderStatic(entity.getItem(), ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffer, entity.level(), entity.getId());
        pose.popPose();
        if (entity.isLanded()) {
            renderDome(pose, buffer, (float) EchostoneGrenadeEntity.RADIUS * entity.domeScale(partialTick),
                    (entity.tickCount + partialTick) * 1.5F);
        }
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    /** Vòm cầu trong suốt, có đường kinh tuyến và vĩ tuyến xoay chậm. */
    private void renderDome(PoseStack pose, MultiBufferSource buffer, float radius, float spin) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(DOME_TEXTURE));
        pose.pushPose();
        pose.translate(0.0, 0.2, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        PoseStack.Pose last = pose.last();

        int stacks = 16, slices = 32;
        for (int i = 0; i < stacks; i++) {
            float a0 = -90.0F + 180.0F * i / stacks;
            float a1 = -90.0F + 180.0F * (i + 1) / stacks;
            for (int j = 0; j < slices; j++) {
                patch(vc, last, radius, a0, a1, 360.0F * j / slices, 360.0F * (j + 1) / slices, FILL_ALPHA);
            }
        }

        float line = 0.6F; // bề rộng đường kẻ (độ)
        for (int lat = -60; lat <= 60; lat += 30) {
            for (int j = 0; j < slices; j++) {
                patch(vc, last, radius * 1.002F, lat - line, lat + line,
                        360.0F * j / slices, 360.0F * (j + 1) / slices, LINE_ALPHA);
            }
        }
        for (int lon = 0; lon < 360; lon += 45) {
            for (int i = 0; i < stacks; i++) {
                patch(vc, last, radius * 1.002F, -90.0F + 180.0F * i / stacks,
                        -90.0F + 180.0F * (i + 1) / stacks, lon - line, lon + line, LINE_ALPHA);
            }
        }
        pose.popPose();
    }

    private static void patch(VertexConsumer vc, PoseStack.Pose pose, float r,
                              float lat0, float lat1, float lon0, float lon1, int alpha) {
        point(vc, pose, r, lat0, lon0, alpha);
        point(vc, pose, r, lat0, lon1, alpha);
        point(vc, pose, r, lat1, lon1, alpha);
        point(vc, pose, r, lat1, lon0, alpha);
    }

    private static void point(VertexConsumer vc, PoseStack.Pose pose, float r, float lat, float lon, int alpha) {
        float a = lat * Mth.DEG_TO_RAD;
        float b = lon * Mth.DEG_TO_RAD;
        vc.vertex(pose.pose(), r * Mth.cos(a) * Mth.cos(b), r * Mth.sin(a), r * Mth.cos(a) * Mth.sin(b))
                .color(RED, GREEN, BLUE, alpha)
                .uv(0.5F, 0.5F)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(EchostoneGrenadeEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
