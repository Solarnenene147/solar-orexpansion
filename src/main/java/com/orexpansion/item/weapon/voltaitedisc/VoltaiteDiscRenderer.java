package com.orexpansion.item.weapon.voltaitedisc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** Draws the 3D disc model, spinning. Client side only. */
public class VoltaiteDiscRenderer extends EntityRenderer<VoltaiteDiscEntity> {

    public VoltaiteDiscRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.15F;
    }

    @Override
    public void render(VoltaiteDiscEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(0.0, 0.15, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 50.0F)); // spin
        pose.scale(0.9F, 0.9F, 0.9F);
        VoltaiteDiscItemRenderer.draw(entity.getItem(), pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(VoltaiteDiscEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
