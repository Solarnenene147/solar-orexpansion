package com.orexpansion.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Renderer chung cho đạn 3D: quay theo hướng bay và tự xoáy quanh trục. */
public class MeshProjectileRenderer<T extends Entity> extends EntityRenderer<T> {

    private final Function<T, Mesh> mesh;
    private final float spin;
    private final float scale;

    /** spin: số độ xoay mỗi tick. */
    public MeshProjectileRenderer(EntityRendererProvider.Context context, Function<T, Mesh> mesh,
                                  float spin, float scale) {
        super(context);
        this.mesh = mesh;
        this.spin = spin;
        this.scale = scale;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        // Bỏ qua 2 tick đầu khi còn sát mắt người bắn để đạn không che màn hình
        if (entity.tickCount < 2 && entityRenderDispatcher.camera.getPosition().distanceToSqr(entity.position()) < 12) {
            return;
        }
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() / 2, 0);
        MeshDrawer.faceMotion(pose, entity);
        pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * spin));
        pose.scale(scale, scale, scale);
        MeshDrawer.draw(mesh.apply(entity), pose, buffers, light);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
