package com.orexpansion.item.weapon.shattergemsatellites;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class SatellitesItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation CORE = new ResourceLocation(
            OrExpansion.MOD_ID, "item/weapon/shattergem_satellites/model_3d");
    public static final ResourceLocation SHARD = new ResourceLocation(
            OrExpansion.MOD_ID, "item/weapon/shattergem_satellites/model_3d_small");

    public SatellitesItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        float time = (Util.getMillis() % 18000L) / 50.0F; // 360 tick một vòng
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            pose.translate(0, Math.sin(time * Math.PI / 30) * 0.08, 0); // nhấp nhô
        }

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(time * 2));
        draw(stack, CORE, pose, buffers, overlay);
        pose.popPose();

        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(time * 3 + i * 90));
            pose.translate(0.42, i % 2 == 0 ? 0.12 : -0.12, 0);
            draw(stack, SHARD, pose, buffers, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void draw(ItemStack stack, ResourceLocation id, PoseStack pose,
                             MultiBufferSource buffers, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(id);
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers,
                LightTexture.FULL_BRIGHT, overlay, model);
    }
}
