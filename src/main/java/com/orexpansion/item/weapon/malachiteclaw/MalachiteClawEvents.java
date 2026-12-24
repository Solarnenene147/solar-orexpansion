package com.orexpansion.item.weapon.malachiteclaw;

import com.orexpansion.registry.ModSounds;
import com.orexpansion.OrExpansion;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class MalachiteClawEvents {

    // ---- Stack (sửa ở đây) ----
    private static final int   HITS_TO_CHARGE  = 5;
    private static final long  STACK_TIMEOUT   = 60;    // tick (3 giây)
    private static final float FINISHER_DAMAGE = 10.0F;

    // ---- Tỷ lệ rơi đồ ----
    private static final float CROP_CHANCE = 0.25F;
    private static final float IRON_CHANCE = 0.02F;
    private static final Item[] CROPS = { Items.WHEAT, Items.CARROT, Items.POTATO, Items.BEETROOT };

    private static final String STACKS_KEY = "orexpansion:claw_stacks";
    private static final String LAST_KEY = "orexpansion:claw_last_hit";

    static boolean expired(Player player) {
        return player.level().getGameTime() - player.getPersistentData().getLong(LAST_KEY) > STACK_TIMEOUT;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof Player player)) return;
        if (player.level().isClientSide || !MalachiteClawItem.isDual(player)) return;

        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        // Chỉ tính đòn đánh đã hồi đủ (spam chuột không được stack).
        if (!data.contains(MalachiteClawItem.SWING_KEY)
                || data.getLong(MalachiteClawItem.SWING_KEY) != now) return;
        data.remove(MalachiteClawItem.SWING_KEY);

        int stacks = expired(player) ? 0 : data.getInt(STACKS_KEY);
        data.putLong(LAST_KEY, now);

        if (stacks >= HITS_TO_CHARGE) {
            event.setAmount(Math.max(event.getAmount(), FINISHER_DAMAGE));
            data.putInt(STACKS_KEY, 0);
            setCharged(player, false);
            player.getOffhandItem().hurtAndBreak(1, player,
                    p -> p.broadcastBreakEvent(net.minecraft.world.InteractionHand.OFF_HAND));
            pounceEffect(player, event.getEntity());
        } else {
            data.putInt(STACKS_KEY, ++stacks);
            if (stacks >= HITS_TO_CHARGE) setCharged(player, true);
        }
    }

    private static void setCharged(Player player, boolean charged) {
        for (ItemStack stack : new ItemStack[] { player.getMainHandItem(), player.getOffhandItem() }) {
            if (charged) stack.getOrCreateTag().putBoolean(MalachiteClawItem.CHARGED_TAG, true);
            else stack.removeTagKey(MalachiteClawItem.CHARGED_TAG);
        }
    }

    private static void pounceEffect(Player player, LivingEntity target) {
        if (!(player.level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                target.getX(), target.getY(0.6), target.getZ(), 3, 0.3, 0.3, 0.3, 0);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                ModSounds.CLAW_CRIT.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (!(event.getSource().getDirectEntity() instanceof Player player)) return;
        if (!(player.getMainHandItem().getItem() instanceof MalachiteClawItem)) return;

        RandomSource random = mob.getRandom();
        if (random.nextFloat() < CROP_CHANCE) {
            drop(event, mob, CROPS[random.nextInt(CROPS.length)]);
        }
        if (random.nextFloat() < IRON_CHANCE) {
            drop(event, mob, Items.IRON_INGOT);
        }
    }

    private static void drop(LivingDropsEvent event, Mob mob, Item item) {
        event.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(),
                new ItemStack(item)));
    }
}
