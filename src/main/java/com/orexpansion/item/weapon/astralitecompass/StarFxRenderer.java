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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Vẽ mọi hiệu ứng bằng sao và đường nối. */
public class StarFxRenderer extends EntityRenderer<StarFxEntity> {

    public StarFxRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(StarFxEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(StarFxEntity fx, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        float age = fx.tickCount + partial;
        float t = Math.min(1.0F, age / fx.life());
        Vector3f travel = new Vector3f(fx.travel());
        Vector3f at = fx.kind() == StarFxEntity.FEATHER ? new Vector3f() : new Vector3f(travel).mul(t);
        Vector3f dir = travel.lengthSquared() < 1.0E-4F ? new Vector3f(0, 0, 1) : new Vector3f(travel).normalize();
        Vector3f side = new Vector3f(dir).cross(Math.abs(dir.y) > 0.95F ? new Vector3f(1, 0, 0)
                : new Vector3f(0, 1, 0)).normalize();
        Vector3f up = new Vector3f(side).cross(dir).normalize();
        int color = 0xFF000000 | fx.sign().color;
        int clear = 0x38000000 | fx.sign().color;
        float size = fx.size();
        Mesh m = new Mesh();

        switch (fx.kind()) {
            case StarFxEntity.ARROW -> {
                Vector3f tail = mix(at, dir, -size * 1.8F);
                StarMesh.line(m, tail, at, 0.07F, color);
                for (Vector3f wing : new Vector3f[] {side, new Vector3f(side).negate(), up, new Vector3f(up).negate()}) {
                    StarMesh.line(m, at, mix(mix(at, dir, -0.28F), wing, 0.14F), 0.05F, 0xFFFFFFFF);
                    StarMesh.line(m, mix(tail, dir, 0.22F), mix(tail, wing, 0.16F), 0.04F, color);
                }
                StarMesh.star(m, at, size * 0.2F, 0xFFFFFFFF);
            }
            case StarFxEntity.ZONE -> {
                circle(m, new Vector3f(0, 0.06F, 0), size, age * 0.03F, color, 10);
                circle(m, new Vector3f(0, 0.06F, 0), size * 0.7F, -age * 0.05F, color, 6);
            }
            case StarFxEntity.LION -> {
                // đầu sư tử: bờm 12 cánh, mắt, mũi, miệng há
                Vector3f[] mane = new Vector3f[12];
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6;
                    float r = i % 2 == 0 ? size : size * 0.68F;
                    mane[i] = local(at, side, up, dir, (float) Math.cos(a) * r, (float) Math.sin(a) * r * 0.75F, -0.4F);
                }
                shape(m, mane, true, color, clear);
                Vector3f eyeL = local(at, side, up, dir, -0.45F, 0.3F, 0.2F);
                Vector3f eyeR = local(at, side, up, dir, 0.45F, 0.3F, 0.2F);
                Vector3f nose = local(at, side, up, dir, 0, -0.15F, 0.6F);
                Vector3f jaw = local(at, side, up, dir, 0, -0.95F, 0.3F);
                for (Vector3f v : new Vector3f[] {eyeL, eyeR}) {
                    StarMesh.line(m, v, nose, 0.07F, color);
                    StarMesh.star(m, v, 0.17F, 0xFFFFFFFF);
                }
                StarMesh.line(m, nose, jaw, 0.07F, color);
                for (int i : new int[] {5, 7}) StarMesh.line(m, mane[i], jaw, 0.07F, color);
                // hai vệt rộng 4 block
                for (float x : new float[] {-2, 2}) {
                    StarMesh.line(m, local(at, side, up, dir, x, -1, 0), local(at, side, up, dir, x, -1, -1.5F),
                            0.07F, color);
                }
            }
            case StarFxEntity.DRAGON -> {
                Vector3f prev = null;
                for (int i = 0; i < 12; i++) {           // thân uốn lượn phía sau đầu
                    float back = i * 0.45F;
                    if (back > at.length()) break;
                    float wave = (float) Math.sin(age * 0.9F - i * 0.9F) * 0.3F * Math.min(1, i / 3F);
                    Vector3f p = local(at, side, up, dir, wave, 0, -back);
                    if (prev != null) StarMesh.line(m, prev, p, 0.12F, color);
                    StarMesh.star(m, p, 0.14F, color);
                    prev = p;
                }
                Vector3f tip = local(at, side, up, dir, 0, 0, 0.8F);
                for (float s : new float[] {-1, 1}) {
                    Vector3f brow = local(at, side, up, dir, s * 0.35F, 0.35F, 0.1F);
                    Vector3f horn = local(at, side, up, dir, s * 0.7F, 0.75F, -0.6F);
                    Vector3f jaw = local(at, side, up, dir, s * 0.3F, -0.4F, 0.3F);
                    Vector3f neck = local(at, side, up, dir, 0, 0, -0.3F);
                    shape(m, new Vector3f[] {tip, brow, neck, jaw}, true, color, clear);
                    StarMesh.line(m, brow, horn, 0.07F, color);
                    StarMesh.star(m, brow, 0.11F, 0xFFFFFFFF);
                }
            }
            case StarFxEntity.BURST -> {
                float r = size * (0.25F + 0.75F * t);
                circle(m, new Vector3f(), r, age * 0.1F, color, 9);
                for (int i = 0; i < 26; i++) {           // cầu sao nở ra
                    float y = 1 - i / 12.5F;
                    float h = (float) Math.sqrt(Math.max(0, 1 - y * y));
                    Vector3f p = new Vector3f((float) Math.cos(i * 2.4F) * h, y, (float) Math.sin(i * 2.4F) * h).mul(r);
                    StarMesh.star(m, p, 0.12F * (1.2F - t), i % 3 == 0 ? 0xFFFFFFFF : color);
                    StarMesh.line(m, new Vector3f(p).mul(0.75F), p, 0.03F, color);
                }
            }
            case StarFxEntity.SNAKE -> snake(fx, m, pose, buffers, age, dir, side);
            case StarFxEntity.RAVEN -> {
                float flap = (float) Math.sin(age * 0.8F) * 0.5F;
                Vector3f c = new Vector3f(at).add(0, travel.lengthSquared() < 1.0E-4F ? 0.8F : 0, 0);
                pose.pushPose();
                basis(pose, c, side, dir, up, size * 16 / 13F);
                StarModels.draw(pose, buffers, "astralite_corvus/raven_body");
                for (float wing : new float[] {1, -1}) {     // hai cánh đập quanh vai
                    pose.pushPose();
                    pose.scale(wing, 1, 1);
                    pose.translate(1.8F / 16, 0, 0);
                    pose.mulPose(Axis.YP.rotation(-flap));
                    StarModels.draw(pose, buffers, "astralite_corvus/raven_wing");
                    pose.popPose();
                }
                pose.popPose();
                for (int i = 0; i < 8; i++) {                // vòng sao và bụi lông quanh quạ
                    float a = age * 0.18F + i * 0.785F;
                    Vector3f p = new Vector3f(c).add((float) Math.cos(a) * size * 0.75F,
                            (float) Math.sin(a * 2) * 0.18F, (float) Math.sin(a) * size * 0.75F);
                    StarMesh.star(m, p, i % 2 == 0 ? 0.09F : 0.06F, i % 2 == 0 ? 0xFFFFFFFF : color);
                    StarMesh.line(m, p, new Vector3f(p).add(0, -0.28F, 0), 0.02F, color);
                }
            }
            case StarFxEntity.BLADE -> {
                Vector3f tip = local(at, side, up, dir, 0, 0, size * 0.8F);
                Vector3f l = local(at, side, up, dir, -0.13F, 0, 0);
                Vector3f r = local(at, side, up, dir, 0.13F, 0, 0);
                Vector3f end = local(at, side, up, dir, 0, 0, -size);
                shape(m, new Vector3f[] {tip, l, end, r}, true, color, 0x70000000 | fx.sign().color);
                StarMesh.star(m, tip, 0.07F, 0xFFFFFFFF);
            }
            case StarFxEntity.SHIELD -> {
                Entity owner = fx.level().getEntity(fx.ownerId());
                if (owner == null) return;
                Vec3 offset = owner.getPosition(partial).subtract(fx.getPosition(partial));
                Vector3f c = offset.toVector3f().add(0, 1.0F, 0);
                // lồng sao 2 vòng, mỗi vòng 8 đỉnh, chừa trống tầm mắt
                Vector3f[][] ring = new Vector3f[2][8];
                for (int k = 0; k < 2; k++) {
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4 + age * 0.04 + k * Math.PI / 8;
                        ring[k][i] = new Vector3f(c).add((float) Math.cos(a) * size * 0.85F,
                                k == 0 ? -0.55F : 0.95F, (float) Math.sin(a) * size * 0.85F);
                    }
                    shape(m, ring[k], false, color, clear);
                    for (Vector3f p : ring[k]) StarMesh.star(m, p, 0.07F, 0xFFFFFFFF);
                }
                for (int i = 0; i < 8; i++) {
                    Vector3f mid = new Vector3f(c).add((float) Math.cos(i * Math.PI / 4 + age * 0.04) * size,
                            0.2F, (float) Math.sin(i * Math.PI / 4 + age * 0.04) * size);
                    StarMesh.line(m, ring[0][i], mid, 0.025F, color);
                    StarMesh.line(m, mid, ring[1][i], 0.025F, color);
                    StarMesh.star(m, mid, 0.06F, color);
                }
            }
            case StarFxEntity.FEATHER -> {
                Vector3f tip = local(at, side, up, dir, 0, 0, size * 0.6F);
                Vector3f l = local(at, side, up, dir, -0.16F, 0, -size * 0.4F);
                Vector3f r = local(at, side, up, dir, 0.16F, 0, -size * 0.4F);
                Vector3f end = local(at, side, up, dir, 0, 0, -size * 1.2F);
                shape(m, new Vector3f[] {tip, l, end, r}, true, color, 0x90000000 | fx.sign().color);
                StarMesh.line(m, tip, end, 0.03F, 0xFFFFD86B);                // sống lông
                StarMesh.star(m, local(at, side, up, dir, 0, 0.02F, -size * 0.3F), 0.1F, 0xFFFFFFFF);
            }
            case StarFxEntity.HALO -> {
                Entity owner = fx.level().getEntity(fx.ownerId());
                if (owner == null) return;
                Vec3 feet = owner.getPosition(partial).subtract(fx.getPosition(partial));
                Vector3f base = feet.toVector3f();
                Vector3f c = new Vector3f(base).add(0, owner.getBbHeight() + 5.0F, 0);
                float fade = Math.min(1.0F, Math.min(age / 8.0F, (fx.life() - age) / 10.0F));
                if (fade <= 0) return;
                int alpha = (int) (fade * 255) << 24;
                int rgb = fx.sign().color;
                // hình chòm sao dựng đứng, luôn quay mặt về người nhìn
                Vector3f right = entityRenderDispatcher.cameraOrientation().transform(new Vector3f(1, 0, 0));
                Constellation sign = fx.sign();
                Vector3f[] p = new Vector3f[sign.stars.length];
                for (int i = 0; i < p.length; i++) {
                    p[i] = new Vector3f(c).add(new Vector3f(right).mul((sign.stars[i][0] - 8) * 0.18F))
                            .add(0, (8 - sign.stars[i][1]) * 0.18F, 0);
                }
                for (int[] edge : sign.lines) StarMesh.line(m, p[edge[0]], p[edge[1]], 0.05F, alpha | rgb);
                for (Vector3f star : p) StarMesh.star(m, star, 0.2F * fade, alpha | 0xFFFFFF);
                // cột hào quang hình nón rọi xuống chân
                int beam = (int) (fade * 45) << 24 | rgb;
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8 + age * 0.03, b = a + Math.PI / 8;
                    StarMesh.quad(m,
                            new Vector3f(c).add((float) Math.cos(a) * 0.5F, -1.4F, (float) Math.sin(a) * 0.5F),
                            new Vector3f(c).add((float) Math.cos(b) * 0.5F, -1.4F, (float) Math.sin(b) * 0.5F),
                            new Vector3f(base).add((float) Math.cos(b) * 1.5F, 0.05F, (float) Math.sin(b) * 1.5F),
                            new Vector3f(base).add((float) Math.cos(a) * 1.5F, 0.05F, (float) Math.sin(a) * 1.5F),
                            beam, Mesh.Layer.CLEAR);
                }
                circle(m, new Vector3f(base).add(0, 0.06F, 0), 1.5F, age * 0.05F, alpha | rgb, 8);
            }
            default -> { }
        }
        MeshDrawer.draw(m, pose, buffers, LightTexture.FULL_BRIGHT);
    }

    /** Một con rắn bò sát đất: thân uốn chữ S, đầu dùng model. size = số thứ tự trong đàn. */
    private void snake(StarFxEntity fx, Mesh m, PoseStack pose, MultiBufferSource buffers, float age,
                       Vector3f dir, Vector3f side) {
        float d = (float) Math.min(ConstellationSkills.SNAKE_REACH, age * ConstellationSkills.SNAKE_SPEED);
        float phase = fx.size() * 1.7F;
        Vector3f up = new Vector3f(0, 1, 0);
        Vector3f prev = null;
        Vector3f head = null;
        for (int i = 0; i < 14; i++) {
            float along = d - i * 0.2F;
            if (along < -0.4F) break;                 // phần đuôi còn chưa chui ra
            float wave = (float) Math.sin(along * 3.2F + phase) * 0.24F * Math.min(1.0F, i / 3.0F);
            Vector3f p = new Vector3f(dir).mul(along).add(new Vector3f(side).mul(wave));
            p.y = ground(fx, p) + 0.14F;
            float w = 0.24F * (1.0F - i / 17.0F);
            if (prev != null) {
                StarMesh.line(m, prev, p, w, i % 2 == 0 ? 0xFF6A4FC8 : 0xFF8F63DE);
                StarMesh.line(m, new Vector3f(prev).add(0, -w * 0.4F, 0), new Vector3f(p).add(0, -w * 0.4F, 0),
                        w * 0.7F, 0xFFE8B8FF);        // bụng sáng
            } else {
                head = p;
            }
            if (i % 2 == 1) StarMesh.star(m, new Vector3f(p).add(0, w * 0.75F, 0), w * 0.35F, 0xFF9FF6FF);
            prev = p;
        }
        if (head == null) return;
        pose.pushPose();
        basis(pose, new Vector3f(head).add(0, 0.05F, 0), side, dir, up, 1.6F);
        StarModels.draw(pose, buffers, "astralite_hydra/snake_head");
        pose.popPose();
    }

    /** Độ cao mặt đất (so với gốc hiệu ứng) tại điểm p, để rắn bò theo địa hình. */
    private static float ground(StarFxEntity fx, Vector3f p) {
        Vec3 at = fx.position().add(p.x, 0, p.z);
        HitResult hit = fx.level().clip(new ClipContext(at.add(0, 1.3, 0), at.add(0, -3, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, fx));
        return hit.getType() == HitResult.Type.MISS ? 0 : (float) (hit.getLocation().y - fx.getY());
    }

    /** Đặt gốc tại c, trục x/y/z của model trỏ theo ba vectơ (hệ thuận), phóng to scale lần. */
    private static void basis(PoseStack pose, Vector3f c, Vector3f x, Vector3f y, Vector3f z, float scale) {
        Matrix3f turn = new Matrix3f(x, y, z);
        pose.translate(c.x, c.y, c.z);
        pose.mulPoseMatrix(new Matrix4f(turn));
        pose.last().normal().mul(turn);
        pose.scale(scale, scale, scale);
    }

    private static Vector3f mix(Vector3f p, Vector3f dir, float d) {
        return new Vector3f(p).add(new Vector3f(dir).mul(d));
    }

    private static Vector3f local(Vector3f c, Vector3f side, Vector3f up, Vector3f dir, float x, float y, float z) {
        return new Vector3f(c).add(new Vector3f(side).mul(x)).add(new Vector3f(up).mul(y))
                .add(new Vector3f(dir).mul(z));
    }

    private static void shape(Mesh m, Vector3f[] p, boolean fill, int color, int clear) {
        for (int i = 0; i < p.length; i++) StarMesh.line(m, p[i], p[(i + 1) % p.length], 0.05F, color);
        if (fill) StarMesh.panel(m, p, clear);
    }

    private static void circle(Mesh m, Vector3f c, float radius, float spin, int color, int stars) {
        for (int i = 0; i < 36; i++) {
            double a = spin + i * Math.PI / 18, b = a + Math.PI / 18;
            StarMesh.line(m, new Vector3f(c).add((float) Math.cos(a) * radius, 0, (float) Math.sin(a) * radius),
                    new Vector3f(c).add((float) Math.cos(b) * radius, 0, (float) Math.sin(b) * radius), 0.05F, color);
        }
        for (int i = 0; i < stars; i++) {
            double a = spin + i * Math.PI * 2 / stars;
            StarMesh.star(m, new Vector3f(c).add((float) Math.cos(a) * radius, 0, (float) Math.sin(a) * radius),
                    0.14F, 0xFFFFFFFF);
        }
    }
}
