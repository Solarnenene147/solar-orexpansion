package com.orexpansion.item.weapon.abyssaliteharpoon;

import com.orexpansion.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import java.util.UUID;

/** Hố xoáy (hoặc xoáy nước) hút mọi entity trừ chủ. */
public class AbyssVortexEntity extends Entity {

    private static final double RADIUS = 6.0;
    private static final double PULL = 0.09;
    private static final double SWIRL = 0.05;
    private static final double WATER_BONUS = 1.25;

    private UUID owner;
    private int life = 100;
    private boolean water;
    private double bonus = 1.0;

    public AbyssVortexEntity(EntityType<? extends AbyssVortexEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public AbyssVortexEntity(Level level, Player owner, Vec3 pos, int life, boolean water) {
        this(ModEntities.ABYSS_VORTEX.get(), level);
        this.owner = owner.getUUID();
        this.life = life;
        this.water = water;
        setPos(pos.x, pos.y, pos.z);
        this.bonus = owner.isInWater() || level.getFluidState(blockPosition())
                .is(net.minecraft.tags.FluidTags.WATER) ? WATER_BONUS : 1.0;
    }

    void shorten(int ticks) {
        life = Math.min(life, tickCount + ticks);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (tickCount > life) {
            discard();
            return;
        }

        for (Entity e : server.getEntities(this, getBoundingBox().inflate(RADIUS), this::canPull)) {
            Vec3 to = position().subtract(e.position().add(0, e.getBbHeight() * 0.5, 0));
            double distance = to.length();
            if (distance > RADIUS) continue;
            if (distance < 0.8) {
                e.setDeltaMovement(e.getDeltaMovement().scale(0.5));
            } else {
                Vec3 inward = to.normalize();
                Vec3 swirl = new Vec3(-inward.z, 0, inward.x);
                e.setDeltaMovement(e.getDeltaMovement().scale(0.85)
                        .add(inward.scale(PULL * 1.6 * bonus))
                        .add(swirl.scale(SWIRL * bonus)));
            }
            e.fallDistance = 0;
            e.hurtMarked = true;
        }

        // Ba nhánh xoắn ốc hút vào tâm
        for (int arm = 0; arm < 3; arm++) {
            for (int i = 1; i <= 6; i++) {
                double r = i * RADIUS / 9.0;
                double a = arm * Math.PI * 2 / 3 + i * 0.6 - tickCount * 0.35 * bonus;
                server.sendParticles(water ? ParticleTypes.SPLASH
                                : (i % 2 == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.SQUID_INK),
                        getX() + Math.cos(a) * r, getY() + i * 0.05, getZ() + Math.sin(a) * r,
                        water ? 4 : 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        server.sendParticles(water ? ParticleTypes.NAUTILUS : ParticleTypes.PORTAL,
                getX(), getY() + 0.3, getZ(), 6, 0.4, 0.4, 0.4, 0.5);
        if (tickCount % 20 == 1) {
            server.playSound(null, getX(), getY(), getZ(),
                    water ? SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT : SoundEvents.PORTAL_AMBIENT,
                    SoundSource.PLAYERS, 1.0F, 0.8F);
        }
    }

    private boolean canPull(Entity e) {
        if (e.getUUID().equals(owner) || e.isSpectator() || !e.isAlive()) return false;
        if (e instanceof HarpoonEntity || e instanceof AbyssVortexEntity || e instanceof LightningBolt
                || e instanceof HangingEntity || e instanceof ArmorStand) return false;
        return !(e instanceof Player p && p.getAbilities().flying);
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
