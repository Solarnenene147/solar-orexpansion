package com.orexpansion.item.weapon.mithrilblades;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vẽ lớp hồi chiêu riêng cho TỪNG cây (hồi chiêu vanilla dùng chung theo loại item). */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MithrilBladesDecorator {

    @SubscribeEvent
    public static void register(RegisterItemDecorationsEvent event) {
        event.register(ModItems.MITHRIL_THOUSANDS_BLADES.get(), (graphics, font, stack, x, y) -> {
            CompoundTag tag = stack.getTag();
            var level = Minecraft.getInstance().level;
            if (tag == null || level == null) return false;
            int total = tag.getInt(MithrilBladesItem.CD_TOTAL);
            long left = tag.getLong(MithrilBladesItem.CD_END) - level.getGameTime();
            if (total <= 0 || left <= 0) return false;
            float part = Mth.clamp(left / (float) total, 0, 1);
            int top = y + Mth.floor(16 * (1 - part));
            graphics.fill(RenderType.guiOverlay(), x, top, x + 16, y + 16, Integer.MAX_VALUE);
            return true;
        });
    }

    private MithrilBladesDecorator() {}
}
