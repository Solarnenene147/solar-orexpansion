package com.orexpansion.item.weapon.singulariumexcalibur;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.render.GlowBox;
import com.orexpansion.registry.ModEntities;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ExcaliburEntityRenderers {

    private static final int FULLBRIGHT = 0xF000F0;

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.LIGHT_SHOT.get(), context -> new com.orexpansion.client.mesh.MeshProjectileRenderer<>(context,
                        e -> com.orexpansion.client.mesh.ProjectileMeshes.LIGHT_SHOT, 22F, 1.0F));
        event.registerEntityRenderer(ModEntities.RIFT.get(), Rift::new);
        event.registerEntityRenderer(ModEntities.VOID_SUMMON.get(), Summon::new);
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        ExcaliburRenderer.ALL.forEach(event::register);
    }

    static class Rift extends EntityRenderer<RiftEntity> {
        Rift(EntityRendererProvider.Context context) { super(context); }

        @Override
        public void render(RiftEntity e, float yaw, float partial, PoseStack pose,
                           MultiBufferSource buffers, int light) {
            float t = e.tickCount + partial;
            pose.pushPose();
            switch (e.kind()) {
                case RiftEntity.SLASH -> {
                    pose.mulPose(Axis.YP.rotationDegrees(e.getId() * 67 % 360));
                    pose.mulPose(Axis.ZP.rotationDegrees(e.getId() * 41 % 120 - 60));
                    float len = 20 * Math.min(1, t / 4), w = Math.max(0.1F, 1.4F * (1 - t / 40));
                    SolidBox.draw(pose, buffers, FULLBRIGHT, 0x07010F, -len, -w * 0.5F, -0.3F, len, w * 0.5F, 0.3F);
                    GlowBox.draw(pose, buffers, -len, -w, -0.6F, len, w, 0.6F, 0.6F, 0.2F, 1.0F, 0.5F);
                    GlowBox.draw(pose, buffers, -len * 0.7F, w, -0.3F, len * 0.5F, w + 0.5F, 0.3F, 0.3F, 0.9F, 1.0F, 0.8F);
                }
                case RiftEntity.BEAM -> {
                    Vector3f d = e.vec();
                    float length = d.length() * 16;
                    pose.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
                    pose.mulPose(Axis.XP.rotation((float) -Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
                    float w = Math.max(0, 1 - t / 8);
                    GlowBox.draw(pose, buffers, -w, -w, 0, w, w, length, 0.95F, 1.0F, 1.0F, 0.9F);
                    GlowBox.draw(pose, buffers, -w * 3, -w * 3, 0, w * 3, w * 3, length, 0.5F, 0.3F, 1.0F, 0.35F);
                }
                case RiftEntity.ORB -> ball(pose, buffers, 6, t);
                case RiftEntity.VORTEX -> ball(pose, buffers, 9 * Math.min(1, t / 10), t);
                default -> ball(pose, buffers, 18 * Math.min(1, t / 10), t);
            }
            pose.popPose();
        }

        /** Lõi đen, vành bồi tụ tím nghiêng và quầng xanh. */
        private static void ball(PoseStack pose, MultiBufferSource buffers, float r, float t) {
            for (int i = 0; i < 3; i++) { // ba hộp xoay lệch nhau cho giống khối cầu
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(i * 30));
                pose.mulPose(Axis.XP.rotationDegrees(i * 30));
                float c = r * 0.6F;
                SolidBox.draw(pose, buffers, FULLBRIGHT, 0x000000, -c, -c, -c, c, c, c);
                pose.popPose();
            }
            pose.mulPose(Axis.ZP.rotationDegrees(20));
            pose.mulPose(Axis.YP.rotationDegrees(t * 14));
            for (int i = 0; i < 24; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(i * 15));
                float half = r * 0.19F;
                GlowBox.draw(pose, buffers, -half, -0.6F, r * 1.15F, half, 0.6F, r * 1.45F, 0.8F, 0.25F, 1.0F, 0.85F);
                GlowBox.draw(pose, buffers, -half, -0.3F, r * 1.45F, half * 0.5F, 0.3F, r * 1.75F, 0.25F, 0.8F, 1.0F, 0.6F);
                pose.popPose();
            }
        }

        @Override
        public ResourceLocation getTextureLocation(RiftEntity e) { return SolidBox.WHITE; }
    }

    static class Summon extends EntityRenderer<VoidSummonEntity> {
        private static final int DARK = 0x17121F, PLATE = 0x3B2F52;
        private static final ResourceLocation KNIGHT_TEXTURE =
                new ResourceLocation(OrExpansion.MOD_ID, "textures/entity/void_knight.png");
        private static final ResourceLocation OOZE_TEXTURE =
                new ResourceLocation(OrExpansion.MOD_ID, "textures/entity/void_amalgam.png");
        /** Tỉ lệ vẽ: kỵ sĩ cao khoảng 3.1 block. */
        private static final float KNIGHT_SCALE = 0.76F;
        /** Kéo dài chân cho cân dáng người (1 = đúng model gốc). */
        private static final float LEG_STRETCH = 1.18F;

        private final ModelPart knight = VoidModels.knight().getChild("root");
        private final ModelPart ooze = VoidModels.ooze().getChild("root");

        Summon(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.3F;
        }

        @Override
        public void render(VoidSummonEntity e, float yaw, float partial, PoseStack pose,
                           MultiBufferSource buffers, int light) {
            float t = e.tickCount + partial;
            float swing = Mth.sin(t * 0.6F) * (e.getDeltaMovement().horizontalDistanceSqr() > 0.0004 ? 35 : 4);
            float attack = e.getAttackAnim(partial);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
            if (e.kind() == VoidSummonEntity.KNIGHT || e.kind() == VoidSummonEntity.AMALGAM) {
                model(e, partial, t, pose, buffers, light);
                pose.popPose();
                super.render(e, yaw, partial, pose, buffers, light);
                return;
            }
            pose.scale(e.size(), e.size(), e.size());
            // Toạ độ: mặt hướng -Z, gốc ở chân
            switch (e.kind()) {
                case VoidSummonEntity.FLYER -> {
                    SolidBox.draw(pose, buffers, light, DARK, -4, 6, -4, 4, 14, 4);
                    eyes(pose, buffers, 10, -4);
                    for (int side : new int[]{-1, 1}) {
                        pose.pushPose();
                        pose.translate(side * 4 / 16.0F, 12 / 16.0F, 0);
                        pose.mulPose(Axis.ZP.rotationDegrees(side * Mth.sin(t * 0.9F) * 40));
                        SolidBox.draw(pose, buffers, light, PLATE, side < 0 ? -12 : 0, -1, -2,
                                side < 0 ? 0 : 12, 0, 4);
                        pose.popPose();
                    }
                }
                default -> {
                    leg(pose, buffers, light, -2, 12, swing);
                    leg(pose, buffers, light, 2, 12, -swing);
                    SolidBox.draw(pose, buffers, light, DARK, -4, 12, -2, 4, 24, 2);
                    SolidBox.draw(pose, buffers, light, DARK, -4, 24, -4, 4, 32, 4);
                    eyes(pose, buffers, 28, -4);
                    arm(pose, buffers, light, -5.5F, -swing);
                    arm(pose, buffers, light, 5.5F, attack > 0 ? -90 * Mth.sin(attack * Mth.PI) - 30 : swing);
                }
            }
            pose.popPose();
            super.render(e, yaw, partial, pose, buffers, light);
        }

        /** Kỵ sĩ và khối hỗn tạp: model Blockbench kèm chuyển động đơn giản. */
        private void model(VoidSummonEntity e, float partial, float t, PoseStack pose,
                           MultiBufferSource buffers, int light) {
            boolean isKnight = e.kind() == VoidSummonEntity.KNIGHT;
            float attack = Mth.sin(e.getAttackAnim(partial) * Mth.PI);
            float walk = e.walkAnimation.position(partial);
            float amount = Math.min(1.0F, e.walkAnimation.speed(partial));
            float scale = isKnight ? KNIGHT_SCALE : e.size();
            pose.scale(-scale, -scale, scale);
            pose.translate(0, -1.5F, 0);
            ModelPart root = isKnight ? knight : ooze;
            root.getAllParts().forEach(ModelPart::resetPose);
            ModelPart body = root.getChild("body");
            ModelPart right = isKnight ? body.getChild("arm_right") : root.getChild("arm_right");
            ModelPart left = isKnight ? body.getChild("arm_left") : root.getChild("arm_left");
            if (isKnight) {
                poseKnight(root, body, right, left, walk, amount, attack, t);
            } else {
                float breathe = Mth.sin(t * 0.12F) * 0.06F;
                body.yScale = 1.0F + breathe;
                body.xScale = body.zScale = 1.0F - breathe * 0.5F;
                float crawl = Mth.sin(walk * 0.9F) * amount * 3.0F;
                right.z += crawl - attack * 5.0F;
                left.z += -crawl - attack * 5.0F;
                right.y -= attack * 4.0F;
                left.y -= attack * 4.0F;
            }
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture(e)));
            root.render(pose, out, light, OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(e.hurtTime > 0)));
        }

        /** Dáng đi người: hông nhún, gối gập khi đưa chân lên, tay vung ngược chân. */
        private static void poseKnight(ModelPart root, ModelPart body, ModelPart rightArm, ModelPart leftArm,
                                       float walk, float amount, float attack, float t) {
            float p = walk * 0.55F;
            float cos = Mth.cos(p), sin = Mth.sin(p);
            float breathe = Mth.sin(t * 0.07F);
            // chân thấp nhất khi đang sải rộng, cao nhất khi hai chân đi ngang nhau
            float drop = cos * cos * 3.0F * amount;
            float hipLift = 22.0F * (LEG_STRETCH - 1.0F);

            for (int side : new int[]{1, -1}) { // 1 = phải, -1 = trái
                String name = side > 0 ? "right" : "left";
                ModelPart leg = root.getChild("leg_" + name);
                leg.yScale = LEG_STRETCH;
                leg.y += drop - hipLift;
                leg.xRot = cos * side * 0.55F * amount;
                leg.getChild("thigh_" + name).yScale = 1.7F; // phủ kín khớp gối
                leg.getChild("shin_" + name).xRot = (Math.max(0, sin * side) * 0.9F + 0.06F) * amount;

                ModelPart arm = side > 0 ? rightArm : leftArm;
                // tay phải cầm đại đao nên vung ít hơn, mũi kiếm không bị hất lên
                float swing = side > 0 ? 0.12F : 0.4F;
                arm.xRot = -cos * side * swing * amount;
                arm.zRot = -side * (0.02F + breathe * 0.02F);
                arm.getChild("forearm_" + name).xRot = -0.1F - Math.max(0, cos * side) * swing * 0.8F * amount;
            }

            body.y += drop - hipLift + breathe * 0.25F * (1 - amount);
            body.xRot = 0.06F * amount + attack * 0.15F; // hơi chúi người về trước
            body.yRot = cos * 0.07F * amount - attack * 0.25F;
            body.zRot = sin * 0.035F * amount;
            ModelPart head = body.getChild("head");
            head.xRot = -body.xRot;
            head.yRot = -body.yRot + Mth.sin(t * 0.04F) * 0.15F * (1 - amount);

            // vung đại đao: nhấc cả cánh tay và gập khuỷu
            rightArm.xRot -= attack * 1.5F;
            rightArm.getChild("forearm_right").xRot -= attack * 0.4F;
        }

        private static ResourceLocation texture(VoidSummonEntity e) {
            return e.kind() == VoidSummonEntity.KNIGHT ? KNIGHT_TEXTURE : OOZE_TEXTURE;
        }

        private static void eyes(PoseStack pose, MultiBufferSource buffers, float y, float front) {
            SolidBox.draw(pose, buffers, FULLBRIGHT, 0x5DF0E0, -2.5F, y, front - 0.2F, -1, y + 1, front);
            SolidBox.draw(pose, buffers, FULLBRIGHT, 0x5DF0E0, 1, y, front - 0.2F, 2.5F, y + 1, front);
        }

        private static void leg(PoseStack pose, MultiBufferSource buffers, int light,
                                float x, float height, float swing) {
            pose.pushPose();
            pose.translate(x / 16, height / 16, 0);
            pose.mulPose(Axis.XP.rotationDegrees(swing));
            SolidBox.draw(pose, buffers, light, DARK, -2, -height, -2, 2, 0, 2);
            pose.popPose();
        }

        private static void arm(PoseStack pose, MultiBufferSource buffers, int light, float x, float swing) {
            pose.pushPose();
            pose.translate(x / 16, 22 / 16.0F, 0);
            pose.mulPose(Axis.XP.rotationDegrees(swing));
            SolidBox.draw(pose, buffers, light, DARK, -1.5F, -10, -1.5F, 1.5F, 2, 1.5F);
            pose.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(VoidSummonEntity e) {
            return e.kind() >= VoidSummonEntity.KNIGHT ? texture(e) : SolidBox.WHITE;
        }
    }
}
