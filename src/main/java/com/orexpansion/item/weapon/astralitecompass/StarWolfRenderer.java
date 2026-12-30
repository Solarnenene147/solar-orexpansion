package com.orexpansion.item.weapon.astralitecompass;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.client.mesh.Mesh;
import com.orexpansion.client.mesh.MeshDrawer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Sói trong suốt: tinh thể và sao nối nhau, chân chạy theo tốc độ. Trục +Z là phía trước. */
public class StarWolfRenderer extends EntityRenderer<StarWolfEntity> {

    public StarWolfRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(StarWolfEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(StarWolfEntity wolf, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        float swing = wolf.walkAnimation.position(partial);
        float amount = Math.min(1.0F, wolf.walkAnimation.speed(partial));
        float step = Mth.cos(swing * 0.66F) * amount * 0.7F;
        float wag = Mth.sin((wolf.tickCount + partial) * 0.12F + swing * 0.3F) * 0.3F;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, wolf.yBodyRotO, wolf.yBodyRot)));

        pose.pushPose();
        pose.translate(0, 1.0F, 0);       // model thân đặt gốc ở độ cao 16/16
        StarModels.draw(pose, buffers, "astralite_lupus/wolf_body");
        pose.popPose();

        pose.pushPose();
        pose.translate(0, 1.0F, -11 / 16.0F);
        pose.mulPose(Axis.YP.rotation(wag));
        StarModels.draw(pose, buffers, "astralite_lupus/wolf_tail");
        pose.popPose();

        // hai chân chéo nhau bước cùng nhịp
        leg(pose, buffers, -3.6F, 7, step);
        leg(pose, buffers, 3.6F, 7, -step);
        leg(pose, buffers, -3.2F, -8, -step);
        leg(pose, buffers, 3.2F, -8, step);

        // dải sao chòm Lupus xoay quanh sói
        Mesh m = new Mesh();
        float time = wolf.tickCount + partial;
        for (int i = 0; i < 10; i++) {
            float a = time * 0.09F + i * 0.628F;
            Vector3f p = new Vector3f(Mth.cos(a) * 1.05F, 0.35F + (i % 3) * 0.35F + Mth.sin(a * 2) * 0.12F,
                    Mth.sin(a) * 1.5F + 0.2F);
            StarMesh.star(m, p, i % 3 == 0 ? 0.08F : 0.05F, i % 2 == 0 ? 0xFFFFFFFF : 0xFF9FF6FF);
            StarMesh.line(m, p, new Vector3f(Mth.cos(a - 0.25F) * 1.05F, p.y, Mth.sin(a - 0.25F) * 1.5F + 0.2F),
                    0.02F, 0xFF8F9CFF);
        }
        MeshDrawer.draw(m, pose, buffers, LightTexture.FULL_BRIGHT);

        pose.popPose();
        super.render(wolf, yaw, partial, pose, buffers, light);
    }

    private static void leg(PoseStack pose, MultiBufferSource buffers, float x, float z, float angle) {
        pose.pushPose();
        pose.translate(x / 16, 13 / 16.0F, z / 16);
        pose.mulPose(Axis.XP.rotation(angle));
        pose.scale(Math.signum(x), 1, 1);   // mặt có sao của chân quay ra ngoài
        StarModels.draw(pose, buffers, "astralite_lupus/wolf_leg");
        pose.popPose();
    }
}
