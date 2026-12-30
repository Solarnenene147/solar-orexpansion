package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEntities;

import java.util.UUID;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sói chòm sao để cưỡi. Không lưu vào thế giới, tự biến mất khi chiêu kết thúc. */
public class StarWolfEntity extends PathfinderMob implements PlayerRideableJumping {

    private static final float SPEED = 0.266F;    // ~2 lần người chơi chạy nhanh
    private static final double JUMP = 0.75;      // cao ~3.5 block

    private UUID owner;
    private boolean pendingJump;
    private int lungeReady, howlReady;

    public StarWolfEntity(EntityType<? extends StarWolfEntity> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    void setOwner(UUID owner) {
        this.owner = owner;
    }

    boolean tryLunge() {
        if (tickCount < lungeReady) return false;
        lungeReady = tickCount + 60;
        return true;
    }

    boolean tryHowl() {
        if (tickCount < howlReady) return false;
        howlReady = tickCount + 100;
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        // đề phòng chủ biến mất: quá 21 giây thì tự huỷ
        if (!level().isClientSide && (owner == null || tickCount > 420)) discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getVehicle() == this || isVehicle()) return InteractionResult.PASS;
        if (!level().isClientSide && player.getUUID().equals(owner)) player.startRiding(this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void tickRidden(Player rider, Vec3 travel) {
        super.tickRidden(rider, travel);
        setRot(rider.getYRot(), rider.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (isControlledByLocalInstance() && onGround() && pendingJump) {
            pendingJump = false;
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x, JUMP, v.z);
            hasImpulse = true;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 travel) {
        float forward = rider.zza < 0 ? rider.zza * 0.4F : rider.zza;
        return new Vec3(rider.xxa * 0.6F, 0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return SPEED;
    }

    @Override
    public double getPassengersRidingOffset() {
        return 1.1;
    }

    @Override
    public void onPlayerJump(int power) {
        if (power >= 0) pendingJump = true;
    }

    @Override
    public boolean canJump() {
        return true;
    }

    @Override
    public void handleStartJump(int power) {}

    @Override
    public void handleStopJump() {}

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent event) {
            event.put(ModEntities.STAR_WOLF.get(), Mob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, SPEED).build());
        }
    }
}
