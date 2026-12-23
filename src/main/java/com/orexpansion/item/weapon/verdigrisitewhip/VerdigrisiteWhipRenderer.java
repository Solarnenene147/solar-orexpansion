package com.orexpansion.item.weapon.verdigrisitewhip;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** Draws the lash as a wavy braided cord from the owner's hand to the tip. Client side only. */
public class VerdigrisiteWhipRenderer extends EntityRenderer<VerdigrisiteWhipEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(OrExpansion.MOD_ID,
            "textures/entity/weapon/verdigrisite_whip/whip.png");

    public static final ResourceLocation HOOK = new ResourceLocation(OrExpansion.MOD_ID,
            "item/weapon/verdigrisite_whip/hook");

    private static final double HALF_WIDTH = 0.05; // cord thickness

    public VerdigrisiteWhipRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(VerdigrisiteWhipEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        Entity owner = entity.getOwner();
        if (owner == null) return;

        // Hand position: right side, a little in front of the chest
        double yawRad = Math.toRadians(owner.getViewYRot(partialTick));
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
        Vec3 right = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
        Vec3 hand = owner.getPosition(partialTick)
                .add(0.0, owner.getEyeHeight() * 0.75, 0.0)
                .add(right.scale(0.35))
                .add(forward.scale(0.45));
        Vec3 tip = entity.getPosition(partialTick).add(0.0, entity.getBbHeight() * 0.5, 0.0);

        pose.pushPose();
        pose.translate(0.0, entity.getBbHeight() * 0.5, 0.0); // origin = the tip
        renderWhip(pose, buffer, light, Vec3.ZERO, hand.subtract(tip), entity.tickCount + partialTick);
        renderHook(entity, pose, buffer, light, tip.subtract(hand));
        pose.popPose();

        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    /** Đầu móc ở mũi dây, chĩa theo hướng từ tay ra. */
    private void renderHook(VerdigrisiteWhipEntity entity, PoseStack pose, MultiBufferSource buffer,
                            int light, Vec3 direction) {
        if (direction.lengthSqr() < 1.0E-4) return;
        Vec3 d = direction.normalize();
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
        pose.mulPose(Axis.XP.rotation((float) Math.acos(d.y)));
        pose.translate(0.0, 0.125, 0.0); // đáy móc nối vào đầu dây
        mc.getItemRenderer().render(entity.getItem(), ItemDisplayContext.NONE, false, pose, buffer,
                light, OverlayTexture.NO_OVERLAY, mc.getModelManager().getModel(HOOK));
        pose.popPose();
    }

    private void renderWhip(PoseStack pose, MultiBufferSource buffer, int light,
                            Vec3 start, Vec3 end, float time) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length < 0.05) return;

        Vec3 dir = delta.scale(1.0 / length);
        Vec3 up = Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 sideA = dir.cross(up).normalize();
        Vec3 sideB = dir.cross(sideA).normalize();
        Vec3 widthA = sideA.scale(HALF_WIDTH);
        Vec3 widthB = sideB.scale(HALF_WIDTH);

        double amplitude = Math.min(0.35, 0.05 + length * 0.03);
        int segments = Math.max(2, Math.min(80, (int) Math.ceil(length / 0.2)));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose last = pose.last();

        Vec3 prev = start;
        for (int i = 1; i <= segments; i++) {
            double t = (double) i / segments;
            double envelope = Math.sin(Math.PI * t);                      // both ends stay put
            double phase = t * Math.PI * 3.0 - time * 0.8;
            Vec3 cur = start.add(delta.scale(t))
                    .add(sideA.scale(Math.sin(phase) * amplitude * envelope))
                    .add(sideB.scale(Math.cos(phase) * amplitude * 0.4 * envelope));

            quad(vc, last, prev, cur, widthA, 0.0F, 3.0F / 16.0F, light);
            quad(vc, last, prev, cur, widthB, 3.0F / 16.0F, 6.0F / 16.0F, light);
            prev = cur;
        }
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 side,
                             float u0, float u1, int light) {
        Vec3 n = b.subtract(a).cross(side).normalize();
        vertex(vc, pose, a.subtract(side), u0, 0.0F, light, n);
        vertex(vc, pose, a.add(side),      u1, 0.0F, light, n);
        vertex(vc, pose, b.add(side),      u1, 1.0F, light, n);
        vertex(vc, pose, b.subtract(side), u0, 1.0F, light, n);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, Vec3 p,
                               float u, float v, int light, Vec3 n) {
        vc.vertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(pose.normal(), (float) n.x, (float) n.y, (float) n.z)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(VerdigrisiteWhipEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
