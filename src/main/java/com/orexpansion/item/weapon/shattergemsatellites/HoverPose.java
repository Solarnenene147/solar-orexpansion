package com.orexpansion.item.weapon.shattergemsatellites;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;

/** Client: đưa tay ra trước để tinh thể lơ lửng bên trên (góc nhìn thứ 3). */
final class HoverPose {
    static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create(
            "OREXPANSION_HOVER", false, (model, entity, arm) -> {
                var part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                part.xRot = -0.9F;
                part.yRot = 0.0F;
                part.zRot = 0.0F;
            });
}
