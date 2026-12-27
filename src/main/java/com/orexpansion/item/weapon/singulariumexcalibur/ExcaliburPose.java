package com.orexpansion.item.weapon.singulariumexcalibur;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Client: renderer riêng và tư thế giương súng. */
final class ExcaliburPose implements IClientItemExtensions {

    private static final HumanoidModel.ArmPose AIM = HumanoidModel.ArmPose.create(
            "OREXPANSION_EXCALIBUR_AIM", false, (model, entity, arm) -> {
                var main = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                main.xRot = -(float) Math.PI / 2 + model.head.xRot;
                main.yRot = model.head.yRot;
                main.zRot = 0;
            });

    private BlockEntityWithoutLevelRenderer renderer;

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null) renderer = new ExcaliburRenderer();
        return renderer;
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        return entity.isUsingItem() && entity.getUsedItemHand() == hand ? AIM : null;
    }
}
