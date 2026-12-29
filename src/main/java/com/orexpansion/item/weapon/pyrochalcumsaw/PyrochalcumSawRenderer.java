package com.orexpansion.item.weapon.pyrochalcumsaw;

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

/** Thân đứng yên, lưỡi cưa xoay quanh trục X khi đang cưa và đỏ dần theo nhiệt. */
public class PyrochalcumSawRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation BODY = model("model_3d");
    /** Mặt lưỡi phẳng, không đổi màu. */
    public static final ResourceLocation BLADE = model("blade");
    /** Riêng vành răng cưa, 5 mức nhiệt. */
    public static final ResourceLocation[] TEETH = {
            model("blade_0"), model("blade_1"), model("blade_2"), model("blade_3"), model("blade_4")};

    /** Tâm lưỡi cưa trong model (đơn vị pixel), tính từ tâm khối (8, 8, 8). */
    private static final float CENTER_Z = (-2.0F - 8.0F) / 16.0F;

    // Góc dựng cưa (độ) khi không cưa. 0 = nằm chĩa thẳng như cũ.
    private static final float LIFT_FIRST = 65.0F;
    private static final float LIFT_PUNCHY = 75.0F;
    private static final float LIFT_THIRD = 105.0F;
    /** Tay cầm phía sau, tính từ tâm khối. */
    private static final float GRIP_Y = -3.0F / 16.0F;
    private static final float GRIP_Z = 9.0F / 16.0F;

    private final Map<Integer, Spin> spins = new HashMap<>();

    private static final class Spin {
        float angle;
        float lift = 1.0F;
        long last = Util.getMillis();
    }

    private static ResourceLocation model(String name) {
        return new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/pyrochalcum_saw/" + name);
    }

    public PyrochalcumSawRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        Player holder = holder(stack);
        int heat = Math.max(0, Math.min(4, PyrochalcumSawItem.heat(stack)));
        float speed = holder != null && holder.isUsingItem() && holder.getUseItem().is(stack.getItem())
                ? 0.9F + heat * 0.2F : 0.0F;   // độ / mili giây
        Spin spin = spins.computeIfAbsent(holder == null ? -1 : holder.getId(), id -> new Spin());
        long now = Util.getMillis();
        spin.angle = (spin.angle + Math.min(100L, now - spin.last) * speed) % 360.0F;
        // hạ cưa xuống từ từ khi bắt đầu cưa, dựng lại khi thả
        float step = Math.min(100L, now - spin.last) / 150.0F;
        spin.lift = speed > 0 ? Math.max(0.0F, spin.lift - step) : Math.min(1.0F, spin.lift + step);
        spin.last = now;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // Punchy!: lúc cưa vẫn cầm y như bình thường, chỉ có lưỡi cưa quay
        float lift = liftFor(context, holder);
        if (lift != LIFT_PUNCHY) lift *= spin.lift;
        if (lift != 0.0F) {
            pose.translate(0, GRIP_Y, GRIP_Z);
            pose.mulPose(Axis.XP.rotationDegrees(lift));
            pose.translate(0, -GRIP_Y, -GRIP_Z);
        }
        draw(stack, BODY, pose, buffers, light, overlay);
        pose.translate(0, 0, CENTER_Z);
        pose.mulPose(Axis.XN.rotationDegrees(spin.angle));
        pose.translate(0, 0, -CENTER_Z);
        draw(stack, BLADE, pose, buffers, light, overlay);
        // Chỉ răng cưa nóng lên và tự phát sáng.
        int glow = heat >= 2 ? 0xF000F0 : light;
        draw(stack, TEETH[heat], pose, buffers, glow, overlay);
        pose.popPose();
    }

    private static float liftFor(ItemDisplayContext context, Player holder) {
        if (context.firstPerson()) return LIFT_FIRST;
        if (context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return 0.0F;
        Minecraft mc = Minecraft.getInstance();
        // Punchy! vẽ góc nhìn thứ nhất bằng kiểu góc nhìn thứ ba
        boolean punchy = holder == mc.player && mc.options.getCameraType().isFirstPerson() && mc.screen == null;
        return punchy ? LIFT_PUNCHY : LIFT_THIRD;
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
        BakedModel baked = mc.getModelManager().getModel(id);
        pose.pushPose();
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, baked);
        pose.popPose();
    }
}
