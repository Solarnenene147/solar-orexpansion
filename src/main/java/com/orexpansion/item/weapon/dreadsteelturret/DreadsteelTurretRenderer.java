package com.orexpansion.item.weapon.dreadsteelturret;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.render.HitAnim;
import net.minecraft.util.Mth;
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

public class DreadsteelTurretRenderer extends EntityRenderer<DreadsteelTurretEntity> {
    public static final ResourceLocation BASE = model("base");
    public static final ResourceLocation HEAD = model("head");
    public static final ResourceLocation BASE_FLAME = model("base_flame");
    public static final ResourceLocation HEAD_FLAME = model("head_flame");

    private final ItemRenderer items;

    private static ResourceLocation model(String name) {
        return new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/dreadsteel_turret/" + name);
    }

    public DreadsteelTurretRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(DreadsteelTurretEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        boolean flame = entity.isFlame();
        int glow = flame ? LightTexture.FULL_BRIGHT : light;
        ItemStack stack = new ItemStack(ModItems.DREADSTEEL_TURRET.get());

        boolean red = entity.hurtTime > 0 || entity.deathTime > 0;
        float dying = HitAnim.death(entity.deathTime, partialTick);

        pose.pushPose();
        HitAnim.shake(pose, entity.hurtTime, partialTick);
        pose.mulPose(Axis.ZP.rotationDegrees(dying * 80.0F)); // đổ nghiêng quanh chân
        pose.translate(0, 0.5, 0);
        draw(stack, flame ? BASE_FLAME : BASE, pose, buffers, glow, red);
        // Đầu súng quay quanh trục giữa, gật quanh khớp ở cao 11/16
        pose.mulPose(Axis.YP.rotationDegrees(180 - entity.aimYaw()));
        pose.translate(0, 3.0 / 16.0 + dying * 0.15, 0);
        float pitch = Mth.lerp(dying, Mth.clamp(entity.aimPitch(), -45, 45), 45); // đầu súng gục xuống
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.translate(0, -3.0 / 16.0, 0);
        draw(stack, flame ? HEAD_FLAME : HEAD, pose, buffers, glow, red);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private void draw(ItemStack stack, ResourceLocation id, PoseStack pose, MultiBufferSource buffers, int light,
                      boolean red) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        if (red) HitAnim.drawRed(model, pose, buffers, light);
        else items.render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(DreadsteelTurretEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
