package com.orexpansion.item.weapon.chroniumrequiem;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.render.GlowBox;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Vẽ Requiem đeo trên cẳng tay. Model dựng theo hệ trục cánh tay: +Y hướng về bàn tay, -X là mặt ngoài tay phải. */
public class ChroniumRenderer extends BlockEntityWithoutLevelRenderer {

    private static final float SPIN_TICKS = 8.0F;
    /** Xoay vòng đeo quanh cẳng tay (Punchy! và góc nhìn thứ ba) để mặt đồng hồ ra mặt trước. Đổi số này nếu muốn lệch thêm. */
    private static final float FRONT_ROLL = -90.0F;
    private static final ResourceLocation BODY = model("model_3d");
    private static final ResourceLocation DIAL = model("dial");
    private static final ResourceLocation[] EDGES = {
            model("edge_0"), model("edge_1"), model("edge_2"), model("edge_3")};
    public static final List<ResourceLocation> ALL = new ArrayList<>(List.of(BODY, DIAL));

    static {
        ALL.addAll(List.of(EDGES));
    }

    /** Bật khi game vẽ góc nhìn thứ nhất kiểu vanilla: lúc đó phải tự vẽ luôn cánh tay. */
    private static boolean drawArm;

    private static ResourceLocation model(String name) {
        return new ResourceLocation(OrExpansion.MOD_ID, "item/weapon/chronium_requiem/" + name);
    }

    public ChroniumRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    /** Đặt tư thế giống cánh tay trống của vanilla ở góc nhìn thứ nhất. */
    static void firstPersonArm(PoseStack pose, HumanoidArm arm, float equip, float swing) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float root = Mth.sqrt(swing);
        pose.translate(side * (-0.3F * Mth.sin(root * Mth.PI) + 0.64F),
                0.4F * Mth.sin(root * Mth.TWO_PI) - 0.6F - equip * 0.6F,
                -0.4F * Mth.sin(swing * Mth.PI) - 0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * Mth.sin(root * Mth.PI) * 70.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(side * Mth.sin(swing * swing * Mth.PI) * -20.0F));
        pose.translate(side * -1.0F, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
        pose.mulPose(Axis.XP.rotationDegrees(200.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
        pose.translate(side * 5.6F, 0.0F, 0.0F);
        drawArm = true;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        boolean left = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        float side = left ? -1.0F : 1.0F;
        AbstractClientPlayer holder = holder(stack);
        boolean slim = holder != null && "slim".equals(holder.getModelName());

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5); // gốc của item
        boolean vanillaArm = false;
        if (context.firstPerson() && drawArm && holder instanceof LocalPlayer player) {
            drawArm = false;
            vanillaArm = true;
            PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance()
                    .getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(player);
            ModelPart part;
            if (left) {
                renderer.renderLeftHand(pose, buffers, light, player);
                part = renderer.getModel().leftArm;
            } else {
                renderer.renderRightHand(pose, buffers, light, player);
                part = renderer.getModel().rightArm;
            }
            part.translateAndRotate(pose);
        } else {
            // Đảo phép biến đổi cầm đồ của vanilla để quay về hệ trục cánh tay
            pose.translate(-side / 16.0F, -0.125F, 0.625F);
            pose.mulPose(Axis.YP.rotationDegrees(-180.0F));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        }

        pose.translate(-side * (slim ? 0.5F : 1.0F) / 16.0F, 0.0F, 0.0F); // tâm cánh tay
        if (!vanillaArm) pose.mulPose(Axis.YP.rotationDegrees(side * FRONT_ROLL));
        if (left) pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        if (slim) pose.scale(0.82F, 1.0F, 1.0F);
        drawBracer(stack, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void drawBracer(ItemStack stack, PoseStack pose, MultiBufferSource buffers,
                                   int light, int overlay) {
        int form = ChroniumRequiemItem.form(stack);
        float progress = 1.0F;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && stack.hasTag() && stack.getTag().contains(ChroniumRequiemItem.SWITCH)) {
            float passed = mc.level.getGameTime() - stack.getTag().getLong(ChroniumRequiemItem.SWITCH)
                    + mc.getFrameTime();
            progress = Math.max(0.0F, Math.min(1.0F, passed / SPIN_TICKS));
        }
        float eased = progress * progress * (3 - 2 * progress);

        draw(stack, BODY, pose, buffers, light, overlay);
        draw(stack, EDGES[form], pose, buffers, LightTexture.FULL_BRIGHT, overlay);

        if (mc.level != null && ChroniumRequiemItem.glowing(stack, form, mc.level.getGameTime())) {
            glow(pose, buffers, GLOW_COLORS[form]);
        }

        pose.pushPose();
        pose.translate(0.0, 5.5 / 16.0, 0.0);  // tâm mặt đồng hồ
        pose.mulPose(Axis.XP.rotationDegrees((form - 1 + eased) * 90.0F));
        pose.translate(0.0, -5.5 / 16.0, 0.0);
        draw(stack, DIAL, pose, buffers, LightTexture.FULL_BRIGHT, overlay);
        pose.popPose();
    }

    /** Mỗi đốt lưỡi: {y đầu, y cuối, z của lưỡi trái, bề dày z}, khớp với model edge. */
    private static final float[][] BLADES = {
            {9.0F, 12.0F, 4.85F, 0.9F}, {12.0F, 15.0F, 4.15F, 1.1F}, {15.0F, 19.0F, 3.6F, 1.2F},
            {19.0F, 23.0F, 3.75F, 1.1F}, {23.0F, 26.0F, 4.45F, 0.9F}, {26.0F, 28.5F, 5.45F, 0.7F},
            {28.5F, 30.8F, 6.45F, 0.5F}};

    /** Thứ tự: xanh lá, xanh dương, đỏ, cam. */
    private static final float[][] GLOW_COLORS = {
            {0.25F, 1.0F, 0.45F}, {0.25F, 0.65F, 1.0F}, {1.0F, 0.22F, 0.22F}, {1.0F, 0.6F, 0.15F}};

    /** Quầng sáng quanh hai lưỡi sau khi thi triển chiêu, theo màu của dạng. */
    private static void glow(PoseStack pose, MultiBufferSource buffers, float[] color) {
        Minecraft mc = Minecraft.getInstance();
        float time = mc.level == null ? 0 : mc.level.getGameTime() % 1000 + mc.getFrameTime();
        float pulse = 0.35F + 0.15F * Mth.sin(time * 0.3F);
        pose.pushPose();
        pose.translate(-0.5, -0.5, -0.5);
        // Chỉ sáng các đốt của hai lưỡi (l0..l6, r0..r6), chừa khe giữa, mặt đồng hồ và vòng đeo
        for (float[] e : BLADES) {
            float y0 = e[0], y1 = e[1];
            for (float z : new float[]{e[2], 16.0F - e[2] - e[3]}) { // trái và phải đối xứng
                GlowBox.draw(pose, buffers, 4.65F, y0, z - 0.15F, 5.55F, y1, z + e[3] + 0.15F,
                        color[0], color[1], color[2], pulse);
            }
        }
        pose.popPose();
    }

    private static AbstractClientPlayer holder(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        for (AbstractClientPlayer player : mc.level.players()) {
            if (player.getMainHandItem() == stack || player.getOffhandItem() == stack) return player;
        }
        return mc.player;
    }

    private static void draw(ItemStack stack, ResourceLocation id, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, overlay,
                mc.getModelManager().getModel(id));
        pose.popPose();
    }
}
