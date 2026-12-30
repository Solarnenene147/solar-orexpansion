package com.orexpansion.item.weapon.astralitecompass;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Vũ khí chòm sao do Astralite Compass triệu hồi. Chỉ để hiển thị trong JEI / tab sáng tạo:
 * không có công thức chế tạo, không rèn được, chỉ có thật khi chọn chòm sao bằng la bàn.
 */
public class AstraliteSummonItem extends Item {

    private final Constellation sign;

    public AstraliteSummonItem(Properties properties, Constellation sign) {
        super(properties);
        this.sign = sign;
    }

    public Constellation sign() {
        return sign;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(sign.nameKey()).withStyle(s -> s.withColor(sign.color));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        for (String line : new String[] { ".tip1", ".tip2" }) {
            tooltip.add(Component.translatable(sign.nameKey() + line));
        }
        tooltip.add(Component.translatable("tooltip.orexpansion.astralite_summon"));
    }
}
