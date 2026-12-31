package com.orexpansion.item.weapon.astralitecompass;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Volans cầm đôi: tay còn lại chỉ VẼ thêm cây thứ hai (không tạo vật phẩm thật nên không thể nhân đôi đồ).
 * La bàn trở về dạng cũ thì cả hai cây cùng biến mất.
 */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class VolansTwin {

    /** Đang thi triển xoay (cả la bàn lẫn cặp kiếm creative). */
    static boolean casting(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof AstraliteCompassItem
                    && AstraliteCompassItem.form(stack) == AstraliteCompassItem.CASTING
                    && Constellation.byIndex(AstraliteCompassItem.selected(stack)) == Constellation.VOLANS) {
                return true;
            }
        }
        return false;
    }

    /** Volans do la bàn hoá thành (cần vẽ thêm cây thứ hai). */
    static boolean isVolans(ItemStack stack) {
        return stack.getItem() instanceof AstraliteCompassItem
                && !(stack.getItem() instanceof AstraliteSummonItem)
                && AstraliteCompassItem.form(stack) != AstraliteCompassItem.COMPASS
                && Constellation.byIndex(AstraliteCompassItem.selected(stack)) == Constellation.VOLANS;
    }

    private static InteractionHand other(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    /** Góc nhìn thứ nhất: đồ đang ở tay kia (nếu có) tạm được thay bằng cây Volans thứ hai. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        ItemStack twin = player.getItemInHand(other(event.getHand()));
        if (!isVolans(twin) || isVolans(player.getItemInHand(event.getHand()))) return;
        if (VolansPunchy.draws(event.getHand())) return;   // Punchy! đã cầm cây thứ hai
        event.setCanceled(true);

        HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND
                ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean left = arm == HumanoidArm.LEFT;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // cùng vị trí cầm như ItemInHandRenderer
        pose.translate((left ? -1 : 1) * 0.56F, -0.52F - event.getEquipProgress() * 0.6F, -0.72F);
        mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, twin,
                left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                left, pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    /** Góc nhìn thứ ba. */
    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                           float swing, float swingAmount, float partial, float age, float yaw, float pitch) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if (!isVolans(stack) || isVolans(player.getItemInHand(other(hand)))) continue;
                HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                        ? player.getMainArm().getOpposite() : player.getMainArm();
                boolean left = arm == HumanoidArm.LEFT;
                pose.pushPose();
                getParentModel().translateToHand(arm, pose);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
                Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, stack,
                        left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                        left, pose, buffers, light);
                pose.popPose();
            }
        }
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) renderer.addLayer(new Layer(renderer));
            }
        }
    }
}
