package com.orexpansion.forge;

import com.orexpansion.registry.ModForge;
import com.orexpansion.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

public class ForgeTableBlockEntity extends BlockEntity {

    public static final int TEMPLATE = 0, INGOT = 1, OUTPUT = 2, HAMMER = 3, RELIC = 4;
    public static final int HITS_NEEDED = 5;
    public static final int MAX_RETRIES = 2;
    /** Thất bại hẳn thì mất template (ingot giữ lại). Đặt false nếu không muốn mất gì. */
    private static final boolean LOSE_TEMPLATES_ON_FAIL = true;

    /** Bề rộng vùng trúng (trên thang 0..100) theo bậc 1..5. */
    public static final int[] ZONE_WIDTH = {24, 20, 16, 13, 10};
    /** Thời gian con trỏ chạy hết thanh một lượt (ms) theo bậc 1..5. */
    public static final int[] SWEEP_MS = {1500, 1300, 1100, 950, 800};

    public final ItemStackHandler items = new ItemStackHandler(5) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == RELIC) return stack.is(ModItems.RUSTED_EXCALIBUR.get());
            if (slot == HAMMER) return stack.is(ModItems.FERRUMITE_MAUL.get());
            if (slot == INGOT) return Alloys.weapon(Alloys.byIngot(stack)) != null;
            return slot != OUTPUT && Alloys.isTemplate(stack);
        }

        @Override
        public int getSlotLimit(int slot) { return slot == INGOT ? 64 : 1; }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            sync();
        }
    };

    private boolean active;
    private int hits, misses, zone = 50;

    /** Người đang đập (không lưu: thoát game thì tiến độ vẫn còn, bấm Tiếp tục để đập tiếp). */
    private java.util.UUID smith;

    public ForgeTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModForge.FORGE_TABLE_BE.get(), pos, state);
    }

    public boolean isActive() { return active; }

    public boolean hasMissed() { return misses > 0; }

    public boolean canStart() {
        return !active && items.getStackInSlot(OUTPUT).isEmpty()
                && !items.getStackInSlot(TEMPLATE).isEmpty()
                && templateMatches() && hasRelic();
    }

    /** Đủ di vật cho thỏi đang đặt. */
    public boolean hasRelic() {
        Item relic = Alloys.relic(Alloys.byIngot(items.getStackInSlot(INGOT)));
        return relic == null || items.getStackInSlot(RELIC).is(relic);
    }

    /** Khuôn trên bàn đúng loại cho thỏi đang đặt. */
    public boolean templateMatches() {
        Alloys.Alloy alloy = Alloys.byIngot(items.getStackInSlot(INGOT));
        return Alloys.weapon(alloy) != null && items.getStackInSlot(TEMPLATE).is(Alloys.template(alloy));
    }

    public java.util.UUID smith() { return smith; }

    public void setSmith(java.util.UUID id) { smith = id; }

    public int hits() { return hits; }

    public int misses() { return misses; }

    public int zone() { return zone; }

    public void start() {
        if (level == null || !canStart()) return;
        active = true;
        hits = 0;
        misses = 0;
        moveZone(Alloys.byIngot(items.getStackInSlot(INGOT)).tier());
        setChanged();
        sync();
    }

    /** position: vị trí con trỏ 0..100 do client gửi lên khi người chơi đập. */
    public boolean strike(ServerPlayer player, int position) {
        if (level == null || !active) return false;
        Alloys.Alloy alloy = Alloys.byIngot(items.getStackInSlot(INGOT));
        Item weapon = Alloys.weapon(alloy);
        if (weapon == null || !templateMatches() || !hasRelic()) {
            active = false;
            setChanged();
            sync();
            return false;
        }
        boolean hit = Math.abs(position - zone) * 2 <= ZONE_WIDTH[alloy.tier() - 1];
        if (hit) {
            hits++;
            play(SoundEvents.ANVIL_USE, 0.7F, 1.0F + hits * 0.08F);
            sparks(12);
        } else {
            misses++;
            play(SoundEvents.ANVIL_LAND, 0.4F, 0.6F);
        }

        boolean forged = hits >= HITS_NEEDED;
        if (forged) {
            items.extractItem(TEMPLATE, 1, false);
            items.extractItem(INGOT, 1, false);
            if (Alloys.relic(alloy) != null) items.extractItem(RELIC, 1, false);
            active = false;
            hits = 0;
            popOut(player, new ItemStack(weapon));
            play(SoundEvents.PLAYER_LEVELUP, 0.8F, 1.0F);
            sparks(40);
        } else if (misses > MAX_RETRIES) {
            if (LOSE_TEMPLATES_ON_FAIL) {
                items.extractItem(TEMPLATE, 1, false);
            }
            active = false;
            play(SoundEvents.ITEM_BREAK, 1.0F, 0.8F);
        } else if (hit) {
            moveZone(alloy.tier());
        }
        setChanged();
        sync();
        return forged;
    }

    /** Rèn xong: vũ khí tự nảy lên khỏi bàn, hơi bay về phía người chơi. */
    private void popOut(ServerPlayer player, ItemStack result) {
        result.onCraftedBy(level, player, 1);
        var front = getBlockState().getValue(ForgeTableBlock.FACING);
        ItemEntity drop = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.05,
                worldPosition.getZ() + 0.5, result, front.getStepX() * 0.08, 0.35, front.getStepZ() * 0.08);
        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
    }

    /** Gửi đồ trong bàn xuống client để vẽ lên mặt bàn. */
    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void moveZone(int tier) {
        int half = ZONE_WIDTH[tier - 1] / 2;
        zone = half + level.random.nextInt(101 - half * 2);
    }

    private void play(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    private void sparks(int count) {
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LAVA, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5, count / 4, 0.2, 0.0, 0.2, 0.0);
        }
    }

    /** Chừa chỗ phía trên bàn để dòng chữ nổi không bị cắt. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 1, 0);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putBoolean("Active", active);
        tag.putInt("Hits", hits);
        tag.putInt("Misses", misses);
        tag.putInt("Zone", zone);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        if (items.getSlots() < 5) {
            // Bàn đặt từ bản cũ: giữ đồ, thêm ô mới
            java.util.List<ItemStack> old = new java.util.ArrayList<>();
            for (int i = 0; i < items.getSlots(); i++) old.add(items.getStackInSlot(i));
            items.setSize(5);
            for (int i = 0; i < old.size(); i++) items.setStackInSlot(i, old.get(i));
        }
        active = tag.getBoolean("Active");
        hits = tag.getInt("Hits");
        misses = tag.getInt("Misses");
        zone = tag.getInt("Zone");
    }
}
