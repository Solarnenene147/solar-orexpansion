package com.orexpansion.item.weapon.shattergemsatellites;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class SatelliteBoltRenderer extends EntityRenderer<SatelliteBoltEntity> {
    public SatelliteBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SatelliteBoltEntity bolt, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        net.minecraft.world.phys.Vec3 v = bolt.getDeltaMovement();
        if (v.lengthSqr() > 1.0E-4) {
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(v.x, v.z)));
            pose.mulPose(Axis.XP.rotation((float) Math.acos(v.normalize().y)));
        }
        pose.mulPose(Axis.YP.rotationDegrees((bolt.tickCount + partialTick) * 20));
        CrystalMesh.draw(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(CrystalMesh.TEXTURE)),
                0.06F, 0.16F, 1.0F);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SatelliteBoltEntity entity) {
        return CrystalMesh.TEXTURE;
    }
}
