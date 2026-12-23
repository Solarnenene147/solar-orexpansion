package com.orexpansion.item.weapon.shattergemsatellites;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;

public class SatelliteSwarmRenderer extends EntityRenderer<SatelliteSwarmEntity> {
    public SatelliteSwarmRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SatelliteSwarmEntity swarm, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        Player owner = swarm.owner();
        if (owner == null) return;
        float time = swarm.tickCount + partialTick;
        float fade = swarm.fade(partialTick);
        float form = swarm.form(partialTick);
        float left = Mth.clamp(swarm.shield() / SatelliteSwarmEntity.maxShield(swarm.satellites()), 0, 1);

        int n = swarm.crystals();
        int cols = n == 4 ? 2 : 4;
        int rows = n / cols;
        float cellW = 1.4F / cols;
        float cellH = 1.5F / rows;
        float viewYaw = owner.getViewYRot(partialTick);
        double rad = Math.toRadians(viewYaw);

        boolean firstPerson = owner == Minecraft.getInstance().player
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        float shieldAlpha = firstPerson ? 0.11F + 0.09F * left : 0.35F + 0.55F * left;

        float pitch = owner.getViewXRot(partialTick);
        Vec3 forward = owner.getViewVector(partialTick);
        Vec3 up = owner.getUpVector(partialTick);
        Vec3 side = new Vec3(Math.cos(rad), 0, Math.sin(rad));

        pose.pushPose();
        Vec3 offset = owner.getPosition(partialTick).subtract(swarm.getPosition(partialTick));
        pose.translate(offset.x, offset.y, offset.z);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(CrystalMesh.TEXTURE));

        for (int i = 0; i < n; i++) {
            // khiên lấy tâm là điểm đang nhìn, nên luôn ở giữa màn hình
            double x = (i % cols - (cols - 1) / 2.0) * cellW;
            double dy = (i / cols + 0.5) * cellH - 0.75;   // 0.75 = nửa chiều cao khiên
            double z = 1.2 - x * x * 0.25;                 // khoảng cách tới mắt
            Vec3 wall = new Vec3(0, owner.getEyeHeight(), 0)
                    .add(side.scale(x))
                    .add(up.scale(dy))
                    .add(forward.scale(z));
            Vec3 p = swarm.orbit(i, time).lerp(wall, form);

            float alpha = Mth.lerp(form, 0.9F, shieldAlpha) * fade;
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            pose.mulPose(Axis.YP.rotationDegrees(-viewYaw * form + ((time * 2 + i * 40) % 360) * (1 - form)));
            pose.mulPose(Axis.XP.rotationDegrees(pitch * form));
            pose.scale(1, 1, 1 - 0.6F * form);
            CrystalMesh.draw(pose, out, Mth.lerp(form, 0.09F, cellW * 0.5F),
                    Mth.lerp(form, 0.19F, cellH * 0.55F), alpha);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SatelliteSwarmEntity entity) {
        return CrystalMesh.TEXTURE;
    }
}
