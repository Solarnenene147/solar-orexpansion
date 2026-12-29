package com.orexpansion.item.weapon.adamantitedrill;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client: renderer mũi khoan xoay và tư thế cầm. */
final class AdamantiteDrillClient implements IClientItemExtensions {

    static final AdamantiteDrillClient INSTANCE = new AdamantiteDrillClient();

    private AdamantiteDrillRenderer renderer;

    private static final HumanoidModel.ArmPose CARRY = HumanoidModel.ArmPose.create(
            "OREXPANSION_DRILL_CARRY", false, (model, entity, arm) -> {
                var main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                main.xRot = -1.0F;
                main.yRot = 0.0F;
            });

    private static final HumanoidModel.ArmPose AIM = HumanoidModel.ArmPose.create(
            "OREXPANSION_DRILL_AIM", false, (model, entity, arm) -> {
                var main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                main.xRot = -Mth.HALF_PI + model.head.xRot;
                main.yRot = model.head.yRot;
            });

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null) renderer = new AdamantiteDrillRenderer();
        return renderer;
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        boolean drilling = entity.isUsingItem() && entity.getUsedItemHand() == hand;
        boolean dashing = stack.getTag() != null && stack.getTag().getBoolean(AdamantiteDrillItem.DASH_TAG);
        return drilling || dashing ? AIM : CARRY;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equip, float swing) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float jab = Mth.sin(Mth.sqrt(swing) * Mth.PI);
        pose.translate(side * (0.56F - 0.15F * jab), -0.52F - equip * 0.6F, -0.72F - 0.3F * jab);
        if (player.isUsingItem() && player.getUsedItemHand()
                == (arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND)) {
            float t = player.tickCount + partialTick;
            pose.translate(-side * 0.14F + Mth.sin(t * 2.9F) * 0.006F, 0.06F + Mth.sin(t * 3.7F) * 0.006F, 0);
        }
        pose.mulPose(Axis.XP.rotationDegrees(-15.0F * jab));
        return true;
    }
}
