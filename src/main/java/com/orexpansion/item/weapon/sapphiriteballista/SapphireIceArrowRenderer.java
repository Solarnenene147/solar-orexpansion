package com.orexpansion.item.weapon.sapphiriteballista;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.client.mesh.MeshDrawer;
import com.orexpansion.client.mesh.ProjectileMeshes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** Mũi tên băng 3D: đầu tinh thể, gai băng lỉa chỉa, xoáy khi bay. */
public class SapphireIceArrowRenderer extends EntityRenderer<SapphireIceArrowEntity> {

    public SapphireIceArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SapphireIceArrowEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int light) {
        if (entity.isZone()) return;
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() / 2, 0);
        MeshDrawer.faceMotion(pose, entity);
        pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * 6.0F));
        MeshDrawer.draw(ProjectileMeshes.ICE_ARROW, pose, buffers, light);
        pose.popPose();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(SapphireIceArrowEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
