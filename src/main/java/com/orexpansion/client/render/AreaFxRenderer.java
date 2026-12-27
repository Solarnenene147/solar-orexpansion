package com.orexpansion.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.util.AreaFxEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** Khối vuông xanh của Requiem và vòng tròn hoàng gia của Scepter. */
public class AreaFxRenderer extends EntityRenderer<AreaFxEntity> {

    public AreaFxRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(AreaFxEntity entity, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float grow = Math.min(1.0F, (entity.tickCount + partial) / 8.0F);
        float h = entity.radius() * 16.0F * grow;
        pose.pushPose();
        if (entity.kind() == AreaFxEntity.CUBE) {
            Vector3f from = entity.offset(); // bay từ tay người dùng tới đích
            pose.translate(from.x * (1 - grow), from.y * (1 - grow), from.z * (1 - grow));
            if (h > 0.5F) cube(pose, buffers, h);
        } else {
            pose.translate(0, 0.08, 0);
            ring(pose, buffers, h, 1.0F, 0.75F, 0.15F, (entity.tickCount + partial) * 3.0F);
            ring(pose, buffers, h * 0.7F, 0.15F, 0.95F, 0.4F, -(entity.tickCount + partial) * 4.0F);
        }
        pose.popPose();
    }

    private static void cube(PoseStack pose, MultiBufferSource buffers, float h) {
        GlowBox.draw(pose, buffers, -h, -h, -h, h, h, h, 0.1F, 0.35F, 1.0F, 0.08F);
        float t = 1.2F; // độ dày cạnh
        for (float a : new float[]{-h, h}) {
            for (float b : new float[]{-h, h}) {
                GlowBox.draw(pose, buffers, -h, a - t, b - t, h, a + t, b + t, 0.2F, 0.6F, 1.0F, 0.7F);
                GlowBox.draw(pose, buffers, a - t, -h, b - t, a + t, h, b + t, 0.2F, 0.6F, 1.0F, 0.7F);
                GlowBox.draw(pose, buffers, a - t, b - t, -h, a + t, b + t, h, 0.2F, 0.6F, 1.0F, 0.7F);
            }
        }
    }

    private static void ring(PoseStack pose, MultiBufferSource buffers, float radius,
                             float r, float g, float b, float spin) {
        int parts = 48;
        float half = (float) (Math.PI * radius / parts) * 1.05F;
        for (int i = 0; i < parts; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(spin + i * 360.0F / parts));
            GlowBox.draw(pose, buffers, -half, 0, radius - 1.5F, half, 1.0F, radius, r, g, b, 0.8F);
            if (i % 6 == 0) { // gai vương miện
                GlowBox.draw(pose, buffers, -1.0F, 0, radius, 1.0F, 8.0F, radius + 1.5F, r, g, b, 0.6F);
            }
            pose.popPose();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(AreaFxEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
