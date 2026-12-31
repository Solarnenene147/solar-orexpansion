package com.orexpansion.enchant.table;

import com.orexpansion.enchant.ModEnchantments;
import com.orexpansion.registry.ModForge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.Map;
import java.util.UUID;

/** Đặt vũ khí + sách, rồi chơi minigame nhớ thứ tự rune. Toàn bộ chạy phía server. */
public class RuneTableBlockEntity extends BlockEntity {

    /** Vị trí 6 rune trên mặt bàn (pixel, theo hướng mặc định của model). */
    private static final double[][] RUNES = {
            {14, 8},
            {13, 13},
            {8, 13},
            {2, 8},
            {3, 3},
            {8, 2.5}
    };
    private static final int[] COLORS = {
            0x46E1F0,
            0xF550B9,
            0xD7EBF0,
            0x73EB50,
            0xFAB437,
            0xEB78F0
    };
    private static final float[] PITCH = {0.63F, 0.75F, 0.89F, 1.0F, 1.26F, 1.5F};
    private static final int MAX_MISTAKES = 1;
    private static final int INPUT_TIMEOUT = 300;

    private ItemStack weapon = ItemStack.EMPTY;
    private ItemStack book = ItemStack.EMPTY;

    // Trạng thái ván chơi: không lưu, thoát game thì ván huỷ nhưng đồ vẫn nằm trên bàn.
    private UUID playerId;
    private int[] sequence;
    private int step, timer, interval, mistakes;
    private boolean showing;

    public RuneTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModForge.RUNE_TABLE_BE.get(), pos, state);
    }

    public ItemStack weapon() { return weapon; }

    public ItemStack book() { return book; }

    private static ModEnchantments.Def def(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals("orexpansion") ? ModEnchantments.DEFS.get(id.getPath()) : null;
    }

    public boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof EnchantedBookItem || def(stack) != null;
    }

    public void interact(Player player, BlockHitResult hit) {
        ItemStack held = player.getMainHandItem();
        if (sequence != null && !player.getUUID().equals(playerId)) {
            message(player, "busy", ChatFormatting.RED);
            return;
        }
        if (!held.isEmpty()) {
            if (sequence != null) return;
            boolean isBook = held.getItem() instanceof EnchantedBookItem;
            if (!(isBook ? book : weapon).isEmpty()) return;
            ItemStack one = held.copyWithCount(1);
            if (isBook) book = one; else weapon = one;
            if (!player.getAbilities().instabuild) held.shrink(1);
            play(SoundEvents.BOOK_PAGE_TURN, 1.0F);
            sync();
        } else if (player.isShiftKeyDown()) {
            if (sequence != null) stop();
            takeBack(player);
        } else if (sequence != null) {
            input(player, hit);
        } else if (!weapon.isEmpty() && !book.isEmpty()) {
            start(player);
        } else {
            takeBack(player);
        }
    }

    private void takeBack(Player player) {
        ItemStack out;
        if (!book.isEmpty()) {
            out = book;
            book = ItemStack.EMPTY;
        } else {
            out = weapon;
            weapon = ItemStack.EMPTY;
        }
        if (out.isEmpty()) return;
        if (!player.addItem(out)) player.drop(out, false);
        sync();
    }

    /** Phù phép từ sách mà vũ khí nhận được và làm nó mạnh hơn. */
    private Map<Enchantment, Integer> merged() {
        Map<Enchantment, Integer> result = EnchantmentHelper.getEnchantments(weapon);
        boolean changed = false;
        for (var entry : EnchantmentHelper.getEnchantments(book).entrySet()) {
            Enchantment e = entry.getKey();
            if (!e.canEnchant(weapon)) continue;
            if (result.keySet().stream().anyMatch(o -> o != e && !o.isCompatibleWith(e))) continue;
            int old = result.getOrDefault(e, 0);
            if (entry.getValue() > old) {
                result.put(e, entry.getValue());
                changed = true;
            }
        }
        return changed ? result : null;
    }

    private void start(Player player) {
        if (merged() == null) {
            boolean has = EnchantmentHelper.getEnchantments(book).entrySet().stream().allMatch(
                    e -> EnchantmentHelper.getEnchantments(weapon).getOrDefault(e.getKey(), 0) >= e.getValue());
            message(player, has ? "already" : "incompatible", ChatFormatting.RED);
            return;
        }
        int tier = def(weapon).tier();
        int cost = 3 + tier * 2;
        if (!player.getAbilities().instabuild) {
            if (player.experienceLevel < cost) {
                player.displayClientMessage(Component.translatable("gui.orexpansion.rune.need_xp", cost)
                        .withStyle(ChatFormatting.RED), true);
                return;
            }
            player.giveExperienceLevels(-cost);
        }
        playerId = player.getUUID();
        sequence = new int[3 + tier];
        for (int i = 0; i < sequence.length; i++) sequence[i] = level.random.nextInt(RUNES.length);
        interval = 16 - tier * 2;
        mistakes = 0;
        replay(player);
    }

    private void replay(Player player) {
        showing = true;
        step = 0;
        timer = 20;
        message(player, "watch", ChatFormatting.AQUA);
    }

    public void serverTick() {
        if (sequence == null) return;
        Player player = level.getPlayerByUUID(playerId);
        if (player == null || !player.isAlive()
                || player.distanceToSqr(Vec3.atCenterOf(worldPosition)) > 36) {
            fail(player);
            return;
        }
        if (--timer > 0) return;
        if (!showing) {
            fail(player);
        } else if (step < sequence.length) {
            flash(sequence[step++]);
            timer = interval;
        } else {
            showing = false;
            step = 0;
            timer = INPUT_TIMEOUT;
            progress(player);
        }
    }

    private void input(Player player, BlockHitResult hit) {
        if (showing || hit.getDirection() != Direction.UP) return;
        Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(worldPosition)).scale(16);
        int rune = -1;
        double best = 9; // bán kính 3 pixel
        for (int i = 0; i < RUNES.length; i++) {
            Vec3 at = rotate(RUNES[i][0], RUNES[i][1]);
            double d = (at.x - local.x) * (at.x - local.x) + (at.z - local.z) * (at.z - local.z);
            if (d < best) {
                best = d;
                rune = i;
            }
        }
        if (rune < 0) return;
        flash(rune);
        if (rune != sequence[step]) {
            if (++mistakes > MAX_MISTAKES) {
                fail(player);
            } else {
                play(SoundEvents.ANVIL_LAND, 0.6F);
                replay(player);
            }
        } else if (++step == sequence.length) {
            succeed(player);
        } else {
            timer = INPUT_TIMEOUT;
            progress(player);
        }
    }

    private void succeed(Player player) {
        Map<Enchantment, Integer> result = merged();
        stop();
        if (result == null) return;
        EnchantmentHelper.setEnchantments(result, weapon);
        book = ItemStack.EMPTY;
        play(SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F);
        play(SoundEvents.PLAYER_LEVELUP, 1.0F);
        ((ServerLevel) level).sendParticles(ParticleTypes.ENCHANT, worldPosition.getX() + 0.5,
                worldPosition.getY() + 1.6, worldPosition.getZ() + 0.5, 80, 0.3, 0.3, 0.3, 0.5);
        message(player, "success", ChatFormatting.GREEN);
        takeBack(player);
    }

    /** Thất bại: mất XP đã trả, vũ khí và sách vẫn còn. */
    private void fail(Player player) {
        stop();
        play(SoundEvents.ITEM_BREAK, 0.8F);
        if (player != null) message(player, "fail", ChatFormatting.RED);
    }

    private void stop() {
        sequence = null;
        playerId = null;
    }

    private void progress(Player player) {
        player.displayClientMessage(Component.translatable("gui.orexpansion.rune.turn", step, sequence.length)
                .withStyle(ChatFormatting.GOLD), true);
    }

    private static void message(Player player, String key, ChatFormatting color) {
        player.displayClientMessage(Component.translatable("gui.orexpansion.rune." + key).withStyle(color), true);
    }

    /** Toạ độ model sang toạ độ trong khối, theo hướng bàn. */
    private Vec3 rotate(double x, double z) {
        return switch (getBlockState().getValue(HorizontalDirectionalBlock.FACING)) {
            case EAST -> new Vec3(16 - z, 0, x);
            case SOUTH -> new Vec3(16 - x, 0, 16 - z);
            case WEST -> new Vec3(z, 0, 16 - x);
            default -> new Vec3(x, 0, z);
        };
    }

    private void flash(int rune) {
        Vec3 at = rotate(RUNES[rune][0], RUNES[rune][1]).scale(1 / 16.0).add(Vec3.atLowerCornerOf(worldPosition));
        int c = COLORS[rune];
        var dust = new DustParticleOptions(
                new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.3F);
        ((ServerLevel) level).sendParticles(dust, at.x, at.y + 1.1, at.z, 25, 0.04, 0.2, 0.04, 0);
        level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS,
                1.0F, PITCH[rune]);
    }

    private void play(SoundEvent sound, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.8F, pitch);
    }

    public void dropAll() {
        for (ItemStack stack : new ItemStack[] {weapon, book}) {
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1,
                        worldPosition.getZ(), stack);
            }
        }
        weapon = book = ItemStack.EMPTY;
    }

    private void sync() {
        setChanged();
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

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Weapon", weapon.save(new CompoundTag()));
        tag.put("Book", book.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        weapon = ItemStack.of(tag.getCompound("Weapon"));
        book = ItemStack.of(tag.getCompound("Book"));
    }
}
