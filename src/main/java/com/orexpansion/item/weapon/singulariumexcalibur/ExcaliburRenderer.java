package com.orexpansion.item.weapon.singulariumexcalibur;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.render.GlowBox;
import java.util.HashMap;
import java.util.List;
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

/** Model ghép từ nhiều phần: thân, hai lưỡi trượt ra khi bắn, nòng súng bên trong. */
public class ExcaliburRenderer extends BlockEntityWithoutLevelRenderer {

    private static final String[] PARTS = {"body", "blade_l", "blade_r", "edge_l", "edge_r", "barrel"};
    /** Bộ model thường và bộ âm bản (dùng khi thức tỉnh). */
    private static final ResourceLocation[] NORMAL = parts("");
    private static final ResourceLocation[] NEGATIVE = parts("_neg");
    public static final List<ResourceLocation> ALL;
    static {
        List<ResourceLocation> all = new java.util.ArrayList<>(List.of(NORMAL));
        all.addAll(List.of(NEGATIVE));
        ALL = List.copyOf(all);
    }

    private static ResourceLocation[] parts(String suffix) {
        ResourceLocation[] out = new ResourceLocation[PARTS.length];
        for (int i = 0; i < PARTS.length; i++) out[i] = model(PARTS[i] + suffix);
        return out;
    }

    // ---- Chỉnh tư thế khi giương súng (độ) ----
    private static final float AIM_FIRST = 105.0F;
    private static final float AIM_THIRD = 80.0F;
    private static final float AIM_PUNCHY = 80.0F;
    /** Độ mở của mỗi lưỡi (pixel). */
    private static final float SPREAD = 2.5F;
    private static final float GRIP_Y = -6.0F / 16.0F;

    private final Map<Integer, Anim> anims = new HashMap<>();

    private static final class Anim {
        float open;
        long last = Util.getMillis();
    }

    private static ResourceLocation model(String name) {
        return new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/singularium_excalibur/" + name);
    }

    public ExcaliburRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        Player holder = holder(stack);
        boolean using = holder != null && holder.isUsingItem() && holder.getUseItem() == stack;
        Anim anim = anims.computeIfAbsent(holder == null ? -1 : holder.getId(), id -> new Anim());
        long now = Util.getMillis();
        float step = Math.min(100L, now - anim.last) / 300.0F;
        anim.open = using ? Math.min(1.0F, anim.open + step) : Math.max(0.0F, anim.open - step);
        anim.last = now;
        float open = anim.open * anim.open * (3 - 2 * anim.open);

        boolean awake = ExcaliburItem.awakened(stack, mc.level);
        boolean charged = stack.hasTag() && stack.getTag().getBoolean(ExcaliburItem.CHARGED);

        // Thức tỉnh -> đổi sang màu âm bản; blade phát sáng khi đã tích đủ đòn đặc biệt
        ResourceLocation[] set = awake ? NEGATIVE : NORMAL;
        ResourceLocation BODY = set[0], BLADE_L = set[1], BLADE_R = set[2],
                EDGE_L = set[3], EDGE_R = set[4], BARREL = set[5];

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (open > 0) {
            float aim = context.firstPerson() ? AIM_FIRST
                    : holder == mc.player && mc.options.getCameraType().isFirstPerson() && mc.screen == null
                    ? AIM_PUNCHY : AIM_THIRD; // Punchy! vẽ góc nhìn thứ nhất bằng kiểu thứ ba
            pose.translate(0, GRIP_Y, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(aim * open));
            pose.translate(0, -GRIP_Y, 0);
        }

        draw(stack, BODY, pose, buffers, light, overlay);
        blade(stack, BLADE_L, EDGE_L, -1, open, charged, pose, buffers, light, overlay);
        blade(stack, BLADE_R, EDGE_R, 1, open, charged, pose, buffers, light, overlay);

        float time = (now % 100000L) / 1000.0F;
        if (open > 0.05F) {
            pose.pushPose(); // nòng thò dần từ lõi ra
            pose.translate(0, 6.0F / 16.0F, 0);
            pose.scale(1, open, 1);
            pose.translate(0, -6.0F / 16.0F, 0);
            draw(stack, BARREL, pose, buffers, 0xF000F0, overlay);
            pose.popPose();
            float s = 0.9F + 0.3F * (float) Math.sin(time * 12);
            GlowBox.draw(pose, buffers, -s, 21 - s, -s, s, 21 + s, s, 0.7F, 0.3F, 1.0F, 0.7F * open);
        }
        // Lõi hố đen đập nhịp và mũi kiếm có xoáy
        // float p = 3.3F + (float) Math.sin(time * 3) * 0.25F;
        // GlowBox.draw(pose, buffers, -p, 2 - p, -1.7F, p, 2 + p, 1.7F, 0.45F, 0.15F, 0.9F, 0.18F);
        // if (open < 0.05F) {
        //     pose.pushPose();
        //     pose.translate(0, 28.0F / 16.0F, 0);
        //     pose.mulPose(Axis.ZP.rotationDegrees(time * 220));
        //     GlowBox.draw(pose, buffers, -1.6F, -0.35F, -0.5F, 1.6F, 0.35F, 0.5F, 0.4F, 0.9F, 1.0F, 0.8F);
        //     GlowBox.draw(pose, buffers, -0.35F, -1.6F, -0.5F, 0.35F, 1.6F, 0.5F, 0.9F, 0.3F, 1.0F, 0.8F);
        //     pose.popPose();
        // }
        pose.popPose(); // pairs with pose.pushPose() at the top of renderByItem
    }

    private static void blade(ItemStack stack, ResourceLocation blade, ResourceLocation edge, int side,
                              float open, boolean lit, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay) {
        pose.pushPose();
        pose.translate(side * SPREAD * open / 16.0F, 0, 0);
        draw(stack, blade, pose, buffers, light, overlay);
        draw(stack, edge, pose, buffers, 0xF000F0, overlay);
        if (lit) glow(side, pose, buffers); // đủ đòn: hào quang bọc sát lưỡi
        pose.popPose();
    }

    /**
     * Các khối phủ đúng dáng blade_l + edge_l (toạ độ model: x0, y0, x1, y1, z0, z1), không chồng nhau.
     * Lưỡi phải đối xứng qua x = 8. Sửa model lưỡi thì sửa cả bảng này.
     */
    private static final float[][] GLOW = {
            {3.75F, 5.9F, 7.6F, 7.0F, 6.95F, 9.05F},
            {3.75F, 7.0F, 7.6F, 26.0F, 6.95F, 9.05F},
            {2.3F, 7.0F, 3.75F, 26.0F, 7.4F, 8.6F},
            {3.65F, 26.0F, 7.6F, 29.0F, 7.15F, 8.85F},
            {4.4F, 29.0F, 7.6F, 31.0F, 7.15F, 8.85F},
            {5.4F, 31.0F, 7.1F, 32.1F, 7.4F, 8.6F}};

    private static void glow(int side, PoseStack pose, MultiBufferSource buffers) {
        for (float[] b : GLOW) {
            float x0 = side < 0 ? b[0] : 16 - b[2];
            float x1 = side < 0 ? b[2] : 16 - b[0];
            GlowBox.draw(pose, buffers, x0 - 8, b[1] - 8, b[4] - 8, x1 - 8, b[3] - 8, b[5] - 8,
                    0.2F, 0.75F, 1.0F, 0.22F);
        }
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
