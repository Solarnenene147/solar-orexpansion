package com.orexpansion.item.weapon.sunstonecannon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Tia sáng phát quang: lõi trắng + 2 lớp hào quang vàng, to dần theo số thanh. */
public class SunBeamRenderer extends EntityRenderer<SunBeamEntity> {

    public SunBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SunBeamEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        Vector3f end = new Vector3f(entity.end());
        if (end.lengthSquared() < 0.01F) return;
        float fade = Math.max(0, 1.0F - (entity.tickCount + partialTick) / SunBeamEntity.LIFE);
        float width = (0.03F + 0.025F * entity.bars()) * (0.4F + 0.6F * fade);

        Vector3f dir = new Vector3f(end).normalize();
        Vector3f helper = Math.abs(dir.y) > 0.95F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f a = new Vector3f(dir).cross(helper).normalize();
        Vector3f b = new Vector3f(dir).cross(a).normalize();

        VertexConsumer out = buffer.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        tube(out, matrix, a, b, end, width, 1.0F, 1.0F, 0.9F, fade);
        tube(out, matrix, a, b, end, width * 2.0F, 1.0F, 0.8F, 0.25F, fade * 0.55F);
        tube(out, matrix, a, b, end, width * 3.5F, 1.0F, 0.35F, 0.1F, fade * 0.25F);
    }

    private static void tube(VertexConsumer out, Matrix4f matrix, Vector3f a, Vector3f b, Vector3f end,
                             float w, float r, float g, float bl, float alpha) {
        Vector3f[] corners = {
                new Vector3f(a).mul(w), new Vector3f(b).mul(w),
                new Vector3f(a).mul(-w), new Vector3f(b).mul(-w)};
        for (int i = 0; i < 4; i++) {
            Vector3f p = corners[i];
            Vector3f q = corners[(i + 1) % 4];
            Vector3f pe = new Vector3f(p).add(end);
            Vector3f qe = new Vector3f(q).add(end);
            // hai chiều để nhìn từ phía nào cũng thấy
            for (Vector3f v : new Vector3f[]{p, q, qe, pe, pe, qe, q, p}) {
                out.vertex(matrix, v.x, v.y, v.z).color(r, g, bl, alpha).endVertex();
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SunBeamEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
