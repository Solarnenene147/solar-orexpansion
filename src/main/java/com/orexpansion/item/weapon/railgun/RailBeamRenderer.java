package com.orexpansion.item.weapon.railgun;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.Random;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Tia điện gấp khúc: lõi trắng, viền xanh; bản tụ lực to hơn và có tia đỏ quấn quanh. */
public class RailBeamRenderer extends EntityRenderer<RailBeamEntity> {

    public RailBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RailBeamEntity beam, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        Vec3 delta = beam.delta();
        double length = delta.length();
        if (length < 0.1) return;
        float fade = Math.max(0, 1 - (beam.tickCount + partialTick) / beam.life());
        boolean big = beam.charged();

        Vec3 dir = delta.scale(1 / length);
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        int alpha = (int) (230 * fade);
        long seed = beam.getId() * 31L + beam.tickCount / 2;

        if (big) {
            // Lõi thẳng, dày
            ribbon(vc, m, Vec3.ZERO, delta, side, up, 0.45 * fade, 40, 140, 255, alpha / 2);
            ribbon(vc, m, Vec3.ZERO, delta, side, up, 0.18 * fade, 220, 250, 255, alpha);
            bolt(vc, m, delta, side, up, new Random(seed), 0.7, 0.05, 80, 200, 255, alpha);
            bolt(vc, m, delta, side, up, new Random(seed + 1), 0.8, 0.04, 255, 60, 50, alpha);
        } else {
            bolt(vc, m, delta, side, up, new Random(seed), 0.18, 0.07, 50, 170, 255, alpha);
            bolt(vc, m, delta, side, up, new Random(seed), 0.18, 0.02, 230, 250, 255, alpha);
        }
    }

    private static void bolt(VertexConsumer vc, Matrix4f m, Vec3 delta, Vec3 side, Vec3 up, Random random,
                             double jitter, double width, int r, int g, int b, int a) {
        int segments = Math.max(2, (int) (delta.length() / 1.2));
        Vec3 last = Vec3.ZERO;
        for (int i = 1; i <= segments; i++) {
            Vec3 next = delta.scale(i / (double) segments);
            if (i < segments) {
                next = next.add(side.scale((random.nextDouble() - 0.5) * 2 * jitter))
                        .add(up.scale((random.nextDouble() - 0.5) * 2 * jitter));
            }
            ribbon(vc, m, last, next, side, up, width, r, g, b, a);
            last = next;
        }
    }

    /** Hai dải vuông góc, mỗi dải vẽ cả hai mặt. */
    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 from, Vec3 to, Vec3 side, Vec3 up,
                               double width, int r, int g, int b, int a) {
        for (Vec3 axis : new Vec3[] {side, up}) {
            Vec3 w = axis.scale(width);
            Vec3[] quad = {from.add(w), from.subtract(w), to.subtract(w), to.add(w)};
            for (int i = 0; i < 4; i++) vertex(vc, m, quad[i], r, g, b, a);
            for (int i = 3; i >= 0; i--) vertex(vc, m, quad[i], r, g, b, a);
        }
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3 p, int r, int g, int b, int a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(RailBeamEntity beam) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
