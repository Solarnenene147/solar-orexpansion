package com.orexpansion.item.weapon.magmaritelauncher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Góc nhìn thứ nhất: giật lùi khi bắn, vung ngang khi chém, quét rộng khi Huyết Trảm. */
final class MagmaPose implements IClientItemExtensions {

    static final MagmaPose INSTANCE = new MagmaPose();

    private static final HumanoidModel.ArmPose AIM = HumanoidModel.ArmPose.create(
            "OREXPANSION_MAGMA_AIM", false, (model, entity, arm) -> {
                var held = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                held.xRot = -Mth.HALF_PI + model.head.xRot;
                held.yRot = model.head.yRot;
            });

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return AIM;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equip, float swing) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        pose.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);

        float slash = Minecraft.getInstance().level.getGameTime() - MagmaClient.flashStart + partialTick;
        if (slash >= 0 && slash < 10) {
            float k = Mth.sin(Mth.PI * slash / 10.0F);
            float across = Mth.clamp(slash / 5.0F, 0, 1);
            pose.translate(side * (0.25F - across * 1.1F) * k, 0.18F * k, -0.2F * k);
            pose.mulPose(Axis.ZP.rotationDegrees(side * 70.0F * k));
            pose.mulPose(Axis.YP.rotationDegrees(side * (-40.0F + 100.0F * across) * k));
            return true;
        }

        float jab = Mth.sin(Mth.sqrt(swing) * Mth.PI);
        pose.translate(-side * 0.45F * jab, 0.08F * jab, -0.15F * jab);
        pose.mulPose(Axis.YP.rotationDegrees(side * 55.0F * jab));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 25.0F * jab));

        // 4 tick đầu của hồi chiêu bắn: nòng giật về sau
        float cooldown = player.getCooldowns().getCooldownPercent(stack.getItem(), partialTick);
        if (cooldown > 0.8F) {
            float recoil = (cooldown - 0.8F) * 5.0F;
            pose.translate(0, 0.04F * recoil, 0.25F * recoil);
            pose.mulPose(Axis.XP.rotationDegrees(14.0F * recoil));
        }
        return true;
    }
}
