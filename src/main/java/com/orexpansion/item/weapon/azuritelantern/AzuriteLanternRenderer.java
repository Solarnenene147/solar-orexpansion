package com.orexpansion.item.weapon.azuritelantern;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.client.render.HitAnim;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

public class AzuriteLanternRenderer extends EntityRenderer<AzuriteLanternEntity> {
    private final ItemRenderer items;

    public AzuriteLanternRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(AzuriteLanternEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        pose.pushPose();
        pose.translate(0, 0.4 + Mth.sin(age * 0.08F) * 0.08, 0); // nhấp nhô
        pose.mulPose(Axis.YP.rotationDegrees(age * 1.5F));       // xoay chậm
        float dying = HitAnim.death(entity.deathTime, partialTick);
        HitAnim.shake(pose, entity.hurtTime, partialTick);
        pose.translate(0, -dying * 0.45, 0); // rơi xuống đất
        pose.mulPose(Axis.ZP.rotationDegrees(dying * 95.0F));
        // NONE không nằm trong "perspectives" nên dùng model 3D
        if (entity.hurtTime > 0 || entity.isDying()) {
            BakedModel model = items.getModel(entity.getItem(), entity.level(), null, entity.getId());
        model.getTransforms()
        .getTransform(ItemDisplayContext.NONE)
        .apply(false, pose);
            HitAnim.drawRed(model, pose, buffers, LightTexture.FULL_BRIGHT);
        } else {
            items.renderStatic(entity.getItem(), ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        }
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(AzuriteLanternEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
