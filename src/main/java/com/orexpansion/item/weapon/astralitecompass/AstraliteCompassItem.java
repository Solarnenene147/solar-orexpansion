package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.util.HoldUse;
import com.orexpansion.util.WeaponMessage;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.util.CooldownBypass;
import com.orexpansion.util.GradientText;

import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;

/**
 * La bàn: giữ chuột phải, thả tay để biến thành vũ khí của chòm sao.
 * Vũ khí: chuột phải lần nữa để dùng chiêu. Hết chiêu mới về la bàn và bắt đầu hồi chiêu.
 * Shift + chuột phải: dò quặng.
 */
public class AstraliteCompassItem extends Item implements CooldownBypass {

    // ---- Chỉ số (sửa ở đây; thời lượng và hồi chiêu từng chiêu nằm trong Constellation) ----
    private static final double DAMAGE = 6.0;
    private static final double SPEED = 1.8;
    public static final int HOLD_TICKS = 6;      // giữ quá mức này thì mở vòng chọn
    public static final int STEP_TICKS = 8;      // mỗi chòm sao sáng 0.4 giây
    private static final int SCAN_COOLDOWN = 10 * 20;
    static final int SKILL_WEAR = 4;
    private static final int SCAN_WEAR = 2;
    /** Dạng của vật phẩm. */
    public static final int COMPASS = 0, WEAPON = 1, CASTING = 2;
    private static final String SELECTED = "Constellation";
    private static final String FORM = "StarForm";
    private static final String SCAN_KEY = "orexpansion:compass_scan_at";

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public AstraliteCompassItem(Properties properties) {
        super(properties);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new CompassItemRenderer();
                return renderer;
            }
        });
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getDefaultAttributeModifiers(slot);
    }

    /** Dạng la bàn không cộng chỉ số: đánh như đang cầm một khối bình thường. */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return form(stack) == COMPASS ? ImmutableMultimap.of() : getDefaultAttributeModifiers(slot);
    }

    public static int selected(ItemStack stack) {
        // item lấy từ creative tab: chòm sao cố định theo item
        if (stack.getItem() instanceof AstraliteSummonItem summon) return summon.sign().ordinal();
        return stack.hasTag() ? stack.getTag().getInt(SELECTED) : 0;
    }

    public static int form(ItemStack stack) {
        int form = stack.hasTag() ? stack.getTag().getInt(FORM) : COMPASS;
        return form == COMPASS && stack.getItem() instanceof AstraliteSummonItem ? WEAPON : form;
    }

    static void setForm(ItemStack stack, int form) {
        stack.getOrCreateTag().putInt(FORM, form);
        AstraliteCombat.sync(stack);
    }

    public static void select(ItemStack stack, int index) {
        stack.getOrCreateTag().putInt(SELECTED, Constellation.byIndex(index).ordinal());
        setForm(stack, WEAPON);
    }

    /** Ô đang sáng trên vòng chọn sau khi giữ usedTicks. */
    public static int wheelIndex(ItemStack stack, int usedTicks) {
        return Math.floorMod(selected(stack) + Math.max(0, usedTicks - HOLD_TICKS) / STEP_TICKS,
                Constellation.values().length);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Orion: dùng y như cung (kể cả lúc mưa tên đang rơi); Shift vẫn là dò quặng
        if (OrionBow.isBow(stack) && !player.isShiftKeyDown()) return OrionBow.draw(level, player, hand);
        // Volans đang bay / Lupus đang cưỡi: chuột phải là đòn lao
        if (form(stack) == CASTING) {
            if (player instanceof ServerPlayer serverPlayer
                    && !(player.isShiftKeyDown() && ConstellationSkills.dismissWolf(serverPlayer))) {
                ConstellationSkills.secondary(serverPlayer);
            }
            return HoldUse.quiet(level, stack);
        }
        if (player.isShiftKeyDown() && !(this instanceof AstraliteSummonItem)) {
            if (player instanceof ServerPlayer serverPlayer) scan(serverPlayer, hand);
            return HoldUse.quiet(level, stack);
        }
        if (form(stack) == COMPASS) {
            player.startUsingItem(hand);
        } else if (player instanceof ServerPlayer serverPlayer
                && hasPair(serverPlayer, stack)
                && ConstellationSkills.cast(serverPlayer, Constellation.byIndex(selected(stack)))) {
            setForm(stack, CASTING);
            stack.hurtAndBreak(SKILL_WEAR, player, p -> p.broadcastBreakEvent(hand));
        }
        return HoldUse.quiet(level, stack);
    }

    /** Volans lấy từ creative tab phải cầm đủ hai cây mới thi triển được. */
    private static boolean hasPair(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof AstraliteSummonItem summon) || summon.sign() != Constellation.VOLANS) return true;
        if (player.getMainHandItem().is(stack.getItem()) && player.getOffhandItem().is(stack.getItem())) return true;
        WeaponMessage.show(player, "astralite_compass",
                Component.translatable("message.orexpansion.astralite_compass.volans_pair"));
        return false;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return OrionBow.isBow(stack) ? UseAnim.BOW : UseAnim.NONE;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        // chiêu đã kết thúc (kể cả do thoát game / chết) thì trở lại la bàn
        if (!level.isClientSide && form(stack) == CASTING && entity instanceof ServerPlayer player
                && player.getUseItem() != stack   // đang kéo cung dở thì đợi thả tay
                && !ConstellationSkills.isCasting(player, Constellation.byIndex(selected(stack)))) {
            setForm(stack, COMPASS);
        }
        // la bàn đã đổi dạng từ trước bản cập nhật thì bổ sung dữ liệu Better Combat
        if (!level.isClientSide && AstraliteCombat.stale(stack)) AstraliteCombat.sync(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) return;
        int used = getUseDuration(stack) - timeLeft;
        if (OrionBow.isBow(stack)) {
            OrionBow.release(stack, level, player, used);
            return;
        }

        if (used < HOLD_TICKS) {
            if (!level.isClientSide) {
                WeaponMessage.show(player, "astralite_compass", Component.translatable(
                        "message.orexpansion.astralite_compass.hold"));
            }
        } else if (level.isClientSide) {
            // Client gửi đúng ô mà người chơi nhìn thấy, tránh lệch do ping.
            int index = wheelIndex(stack, used);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CompassNetwork.choose(index));
        }
    }

    private void scan(ServerPlayer player, InteractionHand hand) {
        long now = player.level().getGameTime();
        long ready = player.getPersistentData().getLong(SCAN_KEY);
        // ready quá xa nghĩa là đã sang thế giới khác, bỏ qua
        if (ready > now && ready - now <= SCAN_COOLDOWN) {
            WeaponMessage.show(player, "astralite_compass", Component.translatable(
                    "message.orexpansion.astralite_compass.scan_wait", (ready - now + 19) / 20));
            return;
        }
        player.getPersistentData().putLong(SCAN_KEY, now + SCAN_COOLDOWN);
        OreScanner.scan(player);
        player.getItemInHand(hand).hurtAndBreak(SCAN_WEAR, player, p -> p.broadcastBreakEvent(hand));
    }

    /** Đang hồi chiêu chỉ còn dò quặng được, không đổi chòm sao. */
    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return !(this instanceof AstraliteSummonItem) && player.isShiftKeyDown();
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        scan(player, hand);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        String base = "tooltip.orexpansion.astralite_compass.";
        for (String line : new String[] { "skill", "desc", "scan", "desc2" }) {
            tooltip.add(Component.translatable(base + line));
        }
        if (stack.hasTag() && stack.getTag().contains(SELECTED)) {
            Constellation sign = Constellation.byIndex(selected(stack));
            tooltip.add(Component.translatable(base + "selected", signName(sign)));
        } else {
            tooltip.add(Component.translatable(base + "none"));
        }
        Boolean shift = DistExecutor.unsafeCallWhenOn(Dist.CLIENT,
                () -> () -> net.minecraft.client.gui.screens.Screen.hasShiftDown());
        if (Boolean.TRUE.equals(shift)) {
            for (Constellation sign : Constellation.values()) {
                tooltip.add(Component.translatable(base + "entry", signName(sign),
                        Component.translatable(sign.nameKey() + ".short")));
            }
        } else {
            if (stack.hasTag() && stack.getTag().contains(SELECTED)) { // công dụng chòm sao đang chọn
                tooltip.add(Component.literal(" ").append(Component.translatable(
                        Constellation.byIndex(selected(stack)).nameKey() + ".short")
                        .withStyle(net.minecraft.ChatFormatting.GRAY)));
            }
            tooltip.add(Component.translatable(base + "shift"));
        }
        tooltip.add(Component.translatable(base + "lore"));
    }

    private static Component signName(Constellation sign) {
        return Component.translatable(sign.nameKey()).withStyle(style -> style.withColor(sign.color));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.is(newStack.getItem());
    }
}
