package com.orexpansion.item.weapon.azuritelantern;

import com.orexpansion.registry.ModItems;
import com.orexpansion.util.DeployedDevice;
import java.util.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

public class AzuriteLanternEntity extends DeployedDevice implements ItemSupplier {
    private static final double RADIUS = 8.0;
    private static final int LIFETIME = 600; // 30 giây
    private static final UUID SLOW_ID = UUID.fromString("6f1d2b8e-3c44-4a57-9d0e-2a7b5c1e9f31");
    private static final Attribute[] SPEEDS = {Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED};
    private final Set<LivingEntity> slowed = new HashSet<>();
    private UUID owner;
    private int age;

    public AzuriteLanternEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setOwner(UUID id) {
        owner = id;
    }

    @Override
    public void tick() {
        super.tick();
        if (isDying()) { clearSlow(); return; }
        if (!(level() instanceof ServerLevel level) || owner == null) return;
        if (++age > LIFETIME) { startDying(); return; }

        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player == null) { clearSlow(); return; }
        if (!getUUID().equals(AzuriteLanternItem.activeLantern(player))) { startDying(); return; }

        Set<LivingEntity> now = new HashSet<>(level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(RADIUS),
                e -> e.isAlive() && distanceToSqr(e) <= RADIUS * RADIUS && isTarget(player, e)));

        slowed.removeIf(e -> {
            if (now.contains(e)) return false;
            removeSlow(e);
            return true;
        });
        for (LivingEntity e : now) {
            for (Attribute a : SPEEDS) {
                AttributeInstance inst = e.getAttribute(a);
                if (inst != null && inst.getModifier(SLOW_ID) == null) {
                    inst.addTransientModifier(new AttributeModifier(SLOW_ID, "azurite_slow",
                            -0.5, AttributeModifier.Operation.MULTIPLY_TOTAL));
                }
            }
            slowed.add(e);
            if (age % 100 == 0) e.hurt(damageSources().indirectMagic(this, player), 1.0F);
        }
        if (age % 2 == 0) wave(level);
    }

    private boolean isTarget(Player ownerPlayer, LivingEntity e) {
        if (e == ownerPlayer || AzuriteLanternItem.isImmune(ownerPlayer, e)) return false;
        if (e instanceof OwnableEntity pet && ownerPlayer.getUUID().equals(pet.getOwnerUUID())) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator() && ownerPlayer.canHarmPlayer(p);
        return e instanceof Enemy || e instanceof NeutralMob;
    }

    private void wave(ServerLevel level) {
        double r = RADIUS * ((age % 40) + 1) / 40.0;
        DustParticleOptions blue = new DustParticleOptions(new Vector3f(0.25F, 0.43F, 0.91F), 1.0F);
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            level.sendParticles(blue, getX() + Math.cos(a) * r, getY() - 0.9,
                    getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    private void removeSlow(LivingEntity e) {
        for (Attribute a : SPEEDS) {
            AttributeInstance inst = e.getAttribute(a);
            if (inst != null) inst.removeModifier(SLOW_ID);
        }
    }

    private void clearSlow() {
        slowed.forEach(this::removeSlow);
        slowed.clear();
    }

    @Override
    public void onRemovedFromWorld() {
        clearSlow();
        super.onRemovedFromWorld();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (isDying() || !player.getUUID().equals(owner)) return InteractionResult.PASS;
        if (!level().isClientSide) discard();
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected UUID ownerId() {
        return owner;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(ModItems.AZURITE_LANTERN.get());
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        age = tag.getInt("Age");
        if (tag.contains("Health")) health = tag.getFloat("Health");
        if (health <= 0) deathTime = 1;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Age", age);
        tag.putFloat("Health", health);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}