package com.orexpansion.item.weapon.orichalcumrifle;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client: tư thế cầm súng góc nhìn thứ 1 và thứ 3. */
final class FateRiflePose implements IClientItemExtensions {

    static final FateRiflePose INSTANCE = new FateRiflePose();

    // Không ngắm: súng hạ thấp, xa mặt. Ngắm: súng nâng lên, ống ngắm sát mặt.
    private static final HumanoidModel.ArmPose HIP = pose("OREXPANSION_RIFLE_HIP", -1.0F, -0.15F, -1.15F, 0.75F);
    private static final HumanoidModel.ArmPose AIM = pose("OREXPANSION_RIFLE_AIM", -1.57F, -0.3F, -1.55F, 0.6F);

    private static HumanoidModel.ArmPose pose(String name, float mainX, float mainY, float offX, float offY) {
        return HumanoidModel.ArmPose.create(name, true, (model, entity, arm) -> {
            boolean right = arm == HumanoidArm.RIGHT;
            var main = right ? model.rightArm : model.leftArm;
            var off = right ? model.leftArm : model.rightArm;
            float side = right ? 1.0F : -1.0F;
            main.xRot = mainX + model.head.xRot;
            main.yRot = model.head.yRot + mainY * side;
            off.xRot = offX + model.head.xRot;
            off.yRot = model.head.yRot + offY * side;
        });
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (hand != InteractionHand.MAIN_HAND) return null;
        return FateRifleItem.isAiming(stack) ? AIM : HIP;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equip, float swing) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float aim = FateRifleClient.aimProgress(partialTick);
        pose.translate(side * Mth.lerp(aim, 0.56F, 0.12F),
                Mth.lerp(aim, -0.52F, -0.36F) - equip * 0.6F,
                Mth.lerp(aim, -0.95F, -0.5F));
        return true;
    }
}
