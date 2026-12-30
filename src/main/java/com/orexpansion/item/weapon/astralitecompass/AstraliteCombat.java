package com.orexpansion.item.weapon.astralitecompass;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * Better Combat: một vật phẩm nhưng 9 vũ khí, nên gắn bộ đòn theo từng dạng vào NBT "weapon_attributes"
 * (Better Combat đọc khoá này trên từng ItemStack).
 */
final class AstraliteCombat {

    private static final String KEY = "weapon_attributes";

    /** Tên bộ đòn có sẵn của Better Combat; null = không dùng (la bàn, cung Orion, đang cưỡi sói). */
    private static String preset(ItemStack stack) {
        int form = AstraliteCompassItem.form(stack);
        if (form == AstraliteCompassItem.COMPASS) return null;
        return switch (Constellation.byIndex(AstraliteCompassItem.selected(stack))) {
            case ORION -> null;
            case LEO -> "hammer";
            case DRACO -> "claymore";
            case HYDRA -> "battlestaff";
            case CORVUS -> "wand";
            case VOLANS -> "cutlass";
            case PAVO -> "dagger";
            // đang cưỡi sói thì chuột trái là tru, không để Better Combat chiếm
            case LUPUS -> form == AstraliteCompassItem.CASTING ? null : "claw";
            case CRATER -> "mace";
        };
    }

    private static String json(String preset) {
        return "{\"parent\":\"bettercombat:" + preset + "\"}";
    }

    static boolean stale(ItemStack stack) {
        String preset = preset(stack);
        String now = stack.hasTag() ? stack.getTag().getString(KEY) : "";
        return !now.equals(preset == null ? "" : json(preset));
    }

    static void sync(ItemStack stack) {
        if (!stale(stack)) return;
        String preset = preset(stack);
        if (preset == null) stack.getOrCreateTag().remove(KEY);
        else stack.getOrCreateTag().putString(KEY, json(preset));
        forget(stack);
    }

    /** Better Combat nhớ đệm bộ đòn trên chính ItemStack: xoá đệm để đổi chòm sao là đổi đòn. */
    private static void forget(ItemStack stack) {
        if (!ModList.get().isLoaded("bettercombat")) return;
        try {
            ItemStack.class.getMethod("setWeaponAttributes",
                    Class.forName("net.bettercombat.api.WeaponAttributes")).invoke(stack, (Object) null);
        } catch (ReflectiveOperationException ignored) {
            // bản Better Combat khác: bỏ qua, đồ sẽ cập nhật khi được đồng bộ lại
        }
    }

    private AstraliteCombat() {}
}
