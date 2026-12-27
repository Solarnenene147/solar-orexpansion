package com.orexpansion.item.weapon.magmaritelauncher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Đạn riêng của Magmarite Launcher: mũi đạn quay theo hướng bay; cầu dung nham thì lăn. */
public class MagmaShotRenderer extends EntityRenderer<MagmaShotEntity> {

    public static final ResourceLocation BULLET = model("bullet");
    public static final ResourceLocation LAVA_BOMB = model("lava_bomb");

    private static ResourceLocation model(String name) {
        return new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/magmarite_launcher/" + name);
    }

    public MagmaShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MagmaShotEntity shot, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, shot.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, shot.yRotO, shot.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, shot.xRotO, shot.getXRot())));
        if (shot.isLava()) {
            pose.mulPose(Axis.XP.rotationDegrees((shot.tickCount + partialTick) * 20.0F));
            pose.scale(1.5F, 1.5F, 1.5F);
        }
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(shot.isLava() ? LAVA_BOMB : BULLET);
        mc.getItemRenderer().render(new ItemStack(ModItems.MAGMARITE_LAUNCHER.get()), ItemDisplayContext.NONE,
                false, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
        pose.popPose();
        super.render(shot, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(MagmaShotEntity shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
