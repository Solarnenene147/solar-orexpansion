package com.orexpansion.item.weapon.sunstonecannon;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client: ôm súng máy ngang hông (cả góc nhìn thứ 1 và thứ 3). */
final class SunstoneCannonPose implements IClientItemExtensions {

    static final SunstoneCannonPose INSTANCE = new SunstoneCannonPose();

    private static final HumanoidModel.ArmPose HEAVY = HumanoidModel.ArmPose.create(
            "OREXPANSION_HEAVY_GUN", true, (model, entity, arm) -> {
                boolean right = arm == HumanoidArm.RIGHT;
                var main = right ? model.rightArm : model.leftArm;
                var off = right ? model.leftArm : model.rightArm;
                float side = right ? 1.0F : -1.0F;
                main.xRot = -0.6F;
                main.yRot = -0.1F * side;
                off.xRot = -1.0F;
                off.yRot = 0.75F * side;
            });

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return hand == InteractionHand.MAIN_HAND ? HEAVY : null;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equip, float swing) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        pose.translate(side * 0.48F, -0.68F - equip * 0.6F, -0.9F);
        return true;
    }
}
