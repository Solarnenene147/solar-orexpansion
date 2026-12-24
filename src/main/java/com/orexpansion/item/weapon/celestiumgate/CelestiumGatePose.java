package com.orexpansion.item.weapon.celestiumgate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client: cầm khiên dựng trước mặt; đánh thường là thúc khiên tới. */
final class CelestiumGatePose implements IClientItemExtensions {

    static final CelestiumGatePose INSTANCE = new CelestiumGatePose();

    private static final HumanoidModel.ArmPose CARRY = HumanoidModel.ArmPose.create(
            "OREXPANSION_GATE_CARRY", false, (model, entity, arm) -> {
                float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                var main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                main.xRot = -0.75F;
                main.yRot = -0.15F * side;
            });

    private static final HumanoidModel.ArmPose RAISED = HumanoidModel.ArmPose.create(
            "OREXPANSION_GATE_RAISED", true, (model, entity, arm) -> {
                float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                var main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                var off = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
                main.xRot = -1.0F;
                main.yRot = -0.3F * side;
                off.xRot = -1.0F;
                off.yRot = 0.3F * side;
            });

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        boolean raised = entity.isUsingItem() && entity.getUsedItemHand() == hand;
        return raised ? RAISED : CARRY;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equip, float swing) {
        if (player.isUsingItem() && player.getUseItem() == stack) return false; // dùng model "raised"
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float bash = Mth.sin(Mth.sqrt(swing) * Mth.PI);
        pose.translate(side * (0.56F - 0.45F * bash), -0.52F - equip * 0.6F + 0.2F * bash, -0.72F - 0.55F * bash);
        return true;
    }
}
