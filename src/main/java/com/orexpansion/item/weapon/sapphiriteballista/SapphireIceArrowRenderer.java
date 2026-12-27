package com.orexpansion.item.weapon.sapphiriteballista;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Mũi tên băng phát sáng vẽ bằng hình học. */
public class SapphireIceArrowRenderer extends EntityRenderer<SapphireIceArrowEntity> {

    public SapphireIceArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SapphireIceArrowEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 dir = entity.getDeltaMovement();
        if (entity.isZone() || dir.lengthSqr() < 1.0E-4) return;
        dir = dir.normalize();
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        Vec3 tip = dir.scale(0.7);
        Vec3 neck = dir.scale(0.2);
        for (Vec3 w : new Vec3[] {side, up}) {
            diamond(vc, m, tip, neck.add(w.scale(0.22)), dir.scale(-0.1), neck.subtract(w.scale(0.22)), 190, 245, 255, 230);
            diamond(vc, m, neck, w.scale(0.05), dir.scale(-2.2), w.scale(-0.05), 90, 190, 255, 160);
        }
    }

    private static void diamond(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                int r, int g, int bl, int alpha) {
        for (Vec3 p : new Vec3[] {a, b, c, d, d, c, b, a}) {
            vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, bl, alpha).endVertex();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(SapphireIceArrowEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
