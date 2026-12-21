package com.orexpansion.item.weapon.voltaitedisc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws the disc as the item, lying flat and spinning. Client side only. */
public class VoltaiteDiscRenderer extends EntityRenderer<VoltaiteDiscEntity> {

    private final ItemRenderer itemRenderer;

    public VoltaiteDiscRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.15F;
    }

    @Override
    public void render(VoltaiteDiscEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(0.0, 0.15, 0.0);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));                                   // lay flat
        pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * 50.0F)); // spin
        pose.scale(1.3F, 1.3F, 1.3F);

        itemRenderer.renderStatic(entity.getItem(), ItemDisplayContext.FIXED, light,
                OverlayTexture.NO_OVERLAY, pose, buffer, entity.level(), entity.getId());

        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(VoltaiteDiscEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
