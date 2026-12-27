package com.orexpansion.item.weapon.adamantitedrill;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Vẽ thân khoan đứng yên, mũi khoan xoay liên tục quanh trục Z. */
public class AdamantiteDrillRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation BODY = new ResourceLocation(
            OrExpansion.MOD_ID, "item/weapon/adamantite_drill/model_3d");
    /** Thân không có tay cầm, dùng ở góc nhìn thứ 3 để xỏ tay vào. */
    public static final ResourceLocation BODY_ARM = new ResourceLocation(
            OrExpansion.MOD_ID, "item/weapon/adamantite_drill/model_arm");
    public static final ResourceLocation BIT = new ResourceLocation(
            OrExpansion.MOD_ID, "item/weapon/adamantite_drill/bit");

    private static final float IDLE = 0.18F;   // độ / mili giây
    private static final float ACTIVE = 0.9F;

    /** Góc quay được cộng dồn để đổi tốc độ không bị giật. key -1 = không ai cầm. */
    private final Map<Integer, Spin> spins = new HashMap<>();

    private static final class Spin {
        float angle;
        long last = Util.getMillis();
    }

    public AdamantiteDrillRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        Player holder = holder(stack);
        float speed = IDLE;
        if (holder != null) {
            if (stack.getTag() != null && stack.getTag().getBoolean(AdamantiteDrillItem.DASH_TAG)) {
                speed = ACTIVE * 1.8F;
            } else if (holder.isUsingItem() && holder.getUseItem() == stack) {
                speed = ACTIVE + AdamantiteDrillItem.boost(stack) * 0.15F;
            }
        }
        Spin spin = spins.computeIfAbsent(holder == null ? -1 : holder.getId(), id -> new Spin());
        long now = Util.getMillis();
        spin.angle = (spin.angle + Math.min(100L, now - spin.last) * speed) % 360.0F;
        spin.last = now;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        boolean onArm = context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        draw(stack, onArm ? BODY_ARM : BODY, pose, buffers, light, overlay);
        pose.mulPose(Axis.ZP.rotationDegrees(spin.angle));
        draw(stack, BIT, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static Player holder(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        for (Player player : mc.level.players()) {
            if (player.getMainHandItem() == stack || player.getOffhandItem() == stack
                    || player.getUseItem() == stack) return player;
        }
        return null;
    }

    private static void draw(ItemStack stack, ResourceLocation id, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(id);
        pose.pushPose();
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, model);
        pose.popPose();
    }
}
