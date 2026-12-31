package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.OrExpansion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.client.event.RenderLivingEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Volans ở góc nhìn thứ ba: hai tay cầm kiếm; khi thi triển thì dang tay, kiếm chĩa hai bên, cả người xoay.
 * Góc nhìn thứ nhất không vẽ thân người nên không bị xoay.
 */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public final class VolansSpin {

    private static final float DEGREES_PER_TICK = 45.0F;   // 1 vòng = 8 tick

    /** Dang tay ngang sang hai bên. */
    private static final HumanoidModel.ArmPose SPREAD = HumanoidModel.ArmPose.create(
            "OREXPANSION_VOLANS_SPREAD", false, (model, entity, arm) -> {
                boolean right = arm == HumanoidArm.RIGHT;
                ModelPart part = right ? model.rightArm : model.leftArm;
                part.xRot = 0;
                part.yRot = 0;
                part.zRot = (right ? 1 : -1) * Mth.HALF_PI;
            });

    /** Những người chơi đang được xoay trong lượt vẽ này. */
    private static final Set<UUID> SPINNING = new HashSet<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        boolean main = VolansTwin.isVolans(player.getMainHandItem());
        boolean off = VolansTwin.isVolans(player.getOffhandItem());
        if (!main && !off && !VolansTwin.casting(player)) return;

        // tay cầm cây thứ hai (không có vật phẩm thật) cũng giơ lên như đang cầm
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        boolean rightIsMain = player.getMainArm() == HumanoidArm.RIGHT;
        boolean emptyIsRight = main != rightIsMain;
        if (main != off) {
            if (emptyIsRight) model.rightArmPose = HumanoidModel.ArmPose.ITEM;
            else model.leftArmPose = HumanoidModel.ArmPose.ITEM;
        }

        if (!VolansTwin.casting(player)) return;
        model.rightArmPose = SPREAD;
        model.leftArmPose = SPREAD;
        float spin = ((player.tickCount % 360) + event.getPartialTick()) * DEGREES_PER_TICK % 360.0F;
        event.getPoseStack().pushPose();
        event.getPoseStack().mulPose(Axis.YP.rotationDegrees(-spin));
        SPINNING.add(player.getUUID());
    }

    /** Đang tự vẽ cặp kiếm dang ngang (khi đó model kiếm mới hiện, chỗ khác dùng model rỗng). */
    static boolean drawing;

    @SubscribeEvent
    public static void after(RenderPlayerEvent.Post event) {
        if (!SPINNING.remove(event.getEntity().getUUID())) return;
        if (event.getEntity() instanceof AbstractClientPlayer player && !player.isInvisible()) {
            drawing = true;
            try {
                drawSpread(player, event.getPoseStack(), event.getMultiBufferSource(),
                        event.getPackedLight(), event.getPartialTick(), true);
                drawSpread(player, event.getPoseStack(), event.getMultiBufferSource(),
                        event.getPackedLight(), event.getPartialTick(), false);
            } finally {
                drawing = false;
            }
        }
        event.getPoseStack().popPose();
    }

    /** Chạy sau setModelProperties nên việc giấu tay gốc không bị bật lại. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hideArms(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player) || !VolansTwin.casting(player)
                || !(event.getRenderer().getModel() instanceof PlayerModel<?> model)) return;
        model.rightArm.visible = false;
        model.leftArm.visible = false;
        model.rightSleeve.visible = false;
        model.leftSleeve.visible = false;
    }

    /**
     * Một tay dang ngang cùng kiếm, tự tính từ gốc nhân vật theo đúng phép biến đổi của game,
     * nên mod animation sửa góc tay của mô hình cũng không ảnh hưởng.
     */
    private static void drawSpread(AbstractClientPlayer player, PoseStack pose, MultiBufferSource buffers,
                                   int light, float partial, boolean right) {
        boolean slim = "slim".equals(player.getModelName());
        boolean mainArm = right == (player.getMainArm() == HumanoidArm.RIGHT);
        ItemStack stack = mainArm ? player.getMainHandItem() : player.getOffhandItem();
        if (!isVolansStack(stack)) stack = mainArm ? player.getOffhandItem() : player.getMainHandItem();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot)));
        pose.scale(-1, -1, 1);
        pose.scale(0.9375F, 0.9375F, 0.9375F);
        pose.translate(0, -1.501F, 0);
        pose.translate((right ? -5 : 5) / 16.0F, (slim ? 2.5F : 2.0F) / 16.0F, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(right ? 90 : -90));

        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        float x0 = right ? (slim ? -2 : -3) : -1;
        float x1 = right ? 1 : (slim ? 2 : 3);
        VolansPunchy.box(out, pose, light, x0, x1, 0.0F, right ? 40 : 32, right ? 16 : 48);
        if (player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE)) {
            VolansPunchy.box(out, pose, light, x0, x1, 0.25F, right ? 40 : 48, right ? 32 : 48);
        }

        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate((right ? 1 : -1) / 16.0F, 0.125F, -0.625F);
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, stack,
                right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                !right, pose, buffers, light);
        pose.popPose();
    }

    private static boolean isVolansStack(ItemStack stack) {
        return stack.getItem() instanceof AstraliteCompassItem
                && Constellation.byIndex(AstraliteCompassItem.selected(stack)) == Constellation.VOLANS;
    }

    private VolansSpin() {}
}
