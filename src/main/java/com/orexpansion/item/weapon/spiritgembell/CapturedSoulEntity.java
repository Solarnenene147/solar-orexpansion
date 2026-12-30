package com.orexpansion.item.weapon.spiritgembell;

import com.orexpansion.registry.ModItems;

import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Đốm linh hồn để lại khi mob chết, tồn tại 10 giây. */
public class CapturedSoulEntity extends Entity {
    private static final int LIFETIME = 200;
    private UUID owner;
    private CompoundTag soul = new CompoundTag();

    public CapturedSoulEntity(EntityType<? extends CapturedSoulEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    void setSoul(UUID owner, CompoundTag soul) {
        this.owner = owner;
        this.soul = soul;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount > LIFETIME || owner == null) {
            discard();
            return;
        }
        if (tickCount % 3 == 0 && level().getPlayerByUUID(owner) instanceof ServerPlayer player) {
            player.serverLevel().sendParticles(player, ParticleTypes.SOUL_FIRE_FLAME, false,
                    getX(), getY() + 0.5, getZ(), 3, 0.15, 0.2, 0.15, 0.005);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (isRemoved() || !player.getUUID().equals(owner) || !hasBell(player)) return InteractionResult.PASS;
        bind((ServerPlayer) player);
        return InteractionResult.SUCCESS;
    }

    boolean ownedBy(Player player) {
        return player.getUUID().equals(owner);
    }

    void bind(ServerPlayer player) {
        SoulStorage.absorb(player, soul.copy());
        discard();
    }

    static boolean hasBell(Player player) {
        return player.getInventory().contains(new net.minecraft.world.item.ItemStack(ModItems.SPIRITGEM_BELL.get()));
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
