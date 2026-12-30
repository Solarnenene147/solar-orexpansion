package com.orexpansion.item.weapon.singulariumexcalibur;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Sinh từ cosmic_knight.bbmodel và slithering_ooze.bbmodel (box UV). */
final class VoidModels {

    static ModelPart knight() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p_root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offset(0F, 24F, 0F));
        PartDefinition p_body = p_root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(76, 54).addBox(-7F, -3F, -4F, 14F, 4F, 8F)
                .texOffs(284, 38).addBox(-8F, -5F, -5F, 16F, 3F, 10F)
                .texOffs(176, 75).addBox(-3F, -4.5F, -6F, 6F, 1F, 1F)
                .texOffs(190, 75).addBox(-3F, -1.5F, -6F, 6F, 1F, 1F)
                .texOffs(116, 75).addBox(-3F, -3.5F, -6F, 1F, 2F, 1F)
                .texOffs(120, 75).addBox(2F, -3.5F, -6F, 1F, 2F, 1F)
                .texOffs(340, 54).addBox(-3.5F, -1F, -5.5F, 7F, 9F, 1F)
                .texOffs(124, 75).addBox(-2F, 8F, -5.5F, 4F, 2F, 1F)
                .texOffs(356, 54).addBox(-4F, -1F, -6F, 2F, 9F, 1F)
                .texOffs(362, 54).addBox(2F, -1F, -6F, 2F, 9F, 1F)
                .texOffs(136, 38).addBox(-6F, -10F, -4F, 12F, 6F, 8F)
                .texOffs(204, 75).addBox(-5.5F, -7F, -4.5F, 11F, 1F, 1F)
                .texOffs(280, 0).addBox(-9F, -18F, -5F, 18F, 8F, 10F)
                .texOffs(450, 54).addBox(-9F, -17.5F, -7F, 9F, 7F, 2F)
                .texOffs(472, 54).addBox(0F, -17.5F, -7F, 9F, 7F, 2F)
                .texOffs(358, 66).addBox(-9.5F, -19F, -7.5F, 9F, 2F, 3F)
                .texOffs(382, 66).addBox(0.5F, -19F, -7.5F, 9F, 2F, 3F)
                .texOffs(166, 66).addBox(-2F, -17F, -7.5F, 2F, 6F, 1F)
                .texOffs(172, 66).addBox(0F, -17F, -7.5F, 2F, 6F, 1F)
                .texOffs(80, 75).addBox(-8F, -11F, -7.5F, 7F, 2F, 2F)
                .texOffs(98, 75).addBox(1F, -11F, -7.5F, 7F, 2F, 2F)
                .texOffs(134, 75).addBox(-9F, -12F, -7.5F, 3F, 2F, 1F)
                .texOffs(142, 75).addBox(6F, -12F, -7.5F, 3F, 2F, 1F)
                .texOffs(336, 38).addBox(-7F, -20F, -6F, 14F, 2F, 11F)
                .texOffs(228, 75).addBox(-6F, -19.5F, -6.5F, 12F, 1F, 1F)
                .texOffs(178, 66).addBox(-8F, -22F, -6F, 3F, 3F, 4F)
                .texOffs(192, 66).addBox(5F, -22F, -6F, 3F, 3F, 4F),
                PartPose.offset(0F, -22F, 0F));
        p_body.addOrReplaceChild("r1", CubeListBuilder.create().texOffs(48, 54).addBox(-5F, 0F, -5F, 5F, 10F, 2F),
                PartPose.offsetAndRotation(-6F, -3F, 0F, 0F, 0F, 0.24435F));
        p_body.addOrReplaceChild("r2", CubeListBuilder.create().texOffs(62, 54).addBox(0F, 0F, -5F, 5F, 10F, 2F),
                PartPose.offsetAndRotation(6F, -3F, 0F, 0F, 0F, -0.24435F));
        p_body.addOrReplaceChild("r3", CubeListBuilder.create().texOffs(264, 38).addBox(-6F, 0F, -5.5F, 2F, 10F, 3F),
                PartPose.offsetAndRotation(-6F, -3F, 0F, 0F, 0F, 0.24435F));
        p_body.addOrReplaceChild("r4", CubeListBuilder.create().texOffs(274, 38).addBox(4F, 0F, -5.5F, 2F, 10F, 3F),
                PartPose.offsetAndRotation(6F, -3F, 0F, 0F, 0F, -0.24435F));
        p_body.addOrReplaceChild("r5", CubeListBuilder.create().texOffs(326, 66).addBox(-5F, 0F, -5.5F, 5F, 2F, 3F),
                PartPose.offsetAndRotation(-6F, -3F, 0F, 0F, 0F, 0.24435F));
        p_body.addOrReplaceChild("r6", CubeListBuilder.create().texOffs(342, 66).addBox(0F, 0F, -5.5F, 5F, 2F, 3F),
                PartPose.offsetAndRotation(6F, -3F, 0F, 0F, 0F, -0.24435F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-6F, -12F, -4F, 12F, 12F, 10F)
                .texOffs(428, 54).addBox(-5F, -9F, -5F, 10F, 9F, 1F)
                .texOffs(438, 66).addBox(-6F, -11F, -6F, 12F, 3F, 2F)
                .texOffs(278, 66).addBox(-6F, -8F, -6F, 2F, 4F, 2F)
                .texOffs(286, 66).addBox(4F, -8F, -6F, 2F, 4F, 2F)
                .texOffs(294, 66).addBox(-5F, -5F, -6F, 2F, 5F, 1F)
                .texOffs(300, 66).addBox(3F, -5F, -6F, 2F, 5F, 1F)
                .texOffs(150, 75).addBox(-6F, -12F, -5F, 12F, 2F, 1F)
                .texOffs(108, 38).addBox(-1.5F, -14F, -6F, 3F, 4F, 11F)
                .texOffs(494, 54).addBox(-8F, -11F, -2F, 2F, 6F, 3F)
                .texOffs(0, 66).addBox(6F, -11F, -2F, 2F, 6F, 3F)
                .texOffs(82, 66).addBox(-8.5F, -11F, -2F, 1F, 5F, 3F)
                .texOffs(90, 66).addBox(7.5F, -11F, -2F, 1F, 5F, 3F)
                .texOffs(10, 66).addBox(-9F, -14F, -2F, 2F, 6F, 3F)
                .texOffs(20, 66).addBox(7F, -14F, -2F, 2F, 6F, 3F)
                .texOffs(98, 66).addBox(-9.5F, -14F, -2F, 1F, 5F, 3F)
                .texOffs(106, 66).addBox(8.5F, -14F, -2F, 1F, 5F, 3F)
                .texOffs(30, 66).addBox(-10F, -17F, -2F, 2F, 6F, 3F)
                .texOffs(40, 66).addBox(8F, -17F, -2F, 2F, 6F, 3F)
                .texOffs(114, 66).addBox(-10.5F, -17F, -2F, 1F, 5F, 3F)
                .texOffs(122, 66).addBox(9.5F, -17F, -2F, 1F, 5F, 3F)
                .texOffs(130, 66).addBox(-11F, -19F, -2F, 2F, 5F, 3F)
                .texOffs(140, 66).addBox(9F, -19F, -2F, 2F, 5F, 3F)
                .texOffs(206, 66).addBox(-11.5F, -19F, -2F, 1F, 4F, 3F)
                .texOffs(214, 66).addBox(10.5F, -19F, -2F, 1F, 4F, 3F)
                .texOffs(306, 66).addBox(-12F, -20F, -2F, 2F, 3F, 3F)
                .texOffs(316, 66).addBox(10F, -20F, -2F, 2F, 3F, 3F)
                .texOffs(466, 66).addBox(-12F, -20F, -2F, 1F, 2F, 3F)
                .texOffs(474, 66).addBox(11F, -20F, -2F, 1F, 2F, 3F),
                PartPose.offset(0F, -20F, 0F));
        PartDefinition p_arm_right = p_body.addOrReplaceChild("arm_right", CubeListBuilder.create(),
                PartPose.offset(-12F, -14F, 0F));
        p_arm_right.addOrReplaceChild("r7", CubeListBuilder.create().texOffs(404, 0).addBox(-7F, 0F, -3.5F, 7F, 9F, 7F),
                PartPose.offsetAndRotation(2F, 1F, 0F, 0F, 0F, 0.12217F));
        p_arm_right.addOrReplaceChild("r8", CubeListBuilder.create().texOffs(120, 54).addBox(-9F, 7F, -5F, 9F, 2F, 10F),
                PartPose.offsetAndRotation(2F, 1F, 0F, 0F, 0F, 0.08727F));
        p_arm_right.addOrReplaceChild("r9", CubeListBuilder.create().texOffs(80, 0).addBox(-11F, -8F, -6F, 11F, 9F, 12F),
                PartPose.offsetAndRotation(3F, 0F, 0F, 0F, 0F, 0.27925F));
        p_arm_right.addOrReplaceChild("r10", CubeListBuilder.create().texOffs(0, 38).addBox(-13F, 0F, -7F, 13F, 2F, 14F),
                PartPose.offsetAndRotation(3F, 0F, 0F, 0F, 0F, 0.27925F));
        p_arm_right.addOrReplaceChild("r11", CubeListBuilder.create().texOffs(216, 0).addBox(-13F, -5F, -7F, 2F, 5F, 14F),
                PartPose.offsetAndRotation(3F, 0F, 0F, 0F, 0F, 0.27925F));
        p_arm_right.addOrReplaceChild("r12", CubeListBuilder.create().texOffs(176, 38).addBox(-1F, -11F, -7F, 2F, 11F, 3F),
                PartPose.offsetAndRotation(3F, 0F, 0F, 0F, 0F, 0.27925F));
        p_arm_right.addOrReplaceChild("r13", CubeListBuilder.create().texOffs(368, 54).addBox(-9F, -10F, -4F, 7F, 2F, 8F),
                PartPose.offsetAndRotation(3F, 0F, 0F, 0F, 0F, 0.27925F));
        p_arm_right.addOrReplaceChild("r14", CubeListBuilder.create().texOffs(406, 66).addBox(-4F, -11F, -7F, 5F, 2F, 3F),
                PartPose.offsetAndRotation(3F, 0F, 0F, 0F, 0F, 0.27925F));
        PartDefinition p_forearm_right = p_arm_right.addOrReplaceChild("forearm_right", CubeListBuilder.create(),
                PartPose.offset(-2F, 10F, 0F));
        p_forearm_right.addOrReplaceChild("r15", CubeListBuilder.create().texOffs(336, 0).addBox(-8.5F, 8F, -4.5F, 8F, 8F, 9F),
                PartPose.offsetAndRotation(4F, -9F, 0F, 0F, 0F, 0.08727F));
        p_forearm_right.addOrReplaceChild("r16", CubeListBuilder.create().texOffs(196, 54).addBox(-9F, 14F, -5F, 9F, 2F, 10F),
                PartPose.offsetAndRotation(4F, -9F, 0F, 0F, 0F, 0.08727F));
        p_forearm_right.addOrReplaceChild("r17", CubeListBuilder.create().texOffs(386, 38).addBox(-8F, 16F, -3.5F, 7F, 6F, 7F),
                PartPose.offsetAndRotation(4F, -9F, 0F, 0F, 0F, 0.08727F));
        PartDefinition p_sword = p_forearm_right.addOrReplaceChild("sword", CubeListBuilder.create(),
                PartPose.offset(-0.5F, 10F, 0F));
        p_sword.addOrReplaceChild("r18", CubeListBuilder.create().texOffs(150, 66).addBox(-2F, 5F, -2F, 4F, 4F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r19", CubeListBuilder.create().texOffs(272, 54).addBox(-1F, -5F, -1F, 2F, 10F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r20", CubeListBuilder.create().texOffs(172, 0).addBox(-2F, -8F, -9F, 4F, 3F, 18F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r21", CubeListBuilder.create().texOffs(482, 66).addBox(-1.5F, -6.5F, -10F, 3F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r22", CubeListBuilder.create().texOffs(492, 66).addBox(-1.5F, -6.5F, 8F, 3F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r23", CubeListBuilder.create().texOffs(0, 0).addBox(-1F, -40F, -3F, 2F, 32F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r24", CubeListBuilder.create().texOffs(16, 0).addBox(-1F, -40F, -6F, 2F, 32F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r25", CubeListBuilder.create().texOffs(26, 0).addBox(-1F, -40F, 3F, 2F, 32F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r26", CubeListBuilder.create().texOffs(222, 66).addBox(-1F, -43F, -2F, 2F, 3F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r27", CubeListBuilder.create().texOffs(502, 66).addBox(-1F, -43F, -4F, 2F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r28", CubeListBuilder.create().texOffs(0, 75).addBox(-1F, -43F, 2F, 2F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        p_sword.addOrReplaceChild("r29", CubeListBuilder.create().texOffs(234, 66).addBox(-1F, -46F, -2F, 2F, 3F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        PartDefinition p_arm_left = p_body.addOrReplaceChild("arm_left", CubeListBuilder.create(),
                PartPose.offset(12F, -14F, 0F));
        p_arm_left.addOrReplaceChild("r30", CubeListBuilder.create().texOffs(432, 0).addBox(0F, 0F, -3.5F, 7F, 9F, 7F),
                PartPose.offsetAndRotation(-2F, 1F, 0F, 0F, 0F, -0.12217F));
        p_arm_left.addOrReplaceChild("r31", CubeListBuilder.create().texOffs(158, 54).addBox(0F, 7F, -5F, 9F, 2F, 10F),
                PartPose.offsetAndRotation(-2F, 1F, 0F, 0F, 0F, -0.08727F));
        p_arm_left.addOrReplaceChild("r32", CubeListBuilder.create().texOffs(126, 0).addBox(0F, -8F, -6F, 11F, 9F, 12F),
                PartPose.offsetAndRotation(-3F, 0F, 0F, 0F, 0F, -0.27925F));
        p_arm_left.addOrReplaceChild("r33", CubeListBuilder.create().texOffs(54, 38).addBox(0F, 0F, -7F, 13F, 2F, 14F),
                PartPose.offsetAndRotation(-3F, 0F, 0F, 0F, 0F, -0.27925F));
        p_arm_left.addOrReplaceChild("r34", CubeListBuilder.create().texOffs(248, 0).addBox(11F, -5F, -7F, 2F, 5F, 14F),
                PartPose.offsetAndRotation(-3F, 0F, 0F, 0F, 0F, -0.27925F));
        p_arm_left.addOrReplaceChild("r35", CubeListBuilder.create().texOffs(186, 38).addBox(-1F, -11F, -7F, 2F, 11F, 3F),
                PartPose.offsetAndRotation(-3F, 0F, 0F, 0F, 0F, -0.27925F));
        p_arm_left.addOrReplaceChild("r36", CubeListBuilder.create().texOffs(398, 54).addBox(2F, -10F, -4F, 7F, 2F, 8F),
                PartPose.offsetAndRotation(-3F, 0F, 0F, 0F, 0F, -0.27925F));
        p_arm_left.addOrReplaceChild("r37", CubeListBuilder.create().texOffs(422, 66).addBox(-1F, -11F, -7F, 5F, 2F, 3F),
                PartPose.offsetAndRotation(-3F, 0F, 0F, 0F, 0F, -0.27925F));
        PartDefinition p_forearm_left = p_arm_left.addOrReplaceChild("forearm_left", CubeListBuilder.create(),
                PartPose.offset(2F, 10F, 0F));
        p_forearm_left.addOrReplaceChild("r38", CubeListBuilder.create().texOffs(370, 0).addBox(0.5F, 8F, -4.5F, 8F, 8F, 9F),
                PartPose.offsetAndRotation(-4F, -9F, 0F, 0F, 0F, -0.08727F));
        p_forearm_left.addOrReplaceChild("r39", CubeListBuilder.create().texOffs(234, 54).addBox(0F, 14F, -5F, 9F, 2F, 10F),
                PartPose.offsetAndRotation(-4F, -9F, 0F, 0F, 0F, -0.08727F));
        p_forearm_left.addOrReplaceChild("r40", CubeListBuilder.create().texOffs(414, 38).addBox(1F, 16F, -3.5F, 7F, 6F, 7F),
                PartPose.offsetAndRotation(-4F, -9F, 0F, 0F, 0F, -0.08727F));
        PartDefinition p_leg_right = p_root.addOrReplaceChild("leg_right", CubeListBuilder.create(),
                PartPose.offset(-5F, -22F, 0F));
        PartDefinition p_thigh_right = p_leg_right.addOrReplaceChild("thigh_right", CubeListBuilder.create()
                .texOffs(0, 54).addBox(-2.5F, 0F, -3F, 6F, 6F, 6F),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition p_shin_right = p_leg_right.addOrReplaceChild("shin_right", CubeListBuilder.create()
                .texOffs(196, 38).addBox(-4F, 10F, -5F, 8F, 4F, 9F)
                .texOffs(280, 54).addBox(-3F, 8F, -4.5F, 7F, 2F, 8F)
                .texOffs(442, 38).addBox(-3F, 3F, -3F, 6F, 6F, 6F)
                .texOffs(50, 66).addBox(-3F, -2F, -4F, 6F, 6F, 2F)
                .texOffs(8, 75).addBox(-3.5F, -3F, -5F, 7F, 2F, 2F)
                .texOffs(44, 75).addBox(-3.5F, 2F, -5F, 7F, 2F, 2F)
                .texOffs(246, 66).addBox(-4F, -1F, -5F, 2F, 4F, 2F)
                .texOffs(262, 66).addBox(2F, -1F, -5F, 2F, 4F, 2F),
                PartPose.offset(0F, 8F, 0F));
        PartDefinition p_leg_left = p_root.addOrReplaceChild("leg_left", CubeListBuilder.create(),
                PartPose.offset(5F, -22F, 0F));
        PartDefinition p_thigh_left = p_leg_left.addOrReplaceChild("thigh_left", CubeListBuilder.create()
                .texOffs(24, 54).addBox(-3.5F, 0F, -3F, 6F, 6F, 6F),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition p_shin_left = p_leg_left.addOrReplaceChild("shin_left", CubeListBuilder.create()
                .texOffs(230, 38).addBox(-4F, 10F, -5F, 8F, 4F, 9F)
                .texOffs(310, 54).addBox(-4F, 8F, -4.5F, 7F, 2F, 8F)
                .texOffs(466, 38).addBox(-3F, 3F, -3F, 6F, 6F, 6F)
                .texOffs(66, 66).addBox(-3F, -2F, -4F, 6F, 6F, 2F)
                .texOffs(26, 75).addBox(-3.5F, -3F, -5F, 7F, 2F, 2F)
                .texOffs(62, 75).addBox(-3.5F, 2F, -5F, 7F, 2F, 2F)
                .texOffs(254, 66).addBox(2F, -1F, -5F, 2F, 4F, 2F)
                .texOffs(270, 66).addBox(-4F, -1F, -5F, 2F, 4F, 2F),
                PartPose.offset(0F, 8F, 0F));
        return LayerDefinition.create(mesh, 512, 128).bakeRoot();
    }

    static ModelPart ooze() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p_root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offset(0F, 24F, 0F));
        PartDefinition p_puddle = p_root.addOrReplaceChild("puddle", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-15F, -1F, -11F, 30F, 1F, 23F)
                .texOffs(56, 24).addBox(-10F, -1F, -15F, 20F, 1F, 4F)
                .texOffs(104, 24).addBox(-11F, -1F, 12F, 22F, 1F, 4F)
                .texOffs(350, 0).addBox(15F, -1F, -4F, 4F, 1F, 11F)
                .texOffs(440, 0).addBox(-20F, -1F, -7F, 5F, 1F, 9F),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition p_body = p_root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(106, 0).addBox(-12F, -4F, -8F, 24F, 4F, 18F)
                .texOffs(190, 0).addBox(-10F, -8F, -6F, 20F, 4F, 15F)
                .texOffs(260, 0).addBox(-8F, -11F, -4F, 15F, 3F, 11F)
                .texOffs(404, 0).addBox(-6F, -14F, -2F, 10F, 3F, 8F),
                PartPose.offset(0F, -1F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(312, 0).addBox(-7F, -4F, -6F, 13F, 7F, 6F)
                .texOffs(20, 24).addBox(-7F, -5F, -5F, 13F, 1F, 5F)
                .texOffs(156, 24).addBox(-5F, -2F, -6.5F, 2F, 2F, 1F)
                .texOffs(162, 24).addBox(2F, -2F, -6.5F, 2F, 2F, 1F),
                PartPose.offset(-4F, -3F, -7F));
        PartDefinition p_arm_right = p_root.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(468, 0).addBox(-2F, -2F, -5F, 4F, 3F, 7F)
                .texOffs(0, 24).addBox(-4F, 0F, -9F, 5F, 2F, 5F)
                .texOffs(186, 24).addBox(0F, 1F, -11F, 1F, 1F, 2F)
                .texOffs(192, 24).addBox(-2F, 1F, -11F, 1F, 1F, 2F)
                .texOffs(198, 24).addBox(-4F, 1F, -11F, 1F, 1F, 2F),
                PartPose.offset(-14F, -2F, -6F));
        PartDefinition p_arm_left = p_root.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(380, 0).addBox(-2F, -3F, -7F, 4F, 4F, 8F)
                .texOffs(490, 0).addBox(-3F, 0F, -11F, 6F, 2F, 5F)
                .texOffs(168, 24).addBox(2F, 1F, -13F, 1F, 1F, 2F)
                .texOffs(174, 24).addBox(0F, 1F, -13F, 1F, 1F, 2F)
                .texOffs(180, 24).addBox(-2F, 1F, -13F, 1F, 1F, 2F),
                PartPose.offset(10F, -2F, -6F));
        return LayerDefinition.create(mesh, 512, 64).bakeRoot();
    }

    private VoidModels() {}
}
