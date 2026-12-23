package com.orexpansion.item.weapon.vitalstonelauncher;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client: tư thế vác súng trên vai (góc nhìn thứ 3). */
final class SeedLauncherPose implements IClientItemExtensions {

    static final SeedLauncherPose INSTANCE = new SeedLauncherPose();

    private static final HumanoidModel.ArmPose SHOULDER = HumanoidModel.ArmPose.create(
            "OREXPANSION_SHOULDER", false, (model, entity, arm) -> {
                var part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                part.xRot = -(float) Math.PI / 2F + model.head.xRot;
                part.yRot = model.head.yRot;
                part.zRot = 0.0F;
            });

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return hand == InteractionHand.MAIN_HAND ? SHOULDER : null;
    }
}
