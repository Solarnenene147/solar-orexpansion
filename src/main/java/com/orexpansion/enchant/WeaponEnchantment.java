package com.orexpansion.enchant;

import com.orexpansion.OrExpansion;
import com.orexpansion.util.GradientText;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraftforge.registries.ForgeRegistries;

/** Phù phép chỉ gắn được lên đúng một vũ khí (qua Bàn Phù Phép Rune), và chỉ kiếm được từ rương. */
public class WeaponEnchantment extends Enchantment {

    private final String alloy;

    public WeaponEnchantment(ModEnchantments.Def def) {
        super(def.tier() == 1 ? Rarity.UNCOMMON : def.tier() == 2 ? Rarity.RARE : Rarity.VERY_RARE,
                category(def.weapon()), new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
        this.alloy = def.weapon().substring(0, def.weapon().indexOf('_'));
    }

    /** Tên phù phép tô theo màu hợp kim của vũ khí, để nhận ra ngay trên tooltip. */
    @Override
    public Component getFullname(int level) {
        return GradientText.gradient(super.getFullname(level).getString(), alloy);
    }

    private static EnchantmentCategory category(String weapon) {
        ResourceLocation id = new ResourceLocation(OrExpansion.MOD_ID, weapon);
        return EnchantmentCategory.create("OREXPANSION_" + weapon.toUpperCase(java.util.Locale.ROOT),
                item -> id.equals(ForgeRegistries.ITEMS.getKey(item)));
    }

    @Override public int getMaxLevel() { return 3; }
    @Override public int getMinCost(int level) { return 10 + level * 8; }
    @Override public int getMaxCost(int level) { return getMinCost(level) + 30; }
    @Override public boolean isTreasureOnly() { return true; }
    @Override public boolean isDiscoverable() { return false; }
    @Override public boolean isTradeable() { return false; }
}
