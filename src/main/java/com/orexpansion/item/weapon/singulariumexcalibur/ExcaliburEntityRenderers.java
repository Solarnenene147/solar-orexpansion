package com.orexpansion.item.weapon.singulariumexcalibur;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.render.GlowBox;
import com.orexpansion.registry.ModEntities;
import net.minecraft.client.renderer.MultiBufferSource;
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
        event.registerEntityRenderer(ModEntities.LIGHT_SHOT.get(), Shot::new);
        event.registerEntityRenderer(ModEntities.RIFT.get(), Rift::new);
        event.registerEntityRenderer(ModEntities.VOID_SUMMON.get(), Summon::new);
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        ExcaliburRenderer.ALL.forEach(event::register);
    }

    static class Shot extends EntityRenderer<LightShotEntity> {
        Shot(EntityRendererProvider.Context context) { super(context); }

        @Override
        public void render(LightShotEntity e, float yaw, float partial, PoseStack pose,
                           MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((e.tickCount + partial) * 25));
            pose.mulPose(Axis.XP.rotationDegrees((e.tickCount + partial) * 17));
            GlowBox.draw(pose, buffers, -1.5F, -1.5F, -1.5F, 1.5F, 1.5F, 1.5F, 0.9F, 1.0F, 1.0F, 0.9F);
            GlowBox.draw(pose, buffers, -3, -3, -3, 3, 3, 3, 0.2F, 0.8F, 1.0F, 0.3F);
            pose.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(LightShotEntity e) { return SolidBox.WHITE; }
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
                case VoidSummonEntity.AMALGAM -> {
                    SolidBox.draw(pose, buffers, light, DARK, -9, 6, -7, 9, 24, 7);
                    for (int i = 0; i < 4 + e.fed(); i++) { // các mảnh bị nhào vào nhau
                        pose.pushPose();
                        pose.translate(0, 15 / 16.0F, 0);
                        pose.mulPose(Axis.YP.rotationDegrees(i * 77 + t * 2));
                        pose.mulPose(Axis.XP.rotationDegrees(i * 53));
                        SolidBox.draw(pose, buffers, light, i % 2 == 0 ? PLATE : DARK, -2, 6, -2, 2, 14, 2);
                        GlowBox.draw(pose, buffers, -1, 14, -1, 1, 16, 1, 0.8F, 0.3F, 1.0F, 0.8F);
                        pose.popPose();
                    }
                    eyes(pose, buffers, 18, -7);
                    leg(pose, buffers, light, -5, 7, swing);
                    leg(pose, buffers, light, 5, 7, -swing);
                }
                default -> {
                    boolean knight = e.kind() == VoidSummonEntity.KNIGHT;
                    leg(pose, buffers, light, -2, 12, swing);
                    leg(pose, buffers, light, 2, 12, -swing);
                    SolidBox.draw(pose, buffers, light, knight ? PLATE : DARK, -4, 12, -2, 4, 24, 2);
                    SolidBox.draw(pose, buffers, light, DARK, -4, 24, -4, 4, 32, 4);
                    eyes(pose, buffers, 28, -4);
                    arm(pose, buffers, light, -5.5F, -swing);
                    arm(pose, buffers, light, 5.5F, attack > 0 ? -90 * Mth.sin(attack * Mth.PI) - 30 : swing);
                    if (knight) {
                        SolidBox.draw(pose, buffers, light, PLATE, -8, 21, -3, -4, 25, 3);
                        SolidBox.draw(pose, buffers, light, PLATE, 4, 21, -3, 8, 25, 3);
                        GlowBox.draw(pose, buffers, -0.5F, 31.5F, -0.5F, 0.5F, 37, 0.5F, 0.7F, 0.2F, 1.0F, 0.9F);
                        pose.pushPose(); // đại đao
                        pose.translate(5.5F / 16, 22 / 16.0F, 0);
                        pose.mulPose(Axis.XP.rotationDegrees(attack > 0 ? 90 * Mth.sin(attack * Mth.PI) + 30 : 15));
                        SolidBox.draw(pose, buffers, light, DARK, -0.5F, -10, -22, 0.5F, -6, -2);
                        GlowBox.draw(pose, buffers, -0.8F, -10.5F, -22, 0.8F, -9, -2, 0.2F, 0.85F, 1.0F, 0.8F);
                        pose.popPose();
                    }
                }
            }
            pose.popPose();
            super.render(e, yaw, partial, pose, buffers, light);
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
        public ResourceLocation getTextureLocation(VoidSummonEntity e) { return SolidBox.WHITE; }
    }
}
