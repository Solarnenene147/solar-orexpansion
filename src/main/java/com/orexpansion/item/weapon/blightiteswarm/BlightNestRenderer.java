package com.orexpansion.item.weapon.blightiteswarm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.orexpansion.client.render.HitAnim;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class BlightNestRenderer extends EntityRenderer<BlightNestEntity> {

    private final ItemRenderer items;

    public BlightNestRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(BlightNestEntity nest, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        ItemStack stack = new ItemStack(ModItems.BLIGHTITE_SWARM.get());
        float dying = HitAnim.death(nest.deathTime, partial);
        pose.pushPose();
        HitAnim.shake(pose, nest.hurtTime, partial);
        pose.translate(0, 0.5 - dying * 0.4, 0);
        pose.scale(1.0F, 1.0F - dying * 0.8F, 1.0F); // xẹp xuống khi vỡ
        items.renderStatic(stack, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, nest.level(), nest.getId());
        pose.popPose();
        super.render(nest, yaw, partial, pose, buffers, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(BlightNestEntity nest) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
