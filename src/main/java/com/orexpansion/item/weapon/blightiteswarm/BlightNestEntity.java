package com.orexpansion.item.weapon.blightiteswarm;

import net.minecraft.world.entity.OwnableEntity;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.util.DeployedDevice;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Tổ ký sinh: thả 7 con, đóng lại khi tất cả đã về (hoặc tổ bị phá). */
public class BlightNestEntity extends DeployedDevice {

    private static final int BUGS = 7;
    private static final int IDLE_LIMIT = 600; // không bám được ai 30s thì gọi về
    static final double RANGE = 16.0;
    private static final double CHASE_RANGE = 32.0; // đuổi theo mục tiêu chủ đánh

    private UUID owner;
    private final List<BlightBugEntity> bugs = new ArrayList<>();
    private final Set<UUID> hostilePlayers = new HashSet<>();
    private boolean spawned;
    private int idle;
    private LivingEntity marked;

    void mark(LivingEntity e) {
        if (canMark(e)) marked = e;
    }

    /** Mục tiêu chủ vừa đánh, còn sống và còn trong tầm đuổi. */
    LivingEntity marked() {
        if (marked != null && (marked.isRemoved() || !canMark(marked))) marked = null;
        return marked;
    }

    private boolean canMark(LivingEntity e) {
        ServerPlayer player = ownerPlayer();
        if (player == null || e == player || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand
                || e.isAlliedTo(player) || e.distanceToSqr(this) > CHASE_RANGE * CHASE_RANGE
                || e instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(e instanceof Player other) || !other.isCreative() && player.canHarmPlayer(other);
    }

    void recall() {
        marked = null;
        bugs.forEach(BlightBugEntity::recall);
    }

    public BlightNestEntity(EntityType<? extends BlightNestEntity> type, Level level) {
        super(type, level);
    }

    void setOwner(UUID id) {
        owner = id;
    }

    @Override
    protected UUID ownerId() {
        return owner;
    }

    ServerPlayer ownerPlayer() {
        return level() instanceof ServerLevel server ? server.getServer().getPlayerList().getPlayer(owner) : null;
    }

    List<BlightBugEntity> bugs() {
        return bugs;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        ServerPlayer player = ownerPlayer();
        if (player == null) {
            discard();
            return;
        }
        if (isDying()) {
            if (deathTime == 2) {
                bugs.forEach(BlightBugEntity::discard);
                bugs.clear();
                BlightPower.startCooldown(player);
            }
            return;
        }
        if (!spawned) {
            spawned = true;
            for (int i = 0; i < BUGS; i++) {
                BlightBugEntity bug = new BlightBugEntity(ModEntities.BLIGHT_BUG.get(), server);
                bug.init(this, i);
                server.addFreshEntity(bug);
                bugs.add(bug);
            }
            server.playSound(null, blockPosition(), SoundEvents.BEEHIVE_EXIT, SoundSource.PLAYERS, 1.0F, 0.6F);
        }
        rememberHostiles(player);
        bugs.removeIf(BlightBugEntity::isRemoved);
        idle = bugs.stream().anyMatch(BlightBugEntity::isAttached) ? 0 : idle + 1;
        if (idle == IDLE_LIMIT) bugs.forEach(BlightBugEntity::recall);
        if (bugs.isEmpty()) {
            BlightPower.startCooldown(player);
            discard();
        }
    }

    /** Người chơi đánh chủ hoặc bị chủ đánh trong lúc tổ còn hoạt động. */
    private void rememberHostiles(ServerPlayer player) {
        if (player.getLastHurtByMob() instanceof Player p) hostilePlayers.add(p.getUUID());
        if (player.getLastHurtMob() instanceof Player p
                && player.tickCount - player.getLastHurtMobTimestamp() < 100) hostilePlayers.add(p.getUUID());
    }

    boolean isHostile(LivingEntity e) {
        if (e == marked()) return true;
        ServerPlayer player = ownerPlayer();
        if (player == null || e == player || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand
                || e.isAlliedTo(player) || e.distanceToSqr(this) > RANGE * RANGE) return false;
        if (e instanceof Player other) {
            return !other.isCreative() && player.canHarmPlayer(other)
                    && (hostilePlayers.contains(other.getUUID())
                    || player.getTeam() != null && other.getTeam() != null);
        }
        return e instanceof Enemy || e instanceof Mob mob && mob.getTarget() == player;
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
