package com.orexpansion.item.weapon.aetherstoneprojector;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.render.HitAnim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

public class AetherstoneProjectorRenderer extends EntityRenderer<AetherstoneProjectorEntity> {
    public static final ResourceLocation BASE =
            new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/aetherstone_projector/base");
    public static final ResourceLocation HEAD =
            new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/aetherstone_projector/head");

    private final ItemRenderer items;

    public AetherstoneProjectorRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(AetherstoneProjectorEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        boolean red = entity.hurtTime > 0 || entity.isDying();
        float dying = HitAnim.death(entity.deathTime, partialTick);
        pose.pushPose();
        HitAnim.shake(pose, entity.hurtTime, partialTick);
        pose.mulPose(Axis.ZP.rotationDegrees(dying * 85.0F));
        pose.translate(0, 0.5, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - entity.getYRot())); // loa quay theo hướng đặt
        ItemStack stack = entity.getItem();
        draw(stack, BASE, pose, buffers, light, red);

        // Head quay quanh trục đứng đi qua (8, 9) trong model
        pose.translate(0, 0, 1.0 / 16.0);
        pose.mulPose(Axis.YP.rotationDegrees(-entity.headSpin(entity.isDying() ? 0 : partialTick)));
        pose.translate(0, dying * 0.25, 0); // đầu loa bật khỏi trục
        pose.translate(0, 0, -1.0 / 16.0);
        draw(stack, HEAD, pose, buffers, light, red);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private void draw(ItemStack stack, ResourceLocation id, PoseStack pose,
                      MultiBufferSource buffers, int light,
                      boolean red) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        if (red) HitAnim.drawRed(model, pose, buffers, light);
        else items.render(stack, ItemDisplayContext.NONE, false, pose, buffers, light,
                OverlayTexture.NO_OVERLAY, model);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(AetherstoneProjectorEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
