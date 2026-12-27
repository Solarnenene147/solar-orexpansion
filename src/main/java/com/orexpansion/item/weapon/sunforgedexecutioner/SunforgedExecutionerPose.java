package com.orexpansion.item.weapon.sunforgedexecutioner;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client: dang tay cầm rìu khi đang xoay (chỉ ảnh hưởng góc nhìn thứ ba). */
final class SunforgedExecutionerPose implements IClientItemExtensions {

    static final SunforgedExecutionerPose INSTANCE = new SunforgedExecutionerPose();

    private static final HumanoidModel.ArmPose SPIN = HumanoidModel.ArmPose.create(
            "OREXPANSION_AXE_SPIN", false, (model, entity, arm) -> {
                boolean right = arm == HumanoidArm.RIGHT;
                var main = right ? model.rightArm : model.leftArm;
                main.xRot = 0.0F;
                main.yRot = 0.0F;
                main.zRot = right ? 1.55F : -1.55F;
            });

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return hand == InteractionHand.MAIN_HAND
                && SunforgedExecutionerItem.spinTime(stack, entity.level(), 0) >= 0 ? SPIN : null;
    }
}
