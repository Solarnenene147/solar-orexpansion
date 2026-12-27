package com.orexpansion.item.weapon.abyssaliteharpoon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

public class HarpoonRenderer extends EntityRenderer<HarpoonEntity> {

    public static final ResourceLocation MODEL = new ResourceLocation(OrExpansion.MOD_ID,
            "item/weapon/abyssalite_harpoon/model_3d");

    public HarpoonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HarpoonEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        Minecraft mc = Minecraft.getInstance();
        double y = Math.toRadians(entity.getYRot());
        double x = Math.toRadians(entity.getXRot());

        pose.pushPose();
        pose.translate(0.0, entity.getBbHeight() * 0.5, 0.0);
        pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F,
                (float) (Math.sin(y) * Math.cos(x)), (float) Math.sin(x), (float) (Math.cos(y) * Math.cos(x))));
        pose.translate(0.0, -0.85, 0.0); // mũi nhọn cắm hơi lún qua vị trí entity
        mc.getItemRenderer().render(new ItemStack(ModItems.ABYSSALITE_HARPOON.get()), ItemDisplayContext.NONE,
                false, pose, buffer, light, OverlayTexture.NO_OVERLAY, mc.getModelManager().getModel(MODEL));
        pose.popPose();

        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HarpoonEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
