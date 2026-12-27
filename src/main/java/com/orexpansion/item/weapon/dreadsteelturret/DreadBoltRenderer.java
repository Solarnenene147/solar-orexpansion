package com.orexpansion.item.weapon.dreadsteelturret;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class DreadBoltRenderer extends EntityRenderer<DreadBoltEntity> {
    public static final ResourceLocation BOLT =
            new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/dreadsteel_turret/bolt");
    public static final ResourceLocation BOLT_FLAME =
            new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/dreadsteel_turret/bolt_flame");

    private final ItemRenderer items;

    public DreadBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(DreadBoltEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() / 2, 0);
        float spin = (entity.tickCount + partialTick) * 30;
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.mulPose(Axis.XP.rotationDegrees(spin));
        BakedModel model = Minecraft.getInstance().getModelManager()
                .getModel(entity.isFlame() ? BOLT_FLAME : BOLT);
        items.render(new ItemStack(ModItems.DREADSTEEL_TURRET.get()), ItemDisplayContext.NONE, false, pose,
                buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(DreadBoltEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
