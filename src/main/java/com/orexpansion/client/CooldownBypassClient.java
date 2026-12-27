package com.orexpansion.client;

import com.orexpansion.OrExpansion;
import com.orexpansion.network.CooldownNetwork;
import com.orexpansion.util.CooldownBypass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vanilla không gọi use() khi item đang hồi, nên chức năng phụ được gửi qua packet. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class CooldownBypassClient {

    @SubscribeEvent
    public static void onUseKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!event.isUseItem() || player == null || mc.level == null) return;
        ItemStack stack = player.getItemInHand(event.getHand());
        if (!(stack.getItem() instanceof CooldownBypass item)
                || !player.getCooldowns().isOnCooldown(stack.getItem())
                || !item.usableOnCooldown(player, stack)) return;
        // đang nhắm vào rương/lò... thì để game mở block như bình thường
        if (!player.isShiftKeyDown() && mc.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(hit.getBlockPos()) != null) return;
        CooldownNetwork.use(event.getHand());
        // Chặn gói dùng item của vanilla: nếu không, sau khi đổi sang dạng hết hồi
        // server sẽ nhận thêm một lần dùng và nhảy cóc qua dạng đó.
        event.setCanceled(true);
        event.setSwingHand(false);
    }
}
