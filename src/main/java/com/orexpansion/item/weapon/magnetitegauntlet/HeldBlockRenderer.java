package com.orexpansion.item.weapon.magnetitegauntlet;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

public class HeldBlockRenderer extends EntityRenderer<HeldBlockEntity> {

    private final BlockRenderDispatcher dispatcher;

    public HeldBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.dispatcher = context.getBlockRenderDispatcher();
        this.shadowRadius = 0.4F;
    }

    @Override
    public void render(HeldBlockEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(-0.5, 0.0, -0.5);
        dispatcher.renderSingleBlock(entity.getBlockState(), pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HeldBlockEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}