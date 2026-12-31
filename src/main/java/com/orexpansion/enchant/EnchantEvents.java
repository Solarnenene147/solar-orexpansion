package com.orexpansion.enchant;

import com.orexpansion.OrExpansion;
import com.orexpansion.enchant.ModEnchantments.Def;
import com.orexpansion.enchant.ModEnchantments.Fx;
import com.orexpansion.enchant.ModEnchantments.Kind;
import com.orexpansion.util.Allies;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

/** Toàn bộ tác dụng phù phép, xử lý ở một chỗ để không phải sửa code từng vũ khí. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public final class EnchantEvents {

    private static final String WEAPONS = "com.orexpansion.item.weapon.";
    private static final String KEY = "orexpansion_ench_";
    /** Chặn sát thương lan tự kích hoạt lại chính nó (server chạy một luồng). */
    private static boolean splashing;

    private record Active(Player player, Def def, int level) {}

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || splashing) return;
        if (victim instanceof Player holder) guard(event, holder);

        Active a = resolve(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (a == null || victim == a.player() || Allies.sameSide(a.player(), victim)) return;
        Player player = a.player();
        float base = event.getAmount();
        float bonus = 0;
        double spread = 0;
        for (Fx fx : a.def().effects()) if (fx.kind() == Kind.SPREAD) spread = fx.value();
        for (Fx fx : a.def().effects()) {
            double v = fx.value() * a.level();
            switch (fx.kind()) {
                case DAMAGE -> {
                    bonus += v / 100;
                }
                case EXECUTE -> {
                    if (victim.getHealth() < victim.getMaxHealth() * 0.35F) {
                        bonus += v / 100;
                    }
                }
                case OPENER -> {
                    if (victim.getHealth() >= victim.getMaxHealth()) {
                        bonus += v / 100;
                    }
                }
                case ARMORED -> {
                    if (victim.getArmorValue() > 0) {
                        bonus += v / 100;
                    }
                }
                case RANGE -> {
                    double extra = Math.min(v / 100 * (player.distanceTo(victim) / 4), v / 100 * 6);
                    if (extra > 0) {
                        bonus += extra;
                    }
                }
                case DEBUFF -> {
                    victim.addEffect(new MobEffectInstance(fx.effect(), (int) v * 40 + 40, 0), player);
                    // SPREAD: lây hiệu ứng sang kẻ địch gần, khắc phục điểm yếu đánh đơn mục tiêu
                    if (spread > 0) {
                        for (LivingEntity e2 : around(player, victim, spread)) {
                            if (Allies.canAttack(player, e2)) {
                                e2.addEffect(new MobEffectInstance(fx.effect(), (int) v * 40 + 40, 0), player);
                            }
                        }
                    }
                }
                case FIRE -> {
                    victim.setSecondsOnFire((int) v);
                }
                case LIFESTEAL -> {
                    if (ready(player, "heal", 10)) {
                        player.heal(Math.min((float) (base * v / 100), 4.0F * a.level()));
                    }
                }
                case SPLASH -> {
                    if (ready(player, "splash", 10)) {
                        splash(player, victim, (float) (base * v / 100));
                    }
                }
                case KNOCK -> {
                    victim.knockback(v, player.getX() - victim.getX(), player.getZ() - victim.getZ());
                }
                case PULL -> {
                    Vec3 to = player.position().subtract(victim.position()).normalize().scale(v);
                    double resist = 1 - victim.getAttributeValue(
                            net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                    victim.setDeltaMovement(victim.getDeltaMovement().add(to.scale(Math.max(0, resist))));
                    victim.hurtMarked = true;
                }
                case SELF_HIT -> {
                    player.addEffect(new MobEffectInstance(fx.effect(), (int) v * 20, 0));
                }
                case SHIELD_ON_HIT -> {
                    if (ready(player, "shield", 20)) {
                        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), (float) v));
                    }
                }
                default -> {}
            }
        }
        event.setAmount(base * (1 + bonus));
    }

    /** GUARD: chỉ cần cầm vũ khí trên tay. */
    private static void guard(LivingHurtEvent event, Player holder) {
        for (ItemStack stack : new ItemStack[] {holder.getMainHandItem(), holder.getOffhandItem()}) {
            Def def = ModEnchantments.DEFS.get(path(stack));
            if (def == null) continue;
            int level = level(stack, def);
            for (Fx fx : def.effects()) {
                if (level > 0 && fx.kind() == Kind.GUARD) {
                    event.setAmount(event.getAmount() * (float) (1 - fx.value() * level / 100));
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        Active a = resolve(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (a == null || event.getEntity() == a.player()) return;
        for (Fx fx : a.def().effects()) {
            float v = (float) fx.value() * a.level();
            if (fx.kind() == Kind.KILL_HEAL) {
                a.player().heal(v);
            }
            if (fx.kind() == Kind.KILL_ABSORB) {
                a.player().setAbsorptionAmount(Math.max(a.player().getAbsorptionAmount(), v));
            }
        }
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Def def = ModEnchantments.DEFS.get(path(stack));
        if (player.level().isClientSide || def == null) return;
        int level = level(stack, def);
        // Vũ khí ném tiêu hao: nhớ cấp phù phép để áp khi nó trúng đích.
        player.getPersistentData().putInt(KEY + def.weapon(), level);
        if (level == 0 || player.getCooldowns().isOnCooldown(stack.getItem())) return;
        Active a = new Active(player, def, level);
        for (Fx fx : def.effects()) {
            double v = fx.value() * level;
            if (fx.kind() == Kind.USE_BUFF && ready(player, "buff", 200)) {
                player.addEffect(new MobEffectInstance(fx.effect(), (int) v * 20, 0));
            } else if (fx.kind() == Kind.USE_GLOW && ready(player, "glow", 200)) {
                for (LivingEntity e : around(player, player, v)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100 * level, 0));
                }
            } else if (fx.kind() == Kind.USE_ALLY && ready(player, "ally", 200)) {
                player.heal((float) v);
                for (LivingEntity e : around(player, player, 8)) {
                    if (e instanceof Player || Allies.sameSide(player, e)) e.heal((float) v);
                }
            }
        }
    }

    /** Vũ khí của mod chỉ phù phép được ở Bàn Phù Phép Rune, không qua đe. */
    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent event) {
        if (ModEnchantments.DEFS.containsKey(path(event.getLeft()))
                && !EnchantmentHelper.getEnchantments(event.getRight()).isEmpty()) {
            event.setCanceled(true);
        }
    }

    /** Dòng mô tả ngắn của phù phép ngay dưới tên, để người chơi biết nó làm gì. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        for (var entry : EnchantmentHelper.getEnchantments(event.getItemStack()).entrySet()) {
            if (!(entry.getKey() instanceof WeaponEnchantment)) continue;
            String id = ForgeRegistries.ENCHANTMENTS.getKey(entry.getKey()).getPath();
            event.getToolTip().add(Component.translatable("enchantment.orexpansion." + id + ".desc")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    /** Tìm xem đòn này thuộc vũ khí nào: entity của vũ khí, linh hồn triệu hồi, hoặc đồ đang cầm. */
    private static Active resolve(Entity attacker, Entity direct) {
        if (attacker == null) return null;
        Player player = attacker instanceof Player p ? p : null;
        boolean soul = attacker.getPersistentData().hasUUID("orexpansion:soul_owner");
        if (player == null) {
            java.util.UUID owner = soul ? attacker.getPersistentData().getUUID("orexpansion:soul_owner")
                    : Allies.ownerOf(attacker);
            if (owner != null) player = attacker.level().getPlayerByUUID(owner);
        }
        if (player == null) return null;

        if (soul) return carried(player, "spiritgem_bell");
        Entity source = direct == null ? attacker : direct;
        if (source != player && source.getClass().getName().startsWith(WEAPONS)) {
            String folder = source.getClass().getName().substring(WEAPONS.length()).split("\\.")[0];
            for (String weapon : ModEnchantments.DEFS.keySet()) {
                String alloy = weapon.substring(0, weapon.indexOf('_'));
                if (folder.startsWith(alloy) || folder.equals("railgun") && alloy.equals("hyperionite")) {
                    return carried(player, weapon);
                }
            }
        }
        if (attacker != player) return null;
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            String id = path(stack);
            if (id.startsWith("astralite_")) return carried(player, "astralite_compass");
            Def def = ModEnchantments.DEFS.get(id);
            if (def != null) {
                int level = level(stack, def);
                return level > 0 ? new Active(player, def, level) : null;
            }
        }
        return null;
    }

    /** Cấp cao nhất của vũ khí đang mang theo; vũ khí tiêu hao đã ném thì lấy cấp đã nhớ. */
    private static Active carried(Player player, String weapon) {
        Def def = ModEnchantments.DEFS.get(weapon);
        int best = 0;
        boolean found = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (path(stack).equals(weapon)) {
                found = true;
                best = Math.max(best, level(stack, def));
            }
        }
        if (!found && (weapon.equals("echostone_grenade") || weapon.equals("solarite_flare_disc"))) {
            best = player.getPersistentData().getInt(KEY + weapon);
        }
        return best > 0 ? new Active(player, def, best) : null;
    }

    private static int level(ItemStack stack, Def def) {
        return stack.getEnchantmentLevel(ModEnchantments.ALL.get(def.weapon()).get());
    }

    private static String path(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals(OrExpansion.MOD_ID) ? id.getPath() : "";
    }

    private static boolean ready(Player player, String what, int ticks) {
        long now = player.level().getGameTime();
        long last = player.getPersistentData().getLong(KEY + what);
        if (last <= now && now - last < ticks) return false;
        player.getPersistentData().putLong(KEY + what, now);
        return true;
    }

    private static java.util.List<LivingEntity> around(Player player, Entity center, double range) {
        return center.level().getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(range),
                e -> e != player && e != center && e.isAlive());
    }

    private static void splash(Player player, LivingEntity victim, float damage) {
        splashing = true;
        try {
            for (LivingEntity e : around(player, victim, 3)) {
                if (Allies.canAttack(player, e)) {
                    e.hurt(player.damageSources().indirectMagic(player, player), damage);
                }
            }
        } finally {
            splashing = false;
        }
    }

    private EnchantEvents() {}
}
