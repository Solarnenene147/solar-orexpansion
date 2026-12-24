package com.orexpansion.item.weapon.electrumorbit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Góc nhìn thứ 3: vòng lớn đeo nghiêng quanh người như Qiyana, xoay chậm. */
public class OrbitBodyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public OrbitBodyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age,
                       float headYaw, float headPitch) {
        ItemStack stack = player.getMainHandItem();
        if (player.isInvisible() || !(stack.getItem() instanceof ElectrumOrbitItem)
                || ElectrumOrbitItem.isThrown(stack)) return;

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0.0, 0.45, 0.0);                          // ngang bụng
        pose.mulPose(Axis.ZP.rotationDegrees(22.0F));            // đeo lệch
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));            // nằm ngang
        pose.mulPose(Axis.ZP.rotationDegrees(age * 3.0F));       // xoay
        pose.scale(1.9F, 1.9F, 1.9F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffer, player.level(), player.getId());
        pose.popPose();
    }
}
