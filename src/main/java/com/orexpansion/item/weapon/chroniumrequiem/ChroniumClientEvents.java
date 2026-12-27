package com.orexpansion.item.weapon.chroniumrequiem;

import com.orexpansion.registry.ModItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Vanilla hạ vật phẩm xuống rồi nhấc lên sau mỗi lần dùng, trông như đổi vũ khí.
 * Hủy phần phản hồi ở client; gói "dùng item" vẫn được gửi nên server vẫn chạy chiêu.
 */
@Mod.EventBusSubscriber(modid = "orexpansion", value = Dist.CLIENT)
public final class ChroniumClientEvents {

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND
                || !event.getItemStack().is(ModItems.CHRONIUM_REQUIEM.get())
                || !event.getEntity().getOffhandItem().isEmpty()) return; // tay phụ có đồ thì giữ như cũ
        event.setCancellationResult(InteractionResult.PASS);
        event.setCanceled(true);
    }

    private ChroniumClientEvents() {}
}
