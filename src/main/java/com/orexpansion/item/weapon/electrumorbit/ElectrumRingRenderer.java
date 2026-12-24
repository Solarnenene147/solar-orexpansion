package com.orexpansion.item.weapon.electrumorbit;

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

/** Vòng 3D nằm ngang, xoay nhanh khi bay. */
public class ElectrumRingRenderer extends EntityRenderer<ElectrumRingEntity> {

    private final ItemRenderer itemRenderer;

    public ElectrumRingRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ElectrumRingEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(0.0, 0.1, 0.0);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * 45.0F));
        pose.scale(1.4F, 1.4F, 1.4F);
        itemRenderer.renderStatic(entity.item(), ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffer, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ElectrumRingEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
