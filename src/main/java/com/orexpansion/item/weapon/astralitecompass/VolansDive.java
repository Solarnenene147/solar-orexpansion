package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.OrExpansion;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client tự lái cú lao của Volans theo hướng nhìn (di chuyển của người chơi do client quyết định). */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public final class VolansDive {

    static final double SPEED = 1.3;   // block mỗi tick

    static boolean isVolansCasting(ItemStack stack) {
        return stack.getItem() instanceof AstraliteCompassItem
                && AstraliteCompassItem.form(stack) == AstraliteCompassItem.CASTING
                && Constellation.byIndex(AstraliteCompassItem.selected(stack)) == Constellation.VOLANS;
    }

    static boolean diving(Player player) {
        if (!player.isAutoSpinAttack()) return false;
        for (InteractionHand hand : InteractionHand.values()) {
            if (isVolansCasting(player.getItemInHand(hand))) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !event.player.level().isClientSide
                || !event.player.isLocalPlayer() || !diving(event.player)) return;
        event.player.setDeltaMovement(event.player.getLookAngle().scale(SPEED));
        event.player.resetFallDistance();
    }

    private VolansDive() {}
}
