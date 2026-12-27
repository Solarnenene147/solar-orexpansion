package com.orexpansion.item.weapon.blightiteswarm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class BlightBugRenderer extends EntityRenderer<BlightBugEntity> {

    public static final ResourceLocation BODY = model("bug");
    public static final ResourceLocation WING = model("wing");

    private static ResourceLocation model(String name) {
        return new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/blightite_swarm/" + name);
    }

    public BlightBugRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BlightBugEntity bug, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = bug.tickCount + partial;
        float flap = Mth.sin(age * (bug.isAttached() ? 0.5F : 2.4F)) * (bug.isAttached() ? 8.0F : 35.0F);
        pose.pushPose();
        pose.translate(0, 0.1, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-bug.getYRot()));
        pose.scale(0.7F, 0.7F, 0.7F);
        draw(BODY, pose, buffers, light);
        for (int side : new int[]{1, -1}) {
            pose.pushPose();
            pose.scale(side, 1, 1);
            pose.translate(1.0 / 16, 1.5 / 16, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(flap));
            pose.translate(-1.0 / 16, -1.5 / 16, 0);
            draw(WING, pose, buffers, light);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void draw(ResourceLocation id, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        mc.getItemRenderer().render(new ItemStack(ModItems.BLIGHTITE_SWARM.get()), ItemDisplayContext.NONE,
                false, pose, buffers, light, OverlayTexture.NO_OVERLAY, mc.getModelManager().getModel(id));
        pose.popPose();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(BlightBugEntity bug) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
