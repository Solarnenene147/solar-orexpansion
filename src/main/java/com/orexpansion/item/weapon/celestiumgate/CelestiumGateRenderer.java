package com.orexpansion.item.weapon.celestiumgate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Vẽ tấm khiên năng lượng 3x3 trước mọi người chơi đang dựng Celestium Gate. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class CelestiumGateRenderer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
            OrExpansion.MOD_ID, "textures/entity/weapon/celestium_gate/field.png");

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        float pt = event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityTranslucentEmissive(TEXTURE);

        for (Player player : mc.level.players()) {
            if (player.isSpectator() || !CelestiumGateEvents.isSpecialRaised(player)) continue;

            float yaw = player.getViewYRot(pt);
            Vec3 at = player.getPosition(pt)
                    .add(CelestiumGateEvents.forward(yaw).scale(CelestiumGateEvents.DISTANCE))
                    .subtract(camera);
            // Mở ra từ giữa trong 5 tick đầu.
            float open = Mth.clamp((player.getTicksUsingItem() + pt) / 5.0F, 0.1F, 1.0F);
            float w = (float) CelestiumGateEvents.HALF_WIDTH * open;
            float h = (float) CelestiumGateEvents.HEIGHT;

            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            VertexConsumer vc = buffers.getBuffer(type);
            vertex(vc, m, n, -w, 0, 0, 1);
            vertex(vc, m, n, w, 0, 1, 1);
            vertex(vc, m, n, w, h, 1, 0);
            vertex(vc, m, n, -w, h, 0, 0);
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float u, float v) {
        vc.vertex(m, x, y, 0).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0, 1, 0).endVertex();
    }
}
