package com.orexpansion.item.weapon.singulariumexcalibur;

import com.orexpansion.registry.ModEntities;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/** Vết rách không gian, tia, đạn lớn, vết hút và hố đen dùng chung một thực thể. */
public class RiftEntity extends Entity {

    public static final int SLASH = 0, BEAM = 1, ORB = 2, VORTEX = 3, HOLE = 4;

    private static final double VORTEX_RADIUS = 8.0;
    private static final double HOLE_RADIUS = 7.0;
    private static final int HOLE_BLOCKS = 4;
    private static final float VORTEX_DAMAGE = 20.0F;
    private static final float HOLE_DAMAGE = 10.0F;

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> VEC =
            SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.VECTOR3);

    private UUID owner;
    private int life = 40;
    private final Set<Integer> struck = new HashSet<>();

    public RiftEntity(EntityType<? extends RiftEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    /** vec: hướng bay (ORB) hoặc đầu kia của tia (BEAM). */
    static void spawn(Player player, int kind, Vec3 at, Vec3 vec, int life) {
        spawn((ServerLevel) player.level(), player.getUUID(), kind, at, vec, life);
    }

    private static void spawn(ServerLevel level, UUID owner, int kind, Vec3 at, Vec3 vec, int life) {
        RiftEntity rift = new RiftEntity(ModEntities.RIFT.get(), level);
        rift.setPos(at);
        rift.entityData.set(KIND, kind);
        rift.entityData.set(VEC, vec.toVector3f());
        rift.owner = owner;
        rift.life = life;
        level.addFreshEntity(rift);
    }

    public int kind() { return entityData.get(KIND); }

    public Vector3f vec() { return entityData.get(VEC); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (player == null || player.level() != level) {
            discard();
            return;
        }
        switch (kind()) {
            case ORB -> orb(level, player);
            case VORTEX -> vortex(level, player);
            case HOLE -> hole(level, player);
            default -> { }
        }
        if (tickCount >= life) discard();
    }

    private void orb(ServerLevel level, ServerPlayer player) {
        Vec3 next = position().add(new Vec3(vec()).scale(1.2));
        HitResult block = level.clip(new ClipContext(position(), next,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean hit = block.getType() != HitResult.Type.MISS;
        setPos(hit ? block.getLocation() : next);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.2),
                e -> ExcaliburAbilities.canHit(player, e))) {
            if (struck.add(e.getId())) {
                ExcaliburAbilities.damage(e, damageSources().mobProjectile(this, player),
                        ExcaliburAbilities.BEAM_DAMAGE, ExcaliburAbilities.BASE_PIERCE);
            }
        }
        if (hit || tickCount >= life) {
            spawn(level, owner, HOLE, position(), Vec3.ZERO, 80);
            ExcaliburAbilities.sound(this, SoundEvents.END_PORTAL_SPAWN, 0.8F, 0.6F);
            discard();
        }
    }

    /** Hút mọi thực thể trừ người dùng, kỵ sĩ và khối hỗn tạp. */
    private void pull(ServerLevel level, ServerPlayer player, double radius, double strength) {
        for (Entity e : level.getEntities(this, AABB.ofSize(position(), radius * 2, radius * 2, radius * 2))) {
            if (e == player || e instanceof RiftEntity || e.isSpectator()
                    || e instanceof Player p && p.isCreative()
                    || e instanceof VoidSummonEntity s && s.immuneToPull()) continue;
            Vec3 to = position().subtract(e.position().add(0, e.getBbHeight() * 0.5, 0));
            double distance = to.length();
            if (distance > radius || distance < 0.3) continue;
            e.setDeltaMovement(e.getDeltaMovement().scale(0.8).add(to.normalize().scale(strength)));
            e.hurtMarked = true;
            e.fallDistance = 0;
        }
    }

    private void vortex(ServerLevel level, ServerPlayer player) {
        pull(level, player, VORTEX_RADIUS, 0.18);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 8, 0.5, 0.5, 0.5, 0.5);
        if (tickCount < life - 1) return;
        for (Entity e : level.getEntities(this, getBoundingBox().inflate(4.0))) {
            if (e instanceof VoidSummonEntity s && s.ownedBy(player)) {
                if (!s.immuneToPull()) s.discard();
            } else if (ExcaliburAbilities.canHit(null, e) && e != player
                    && !(e instanceof Player p && !player.canHarmPlayer(p))) {
                ExcaliburAbilities.damage((LivingEntity) e, damageSources().mobProjectile(this, player),
                        VORTEX_DAMAGE, ExcaliburAbilities.BASE_PIERCE);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        ExcaliburAbilities.sound(this, SoundEvents.GENERIC_EXPLODE, 1.5F, 0.7F);
        VoidSummonEntity.spawnKnight(player, position());
    }

    private void hole(ServerLevel level, ServerPlayer player) {
        pull(level, player, HOLE_RADIUS, 0.16);
        int ring = tickCount / 5;
        if (tickCount % 5 == 0 && ring <= HOLE_BLOCKS) devour(level, player, ring);
        for (Entity e : level.getEntities(this, getBoundingBox().inflate(2.5))) {
            if (e instanceof VoidSummonEntity s && s.ownedBy(player)) {
                if (!s.immuneToPull()) {
                    s.discard();
                    VoidSummonEntity.feedAmalgam(player, position());
                }
            } else if (tickCount % 10 == 0 && e != player && ExcaliburAbilities.canHit(null, e)
                    && !(e instanceof Player p && !player.canHarmPlayer(p))) {
                ExcaliburAbilities.damage((LivingEntity) e, damageSources().mobProjectile(this, player),
                        HOLE_DAMAGE, ExcaliburAbilities.BASE_PIERCE);
            }
        }
    }

    /** Nuốt một lớp block. Chừa bedrock, obsidian và block có dữ liệu (rương, lò...). */
    private void devour(ServerLevel level, ServerPlayer player, int ring) {
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-ring, -ring, -ring),
                center.offset(ring, ring, ring))) {
            double d = Math.sqrt(pos.distSqr(center));
            if (d > ring + 0.5 || d <= ring - 0.5 || !level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (state.isAir() || hardness < 0 || hardness >= 50 || state.hasBlockEntity()
                    || !player.mayBuild() || !level.mayInteract(player, pos)
                    || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player))) continue;
            level.removeBlock(pos, false);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, SLASH);
        entityData.define(VEC, new Vector3f());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
