package com.orexpansion.item.weapon.cobaltiteanchor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

import org.joml.Quaternionf;

public class CobaltiteAnchorRenderer extends EntityRenderer<CobaltiteAnchorEntity> {

    private static final ResourceLocation CHAIN_TEXTURE = new ResourceLocation(OrExpansion.MOD_ID,
            "textures/entity/weapon/cobaltite_anchor/chain.png");

    private static final double HALF_WIDTH = 0.06;  // chain thickness
    private static final double SEGMENT    = 0.5;   // blocks of chain per texture repeat

    private final ItemRenderer itemRenderer;

    public CobaltiteAnchorRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(CobaltiteAnchorEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        Entity owner = entity.getOwner();
        float centerY = entity.getBbHeight() * 0.5F;

        Vec3 toOwner = new Vec3(0.0, 1.0, 0.0);
        if (owner != null) {
            Vec3 anchorPos = entity.getPosition(partialTick).add(0.0, centerY, 0.0);
            Vec3 ownerPos = owner.getPosition(partialTick).add(0.0, owner.getBbHeight() * 0.6, 0.0);
            toOwner = ownerPos.subtract(anchorPos);
        }
        double length = toOwner.length();
        Vec3 dir = length > 0.01 ? toOwner.scale(1.0 / length) : new Vec3(0.0, 1.0, 0.0);

        pose.pushPose();
        pose.translate(0.0, centerY, 0.0);

        // Chain: from the anchor's ring to the owner
        if (owner != null) {
            renderChain(pose, buffer, light, dir.scale(0.45), toOwner);
        }

        // Anchor: ring toward the owner, flukes leading; spins slowly around its shank
        pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) dir.x, (float) dir.y, (float) dir.z));
        pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 25.0F));
        pose.scale(0.8F, 0.8F, 0.8F);
        itemRenderer.renderStatic(entity.getItem(), ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffer, entity.level(), entity.getId());
        pose.popPose();

        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    // ---- 3D chain: two crossed textured strips, repeated every SEGMENT blocks ----
    private void renderChain(PoseStack pose, MultiBufferSource buffer, int light, Vec3 start, Vec3 end) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length < 0.05) return;

        Vec3 dir = delta.scale(1.0 / length);
        Vec3 up = Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side1 = dir.cross(up).normalize().scale(HALF_WIDTH);
        Vec3 side2 = dir.cross(side1).normalize().scale(HALF_WIDTH);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(CHAIN_TEXTURE));
        PoseStack.Pose last = pose.last();

        int segments = Math.min(120, (int) Math.ceil(length / SEGMENT));
        for (int i = 0; i < segments; i++) {
            double t0 = i * SEGMENT / length;
            double t1 = Math.min(1.0, (i + 1) * SEGMENT / length);
            Vec3 a = start.add(delta.scale(t0));
            Vec3 b = start.add(delta.scale(t1));
            float v1 = (float) ((t1 - t0) * length / SEGMENT);

            quad(vc, last, a, b, side1, 0.0F, 3.0F / 16.0F, v1, light);
            quad(vc, last, a, b, side2, 3.0F / 16.0F, 6.0F / 16.0F, v1, light);
        }
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 side,
                             float u0, float u1, float v1, int light) {
        Vec3 n = b.subtract(a).cross(side).normalize();
        vertex(vc, pose, a.subtract(side), u0, 0.0F, light, n);
        vertex(vc, pose, a.add(side),      u1, 0.0F, light, n);
        vertex(vc, pose, b.add(side),      u1, v1,   light, n);
        vertex(vc, pose, b.subtract(side), u0, v1,   light, n);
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
    public ResourceLocation getTextureLocation(CobaltiteAnchorEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}