package com.orexpansion.item.weapon.abyssaliteharpoon;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.ItemStack;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.Tags;

/** Harpoon đang bay / cắm / thu về. Server tự di chuyển, client chỉ vẽ theo. */
public class HarpoonEntity extends Projectile {

    private static final double SPEED = 2.8;            // trident: 2.5
    private static final double GRAVITY = 0.03;         // trident: 0.05
    private static final double DRAG = 0.99;
    private static final double RETURN_SPEED = 2.5;
    private static final double WATER_BONUS = 1.25;
    private static final double MAX_RANGE = 64.0;
    private static final float THROW_DAMAGE = 12.0F;
    private static final int VORTEX_TICKS = 120;
    private static final int PIN_TICKS = 100;
    private static final float BOSS_HEALTH = 150.0F;

    private enum State { OUT, IN_BLOCK, IN_MOB, RETURNING }

    private State state = State.OUT;
    private Vec3 direction = new Vec3(0, 0, 1);
    private double traveled;
    private Vec3 velocity = Vec3.ZERO;
    private int stuckTicks;
    private LivingEntity pinned;
    private Vec3 pinPos;
    private AbyssVortexEntity vortex;
    private ItemStack weapon = ItemStack.EMPTY; // bản sao lúc ném, để đọc phù phép

    void setWeapon(ItemStack stack) {
        weapon = stack.copy();
    }

    public HarpoonEntity(EntityType<? extends HarpoonEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public HarpoonEntity(Level level, LivingEntity owner) {
        this(ModEntities.ABYSSALITE_HARPOON.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.2, owner.getZ());
        face(owner.getLookAngle());
        velocity = direction.scale(SPEED);
    }

    @Override
    protected void defineSynchedData() {}

    public boolean isFlying() {
        return state == State.OUT;
    }

    public boolean isStuck() {
        return state == State.IN_BLOCK || state == State.IN_MOB;
    }

    /** Chỗ người dùng đáp xuống: lùi một chút khỏi điểm cắm. */
    Vec3 pullBackOffset() {
        return direction.multiply(1, 0, 1).normalize().scale(state == State.IN_MOB ? -1.5 : -0.8)
                .add(0, direction.y < -0.5 ? 0.3 : -0.2, 0);
    }

    void shortenVortex() {
        if (vortex != null) vortex.shorten(30);
    }

    private void face(Vec3 dir) {
        direction = dir.normalize();
        setYRot((float) Math.toDegrees(Math.atan2(direction.x, direction.z)));
        setXRot((float) Math.toDegrees(Math.asin(direction.y)));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (!(getOwner() instanceof ServerPlayer owner) || !owner.isAlive()
                || owner.level() != level() || tickCount > 600) {
            discard();
            return;
        }
        if (!owner.getMainHandItem().is(ModItems.ABYSSALITE_HARPOON.get())) startReturn();

        switch (state) {
            case OUT -> tickOut(owner);
            case IN_BLOCK -> { if (++stuckTicks > VORTEX_TICKS) startReturn(); }
            case IN_MOB -> tickPinned();
            case RETURNING -> tickReturn(owner);
        }
    }

    private void tickOut(ServerPlayer owner) {
        // Trọng lực kiểu trident nhưng nhẹ hơn; dưới nước bay nhanh hơn 25%
        Vec3 move = velocity.scale(isInWater() ? WATER_BONUS : 1.0);
        double speed = move.length();
        face(move);
        int steps = Math.max(1, (int) Math.ceil(speed / 0.2));
        Vec3 step = move.scale(1.0 / steps);
        Vec3 point = position();

        for (int i = 0; i < steps; i++) {
            Vec3 next = point.add(step);
            LivingEntity target = mobAt(owner, next);
            if (target != null) {
                hitMob(owner, target, next);
                return;
            }
            if (solidAt(next)) {
                hitBlock(owner, point);
                return;
            }
            point = next;
        }

        setPos(point.x, point.y, point.z);
        velocity = velocity.scale(DRAG).add(0, -GRAVITY, 0);
        traveled += speed;
        if (traveled >= MAX_RANGE || getY() < level().getMinBuildHeight()) startReturn();
    }

    private LivingEntity mobAt(ServerPlayer owner, Vec3 point) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(0.3),
                e -> e != owner && e.isAlive() && !e.isSpectator()
                        && !(e instanceof ArmorStand) && !e.isAlliedTo(owner))
                .stream().findFirst().orElse(null);
    }

    /** Xuyên qua lá, kính, hàng rào, cỏ...; chỉ cắm vào block đặc. */
    private boolean solidAt(Vec3 point) {
        BlockPos pos = BlockPos.containing(point);
        BlockState block = level().getBlockState(pos);
        if (block.is(BlockTags.LEAVES) || block.is(BlockTags.FENCES) || block.is(Tags.Blocks.GLASS)
                || block.is(Tags.Blocks.GLASS_PANES)) return false;
        VoxelShape shape = block.getCollisionShape(level(), pos);
        return !shape.isEmpty() && shape.bounds().move(pos).contains(point);
    }

    private void hitMob(ServerPlayer owner, LivingEntity target, Vec3 at) {
        setPos(at.x, at.y, at.z);
        target.invulnerableTime = 0;
        // Đâm xuyên (Impaling) cộng sát thương như đinh ba
        float damage = THROW_DAMAGE + EnchantmentHelper.getDamageBonus(weapon, target.getMobType());
        target.hurt(damageSources().thrown(this, owner), damage);
        channel(owner, target.blockPosition());
        level().playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 0.8F);
        if (!target.isAlive() || target.getMaxHealth() >= BOSS_HEALTH) {
            startReturn(); // boss không bị ghim
            return;
        }
        state = State.IN_MOB;
        pinned = target;
        pinPos = target.position();
        stuckTicks = 0;
    }

    private void tickPinned() {
        if (pinned == null || !pinned.isAlive() || pinned.level() != level() || ++stuckTicks > PIN_TICKS) {
            startReturn();
            return;
        }
        pinned.teleportTo(pinPos.x, pinPos.y, pinPos.z);
        pinned.setDeltaMovement(Vec3.ZERO);
        pinned.fallDistance = 0;
        pinned.hurtMarked = true;
        if (pinned instanceof Mob mob) mob.getNavigation().stop();
        setPos(pinPos.x, pinPos.y + pinned.getBbHeight() * 0.5, pinPos.z);
    }

    private void hitBlock(ServerPlayer owner, Vec3 at) {
        setPos(at.x, at.y, at.z);
        state = State.IN_BLOCK;
        stuckTicks = 0;
        level().playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1.0F, 0.6F);
        if (level().getBlockState(BlockPos.containing(at.add(direction.scale(0.2)))).is(Blocks.LIGHTNING_ROD)) {
            channel(owner, BlockPos.containing(at.add(direction.scale(0.2))));
        }
        vortex = new AbyssVortexEntity(level(), owner, at.subtract(direction.scale(0.5)), VORTEX_TICKS, false);
        level().addFreshEntity(vortex);
    }

    /** Dẫn sét (Channeling): khi có giông và mục tiêu thấy trời. */
    private void channel(ServerPlayer owner, BlockPos pos) {
        if (!EnchantmentHelper.hasChanneling(weapon) || !level().isThundering()
                || !level().canSeeSky(pos.above())) return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level());
        if (bolt == null) return;
        bolt.moveTo(Vec3.atBottomCenterOf(pos));
        bolt.setCause(owner);
        level().addFreshEntity(bolt);
        level().playSound(null, pos, SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 5.0F, 1.0F);
    }

    private void startReturn() {
        if (state == State.RETURNING) return;
        state = State.RETURNING;
        pinned = null;
        if (vortex != null) vortex.shorten(10);
    }

    private void tickReturn(ServerPlayer owner) {
        Vec3 target = owner.position().add(0, owner.getBbHeight() * 0.6, 0);
        Vec3 toOwner = target.subtract(position());
        // Trung thành (Loyalty): thu về nhanh hơn
        double speed = (RETURN_SPEED + 0.5 * EnchantmentHelper.getLoyalty(weapon))
                * (isInWater() ? WATER_BONUS : 1.0);
        if (toOwner.length() <= speed) {
            discard();
            HarpoonAbilities.onReturned(owner);
            return;
        }
        Vec3 next = position().add(toOwner.normalize().scale(speed));
        face(toOwner.scale(-1)); // mũi vẫn hướng ra ngoài
        setPos(next.x, next.y, next.z);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }
}
