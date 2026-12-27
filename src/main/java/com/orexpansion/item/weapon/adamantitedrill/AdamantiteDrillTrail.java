package com.orexpansion.item.weapon.adamantitedrill;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.orexpansion.OrExpansion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Vệt tốc độ khi lao: các dải sáng vẽ bằng hình học, không dùng particle. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class AdamantiteDrillTrail {

    private static final int STREAKS = 14;

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        float pt = event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (Player player : mc.level.players()) {
            if (player.isSpectator() || player.isInvisible() || !dashing(player)) continue;
            Vec3 move = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
            if (move.lengthSqr() < 0.04) continue;
            Vec3 dir = move.normalize();
            Vec3 side = dir.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 up = side.cross(dir).normalize();
            Vec3 center = player.getPosition(pt).add(0, player.getBbHeight() * 0.55, 0).subtract(camera);
            float time = player.tickCount + pt;

            Matrix4f m = pose.last().pose();
            VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
            for (int i = 0; i < STREAKS; i++) {
                double angle = i * 2.39996;                 // góc vàng: rải đều quanh người
                double radius = 0.75 + (i % 4) * 0.22;
                Vec3 offset = side.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
                double phase = (time * 0.23 + i * 0.37) % 1.0;
                Vec3 head = center.add(offset).add(dir.scale(2.0 - phase * 5.0));
                Vec3 tail = head.subtract(dir.scale(1.6 + (i % 3) * 0.5));
                boolean copper = i % 3 == 0;
                int r = copper ? 255 : 120;
                int g = copper ? 150 : 230;
                int b = copper ? 70 : 255;
                streak(vc, m, head, tail, side.scale(0.025), r, g, b);
                streak(vc, m, head, tail, up.scale(0.025), r, g, b);
            }
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static boolean dashing(Player player) {
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof AdamantiteDrillItem && stack.getTag() != null
                    && stack.getTag().getBoolean(AdamantiteDrillItem.DASH_TAG)) return true;
        }
        return false;
    }

    /** Dải thuôn mờ dần về đuôi, vẽ cả hai mặt. */
    private static void streak(VertexConsumer vc, Matrix4f m, Vec3 head, Vec3 tail, Vec3 w, int r, int g, int b) {
        Vec3 a = head.add(w);
        Vec3 c = head.subtract(w);
        vertex(vc, m, a, r, g, b, 190);
        vertex(vc, m, c, r, g, b, 190);
        vertex(vc, m, tail, r, g, b, 0);
        vertex(vc, m, tail, r, g, b, 0);
        vertex(vc, m, tail, r, g, b, 0);
        vertex(vc, m, tail, r, g, b, 0);
        vertex(vc, m, c, r, g, b, 190);
        vertex(vc, m, a, r, g, b, 190);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3 p, int r, int g, int b, int a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).endVertex();
    }
}
