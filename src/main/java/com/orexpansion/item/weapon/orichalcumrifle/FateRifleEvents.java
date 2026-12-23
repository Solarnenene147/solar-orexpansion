package com.orexpansion.item.weapon.orichalcumrifle;

import com.orexpansion.OrExpansion;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Khi đang ngắm / vừa bắn: mọi buff tốc chạy và tốc đánh bị đưa về mức cơ bản. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class FateRifleEvents {

    private static final UUID SPEED_ID = UUID.fromString("6f1d2c4a-9b1e-4c8e-9a52-0d7c3b1f5a11");
    private static final UUID ATTACK_ID = UUID.fromString("6f1d2c4a-9b1e-4c8e-9a52-0d7c3b1f5a12");

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide) return;
        ItemStack stack = player.getMainHandItem();
        boolean inUse = stack.getItem() instanceof FateRifleItem
                && (FateRifleItem.isAiming(stack)
                || player.level().getGameTime() < player.getPersistentData().getLong(FateRifleItem.USE_UNTIL));
        cap(player, Attributes.MOVEMENT_SPEED, SPEED_ID, inUse);
        cap(player, Attributes.ATTACK_SPEED, ATTACK_ID, inUse);
    }

    // Không xóa hiệu ứng: chỉ bù ngược lại phần được cộng thêm. Debuff vẫn giữ nguyên.
    private static void cap(Player player, Attribute attribute, UUID id, boolean active) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier old = instance.getModifier(id);
        double oldAmount = old == null ? 0 : old.getAmount();
        double amount = 0;
        if (active) {
            double buffed = instance.getValue() / (1 + oldAmount);
            if (buffed > instance.getBaseValue() + 1.0E-6) amount = instance.getBaseValue() / buffed - 1;
        }
        if (Math.abs(amount - oldAmount) < 1.0E-6) return;
        instance.removeModifier(id);
        if (amount != 0) {
            instance.addTransientModifier(new AttributeModifier(id, "Fate rifle focus",
                    amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }
}
