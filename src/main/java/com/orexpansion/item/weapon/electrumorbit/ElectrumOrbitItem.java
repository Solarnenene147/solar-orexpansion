package com.orexpansion.item.weapon.electrumorbit;

import com.orexpansion.registry.ModSounds;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.orexpansion.item.GradientText;
import com.orexpansion.registry.ModEffects;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ElectrumOrbitItem extends Item {

    // ---- Chỉ số (sửa ở đây) ----
    private static final double MELEE_DAMAGE = 8.0;
    private static final double MELEE_SPEED = 1.6;
    private static final int COOLDOWN = 100;          // 5 giây
    private static final double ABSORB_REACH = 8.0;

    private static final String ELEMENT = "Element";
    private static final String THROWN = "Thrown";

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public ElectrumOrbitItem(Properties properties) {
        super(properties);
        this.modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                        "Weapon modifier", MELEE_DAMAGE - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                        "Weapon modifier", MELEE_SPEED - 4.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    public static Element element(ItemStack stack) {
        return Element.byId(stack.hasTag() ? stack.getTag().getInt(ELEMENT) : 0);
    }

    public static boolean isThrown(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(THROWN);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || isThrown(stack)) return InteractionResultHolder.pass(stack);

        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) absorb((ServerLevel) level, player, stack);
            else throwRing((ServerLevel) level, player, stack);
        }
        // sidedSuccess làm tay vung: hoạt ảnh sử dụng vật phẩm
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Shift + chuột phải: hút nguyên tố từ nơi crosshair đang nhắm. */
    private void absorb(ServerLevel level, Player player, ItemStack stack) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(ABSORB_REACH));
        BlockHitResult hit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        boolean miss = hit.getType() == HitResult.Type.MISS;
        Element element = miss ? Element.WIND : Element.of(level, hit.getBlockPos());
        stack.getOrCreateTag().putInt(ELEMENT, element.ordinal());

        // Luồng hạt bay từ nguồn về người chơi
        Vec3 from = miss ? eye.add(player.getLookAngle().scale(3)) : hit.getLocation();
        Vec3 to = player.position().add(0, 1.0, 0);
        for (int i = 0; i <= 16; i++) {
            Vec3 p = from.lerp(to, i / 16.0);
            level.sendParticles(element.particle, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.01);
        }
        level.playSound(null, player.blockPosition(), ModSounds.ORBIT_ABSORB.get(),
                SoundSource.PLAYERS, 1.5F, 1.2F);
        player.displayClientMessage(Component.translatable("element.orexpansion."
                + element.name().toLowerCase(java.util.Locale.ROOT)).withStyle(element.color), true);
    }

    /** Chuột phải: ném vòng. Có nguyên tố thì thành đòn đặc biệt và tiêu hao nguyên tố. */
    private void throwRing(ServerLevel level, Player player, ItemStack stack) {
        if (ElectrumRingEntity.isOut(player)) return;
        Element element = element(stack);
        stack.getOrCreateTag().remove(ELEMENT);
        stack.getOrCreateTag().putBoolean(THROWN, true);
        level.addFreshEntity(new ElectrumRingEntity(level, player, stack, element));

        if (element == Element.EARTH) {
            player.addEffect(new MobEffectInstance(ModEffects.EARTH_ARMOR.get(), 200, 3)); // 4 giáp ảo, 10s
        } else if (element == Element.WIND) {
            player.addEffect(new MobEffectInstance(ModEffects.TAILWIND.get(), 120));     // 6s
        }
        level.playSound(null, player.blockPosition(), ModSounds.ORBIT_THROW.get(),
                SoundSource.PLAYERS, 0.9F, 1.3F);
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        player.getCooldowns().addCooldown(this, COOLDOWN);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        // Vòng bị mất (thoát game, đổi chiều không gian...) thì trả lại
        if (!level.isClientSide && entity instanceof Player player && isThrown(stack)
                && !ElectrumRingEntity.isOut(player)) {
            stack.getOrCreateTag().remove(THROWN);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = "tooltip.orexpansion.electrum_orbit";
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        for (String part : new String[]{"earth", "water", "wind", "fire"}) {
            tooltip.add(Component.translatable(key + "." + part));
        }
        Element element = element(stack);
        tooltip.add(Component.translatable("element.orexpansion."
                + element.name().toLowerCase(java.util.Locale.ROOT)).withStyle(element.color));
        tooltip.add(Component.translatable(key + ".lore"));
    }
}
