package com.orexpansion.item.weapon.phantomitereaper;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Vẽ bóng tím mờ của người chơi, dùng cho trạng thái hư ảnh và các hư ảnh. */
final class PhantomRender {

    static void silhouette(AbstractClientPlayer player, PoseStack pose, MultiBufferSource buffers,
                           float bodyYaw, float partial, float alpha, boolean echo, boolean lunging) {
        Minecraft mc = Minecraft.getInstance();
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher()
                .<AbstractClientPlayer>getRenderer(player);
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();

        float headYaw = echo ? 0 : Mth.wrapDegrees(
                Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot) - bodyYaw);
        float pitch = echo ? 0 : Mth.lerp(partial, player.xRotO, player.getXRot());
        float swing = echo ? 0 : player.walkAnimation.position(partial);
        float amount = echo ? 0 : Math.min(1, player.walkAnimation.speed(partial));

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - bodyYaw));
        pose.scale(-0.9375F, -0.9375F, 0.9375F);
        pose.translate(0, -1.501, 0);
        model.young = false;
        model.riding = false;
        model.crouching = !echo && player.isCrouching();
        model.attackTime = echo ? 0 : player.getAttackAnim(partial);
        model.setupAnim(player, swing, amount, player.tickCount + partial, headYaw, pitch);
        if (echo) { // tư thế vung lưỡi hái
            model.rightArm.xRot = lunging ? -1.2F : -2.6F;
            model.leftArm.xRot = -0.8F;
            model.rightSleeve.copyFrom(model.rightArm);
            model.leftSleeve.copyFrom(model.leftArm);
        }
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation())),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.28F, 0.10F, 0.45F, alpha);

        ItemStack stack = echo ? new ItemStack(ModItems.PHANTOMITE_REAPER.get()) : player.getMainHandItem();
        if (stack.is(ModItems.PHANTOMITE_REAPER.get())) {
            boolean left = !echo && player.getMainArm() == HumanoidArm.LEFT;
            pose.pushPose();
            (left ? model.leftArm : model.rightArm).translateAndRotate(pose);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
            mc.getItemRenderer().renderStatic(player, stack, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                            : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, pose, buffers, player.level(),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, player.getId());
            pose.popPose();
        }
        pose.popPose();
    }
}
