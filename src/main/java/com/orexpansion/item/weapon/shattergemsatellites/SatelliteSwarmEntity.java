
package com.orexpansion.item.weapon.shattergemsatellites;

import com.orexpansion.util.WeaponMessage;
import com.orexpansion.registry.ModSounds;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;

import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraftforge.network.NetworkHooks;

public class SatelliteSwarmEntity extends Entity {

    // ---- Cân bằng ----
    public static final int CRYSTALS_PER_SATELLITE = 4;
    public static final int MAX_SATELLITES = 4;

    private static final int LIFETIME = 30 * 20;
    private static final int COOLDOWN = 20 * 30;
    private static final int FIRE_DELAY = 60;
    private static final int TOGGLE_DELAY = 10;

    public static final int FADE_TICKS = 20;

    private static final double AIM_RANGE = 32.0;

    // ---- Entity Data ----
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(
                    SatelliteSwarmEntity.class,
                    EntityDataSerializers.INT
            );

    private static final EntityDataAccessor<Integer> SATELLITES =
            SynchedEntityData.defineId(
                    SatelliteSwarmEntity.class,
                    EntityDataSerializers.INT
            );

    private static final EntityDataAccessor<Boolean> DEFENSE =
            SynchedEntityData.defineId(
                    SatelliteSwarmEntity.class,
                    EntityDataSerializers.BOOLEAN
            );

    private static final EntityDataAccessor<Boolean> FADING =
            SynchedEntityData.defineId(
                    SatelliteSwarmEntity.class,
                    EntityDataSerializers.BOOLEAN
            );

    private static final EntityDataAccessor<Float> SHIELD =
            SynchedEntityData.defineId(
                    SatelliteSwarmEntity.class,
                    EntityDataSerializers.FLOAT
            );

    // ---- Variables ----
    private UUID ownerUuid;

    private int age;
    private int fadeAge;
    private int nextShot;
    private int nextToggle;

    private float form;
    private float formO;

    // ---- Item Consumption ----

    // Số lượng item cần tiêu thụ khi hết lifetime.
    private int itemsToConsume;

    // Ngăn chặn tiêu thụ item nhiều lần.
    private boolean itemsConsumed;

    // Chỉ tiêu thụ item khi kết thúc do hết lifetime.
    private boolean consumeOnFade;

    public SatelliteSwarmEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    // ---- Tạo / tìm ----

    public static SatelliteSwarmEntity find(Player player) {
        List<SatelliteSwarmEntity> found =
                player.level().getEntitiesOfClass(
                        SatelliteSwarmEntity.class,
                        player.getBoundingBox().inflate(16),
                        e -> e.getOwnerId() == player.getId() && !e.isRemoved()
                );

        return found.isEmpty() ? null : found.get(0);
    }

    public static void summon(Player player, int stackSize) {

        SatelliteSwarmEntity swarm =
                ModEntities.SATELLITE_SWARM.get().create(player.level());

        if (swarm == null) return;

        int n = Math.max(1, Math.min(MAX_SATELLITES, stackSize));

        swarm.ownerUuid = player.getUUID();

        swarm.entityData.set(OWNER_ID, player.getId());
        swarm.entityData.set(SATELLITES, n);
        swarm.entityData.set(SHIELD, maxShield(n));

        // Lưu số lượng item cần tiêu thụ.
        swarm.itemsToConsume = n;

        swarm.nextShot = 10;

        swarm.setPos(
                player.getX(),
                player.getY(),
                player.getZ()
        );

        player.level().addFreshEntity(swarm);

        swarm.sound(
                ModSounds.SATELLITE_CHIME.get(),
                1.0F,
                1.2F
        );
    }

    public int satellites() {
        return entityData.get(SATELLITES);
    }

    public int crystals() {
        return satellites() * CRYSTALS_PER_SATELLITE;
    }

    public float damage() {
        return 1.5F;
    }

    public static float maxShield(int n) {
        return 10.0F + (n - 1) * 10.0F / 3.0F;
    }

    public float shield() {
        return entityData.get(SHIELD);
    }

    public int getOwnerId() {
        return entityData.get(OWNER_ID);
    }

    public boolean isDefense() {
        return entityData.get(DEFENSE);
    }

    public boolean isFading() {
        return entityData.get(FADING);
    }

    public Player owner() {
        return level().getEntity(getOwnerId()) instanceof Player p
                ? p
                : null;
    }

    public boolean isShielding() {
        Player p = owner();

        return p != null
                && isDefense()
                && !isFading()
                && p.isUsingItem()
                && p.getUseItem().getItem() instanceof ShattergemSatellitesItem;
    }

    public float fade(float partialTick) {
        return isFading()
                ? Math.max(
                        0.0F,
                        1.0F - (fadeAge + partialTick) / FADE_TICKS
                )
                : 1.0F;
    }

    public Vec3 orbit(int i, float time) {

        int ring = i / 8;

        int inRing = Math.min(
                8,
                crystals() - ring * 8
        );

        double angle =
                Math.PI * 2 * (i % 8) / inRing
                        + time * (ring == 0 ? 0.02 : -0.015);

        double radius = 1.3 + ring * 0.45;

        double y =
                1.0
                        + ring * 0.55
                        + Math.sin(time * 0.05 + i) * 0.08;

        return new Vec3(
                Math.cos(angle) * radius,
                y,
                Math.sin(angle) * radius
        );
    }

    public float form(float partialTick) {
        return Mth.lerp(partialTick, formO, form);
    }

    // ---- Toggle Mode ----

    public void toggleMode(Player player) {

        if (tickCount < nextToggle) return;

        nextToggle = tickCount + TOGGLE_DELAY;
        nextShot = tickCount + TOGGLE_DELAY;

        entityData.set(DEFENSE, !isDefense());

        WeaponMessage.show(player, "shattergem_satellites", Component.translatable(
                        isDefense()
                                ? "message.orexpansion.satellites.defense"
                                : "message.orexpansion.satellites.attack"
                ));

        sound(
                ModSounds.SATELLITE_CHIME.get(),
                1.0F,
                isDefense() ? 0.7F : 1.5F
        );
    }

    // ---- Attack ----

    public void fire(Player player) {

        if (tickCount < nextShot) return;

        nextShot = tickCount + FIRE_DELAY;

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        Vec3 end = eye.add(look.scale(AIM_RANGE));

        HitResult block = level().clip(
                new ClipContext(
                        eye,
                        end,
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        player
                )
        );

        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                level(),
                player,
                eye,
                end,
                player.getBoundingBox()
                        .expandTowards(end.subtract(eye))
                        .inflate(1.0),
                e -> canTarget(player, e)
        );

        LivingEntity target =
                hit != null && hit.getEntity() instanceof LivingEntity l
                        ? l
                        : null;

        Vec3 aim = target != null
                ? target.getBoundingBox().getCenter()
                : end;

        for (int i = 0; i < crystals(); i++) {

            Vec3 from = player.position().add(
                    orbit(i, tickCount)
            );

            level().addFreshEntity(
                    new SatelliteBoltEntity(
                            level(),
                            player,
                            from,
                            aim,
                            damage()
                    )
            );
        }

        sound(
                ModSounds.SATELLITE_HIT.get(),
                1.0F,
                1.6F
        );
    }

    public static boolean canTarget(Player owner, Entity e) {

        if (!(e instanceof LivingEntity l)
                || !l.isAlive()
                || e == owner
                || e.isSpectator()
                || e instanceof ArmorStand
                || e.isAlliedTo(owner)
                || com.orexpansion.util.Allies.sameSide(owner, e)) {
            return false;
        }

        if (e instanceof OwnableEntity pet
                && owner.getUUID().equals(pet.getOwnerUUID())) {
            return false;
        }

        return !(e instanceof Player p) || owner.canHarmPlayer(p);
    }

    // ---- Defense / Shield ----

    public float absorb(float amount) {

        if (isFading() || !isDefense() || shield() <= 0.0F) {
            return amount;
        }

        float left = shield() - amount;

        entityData.set(
                SHIELD,
                Math.max(0.0F, left)
        );

        sound(
                ModSounds.SATELLITE_BLOCK.get(),
                0.8F,
                1.3F
        );

        if (left <= 0.0F) {

            sound(
                    ModSounds.SATELLITE_BREAK.get(),
                    1.0F,
                    0.8F
            );

            Player p = owner();

            if (p != null) {
                p.stopUsingItem();
            }

            entityData.set(DEFENSE, false);
        }

        return Math.max(0.0F, -left);
    }

    // ---- End / Cooldown ----

    private void end(boolean consumeItems) {

        if (isFading()) return;

        // Ghi nhận lý do kết thúc.
        consumeOnFade = consumeItems;

        entityData.set(FADING, true);

        applyCooldown();
    }

    private void applyCooldown() {

        if (ownerUuid == null || level().getServer() == null) {
            return;
        }

        ServerPlayer p = level().getServer()
                .getPlayerList()
                .getPlayer(ownerUuid);

        if (p != null) {
            p.getCooldowns().addCooldown(
                    ModItems.SHATTERGEM_SATELLITES.get(),
                    COOLDOWN
            );
        }
    }

    // ---- Consume Items ----

    private void consumeItems() {

        if (itemsConsumed || !consumeOnFade) {
            return;
        }

        if (ownerUuid == null || level().getServer() == null) {
            return;
        }

        ServerPlayer player = level().getServer()
                .getPlayerList()
                .getPlayer(ownerUuid);

        if (player == null) {
            return;
        }

        Item item = ModItems.SHATTERGEM_SATELLITES.get();

        // Tính cả item đang được cầm trên con trỏ chuột.
        ItemStack carried = player.containerMenu.getCarried();

        int available = player.getInventory().countItem(item);

        if (carried.is(item)) {
            available += carried.getCount();
        }

        // Không tiêu thụ một phần nếu số lượng không đủ.
        if (available < itemsToConsume) {
            return;
        }

        int remaining = itemsToConsume;

        // Xóa item trong toàn bộ inventory.
        for (int i = 0;
                i < player.getInventory().getContainerSize();
                i++) {

            ItemStack stack = player.getInventory().getItem(i);

            if (!stack.is(item)) {
                continue;
            }

            int remove = Math.min(
                    stack.getCount(),
                    remaining
            );

            stack.shrink(remove);
            remaining -= remove;

            if (remaining <= 0) {
                break;
            }
        }

        // Nếu vẫn còn thiếu, xóa từ stack đang cầm trên con trỏ.
        if (remaining > 0 && carried.is(item)) {

            int remove = Math.min(
                    carried.getCount(),
                    remaining
            );

            carried.shrink(remove);
            remaining -= remove;
        }

        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();

        itemsConsumed = remaining <= 0;
    }

    private void sound(
            SoundEvent sound,
            float volume,
            float pitch) {

        level().playSound(
                null,
                getX(),
                getY() + 1,
                getZ(),
                sound,
                SoundSource.PLAYERS,
                volume,
                pitch
        );
    }

    // ---- Tick ----

    @Override
    public void tick() {

        super.tick();

        Player player = owner();

        if (player != null) {
            setPos(
                    player.getX(),
                    player.getY(),
                    player.getZ()
            );
        }

        // ---- Fading ----
        if (isFading()) {

            formO = form;

            if (++fadeAge >= FADE_TICKS
                    && !level().isClientSide) {

                // Chỉ tiêu thụ item sau khi fading hoàn tất.
                consumeItems();

                discard();
            }

            return;
        }

        // ---- Client ----
        if (level().isClientSide) {

            formO = form;

            form = Mth.clamp(
                    form + (isShielding() ? 0.2F : -0.2F),
                    0.0F,
                    1.0F
            );

            return;
        }

        // ---- Server ----
        if (player == null || !player.isAlive()) {
            discard();
            return;
        }

        // Kiểm tra số lượng item hiện có.
        Item item = ModItems.SHATTERGEM_SATELLITES.get();

        int held = player.getInventory().countItem(item);

        if (player.containerMenu.getCarried().is(item)) {
            held += player.containerMenu.getCarried().getCount();
        }

        // Hết lifetime: tiêu thụ item sau fading.
        if (++age >= LIFETIME) {
            end(true);
            return;
        }

        // Không đủ item: kết thúc nhưng không tiêu thụ thêm.
        if (held < satellites()) {
            end(false);
        }
    }

    // ---- Removal ----

    @Override
    public void onRemovedFromWorld() {

        if (!level().isClientSide && !isFading()) {
            applyCooldown();
        }

        super.onRemovedFromWorld();
    }

    // ---- Entity Overrides ----

    @Override
    public void lerpTo(
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            int steps,
            boolean teleport) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData() {

        entityData.define(OWNER_ID, -1);
        entityData.define(SATELLITES, 1);
        entityData.define(DEFENSE, false);
        entityData.define(FADING, false);
        entityData.define(SHIELD, 10.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
