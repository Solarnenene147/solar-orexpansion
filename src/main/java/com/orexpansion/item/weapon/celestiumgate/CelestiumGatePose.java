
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

/** Client: tư thế cầm khiên; khi dựng (cả hai kiểu) dùng tư thế đỡ vanilla. */
final class CelestiumGatePose implements IClientItemExtensions {

    static final CelestiumGatePose INSTANCE = new CelestiumGatePose();

    private static final HumanoidModel.ArmPose CARRY = HumanoidModel.ArmPose.create(
            "OREXPANSION_GATE_CARRY", false, (model, entity, arm) -> {
                float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                var main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;

                main.xRot = -0.75F;
                main.yRot = -0.15F * side;
            });

    @Override
    public HumanoidModel.ArmPose getArmPose(
            LivingEntity entity,
            InteractionHand hand,
            ItemStack stack
    ) {
        boolean raised = entity.isUsingItem()
                && entity.getUsedItemHand() == hand;

        // Cả khiên thường lẫn khiên đặc biệt đều dùng tư thế đỡ khiên vanilla.
        return raised ? HumanoidModel.ArmPose.BLOCK : CARRY;
    }

    @Override
    public boolean applyForgeHandTransform(
            PoseStack pose,
            LocalPlayer player,
            HumanoidArm arm,
            ItemStack stack,
            float partialTick,
            float equip,
            float swing
    ) {
        // Khi đang dựng khiên, để ArmPose xử lý tư thế cánh tay.
        if (player.isUsingItem() && player.getUseItem() == stack) {
            return false;
        }

        // Hoạt ảnh cầm khiên và thúc khiên khi đánh.
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float bash = Mth.sin(Mth.sqrt(swing) * Mth.PI);

        pose.translate(
                side * (0.56F - 0.45F * bash),
                -0.52F - equip * 0.6F + 0.2F * bash,
                -0.72F - 0.55F * bash
        );

        return true;
    }
}
