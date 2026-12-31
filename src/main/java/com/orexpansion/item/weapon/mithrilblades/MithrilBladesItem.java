package com.orexpansion.item.weapon.mithrilblades;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import com.orexpansion.util.HoldUse;
import com.orexpansion.util.WeaponMessage;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModItems;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Vật triệu hồi: chuột phải gọi mọi lưỡi kiếm đã hồi xong. */
public class MithrilBladesItem extends Item {

    /**
     * NBT cho tooltip, mỗi ô một lưỡi kiếm:
     * 0 = sẵn sàng, >0 = số giây hồi còn lại, <0 = đang ở ngoài (-máu tính theo nửa), RETURNING = đang quay về.
     */
    private static final String STATUS = "Blades";
    private static final int RETURNING = -1000;
    /** Hồi chiêu lưu trên từng cây. */
    static final String CD_END = "BladeCdEnd";
    static final String CD_TOTAL = "BladeCdTotal";
    private static final String RECALL_READY = "BladeRecallReady";

    public MithrilBladesItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer owner)) return HoldUse.quiet(level, stack);
        // Shift + chuột phải: thu kiếm đang dùng (của bất kỳ vũ khí nào), máu đã lưu sẵn trên vũ khí đó.
        if (owner.isSecondaryUseActive()) {
            boolean recalled = false;
            UUID recalledId = MithrilBladesData.activeId(owner);
            for (int slot = 0; slot < MithrilBladesData.COUNT; slot++) {
                MithrilBladeEntity blade = MithrilBladesData.active(owner, slot);
                // Kiếm đã hết máu đang bay về thì để yên, nó tự vào hồi chiêu.
                if (blade == null || blade.state() == MithrilBladeEntity.RETURNING) continue;
                blade.discard();
                recalled = true;
            }
            if (recalled) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 0.8F);
                // Chỉ khoá đúng cây vừa thu, tránh thu rồi gọi lại liên tục.
                ItemStack used = MithrilBladesData.find(owner, recalledId);
                if (used != null) {
                    used.getOrCreateTag().putLong(RECALL_READY, MithrilBladesData.now(owner) + 5 * 20);
                    sync(used, owner);
                    syncCooldown(used, owner);
                }
            }
            return HoldUse.quiet(level, stack);
        }
        if (recallLeft(owner, stack) > 0) return HoldUse.quiet(level, stack);
        MithrilBladesData.splitCopies(owner, stack);
        UUID id = MithrilBladesData.id(stack);
        UUID out = MithrilBladesData.activeId(owner);
        if (out != null && !out.equals(id)) {
            WeaponMessage.show(owner, "mithril_thousands_blades", Component.translatable(
                    "message.orexpansion.mithril_thousands_blades.busy"));
            return HoldUse.quiet(level, stack);
        }
        int summoned = 0;
        for (int slot = 0; slot < MithrilBladesData.COUNT; slot++) {
            if (MithrilBladesData.active(owner, slot) != null) continue;
            if (MithrilBladesData.cooldownLeft(owner, stack, slot) > 0) continue;
            MithrilBladeEntity blade = MithrilBladeEntity.summon(owner, id, slot,
                    MithrilBladesData.savedHp(stack, slot));
            MithrilBladesData.setActive(owner, slot, blade);
            summoned++;
        }
        if (summoned > 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RETURN,
                    SoundSource.PLAYERS, 1.0F, 1.3F);
        } else {
            WeaponMessage.show(owner, "mithril_thousands_blades", Component.translatable(
                    "message.orexpansion.mithril_thousands_blades.none"));
        }
        sync(stack, owner);
        return HoldUse.quiet(level, stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (entity instanceof ServerPlayer owner && owner.tickCount % 10 == 0) {
            sync(stack, owner);
            syncCooldown(stack, owner);
        }
    }

    private static long recallLeft(ServerPlayer owner, ItemStack stack) {
        CompoundTag tag = stack.getTag();
        long left = tag == null ? 0 : tag.getLong(RECALL_READY) - MithrilBladesData.now(owner);
        return left > 0 && left <= 5 * 20 ? left : 0;
    }

    /** Chỉ hiện hồi chiêu khi cây này không còn lưỡi nào dùng được. */
    private static void syncCooldown(ItemStack stack, ServerPlayer owner) {
        UUID id = MithrilBladesData.peekId(stack);
        long wait = Long.MAX_VALUE;
        if (id != null && id.equals(MithrilBladesData.activeId(owner))) wait = 0;
        for (int i = 0; wait > 0 && i < MithrilBladesData.COUNT; i++) {
            wait = Math.min(wait, MithrilBladesData.cooldownLeft(owner, stack, i));
        }
        wait = Math.max(wait, recallLeft(owner, stack));
        CompoundTag tag = stack.getTag();
        if (wait <= 0) {
            if (tag != null) {
                tag.remove(CD_END);
                tag.remove(CD_TOTAL);
            }
            return;
        }
        long end = MithrilBladesData.now(owner) + wait;
        if (tag == null || Math.abs(tag.getLong(CD_END) - end) > 2) {
            stack.getOrCreateTag().putLong(CD_END, end);
            stack.getOrCreateTag().putInt(CD_TOTAL, (int) wait);
        }
    }

    private static void sync(ItemStack stack, ServerPlayer owner) {
        UUID id = MithrilBladesData.peekId(stack);
        int[] status = new int[MithrilBladesData.COUNT];
        for (int i = 0; i < status.length; i++) {
            MithrilBladeEntity blade = MithrilBladesData.active(owner, i);
            long left = MithrilBladesData.cooldownLeft(owner, stack, i);
            if (blade != null && blade.weaponId().equals(id)) {
                status[i] = blade.state() == MithrilBladeEntity.RETURNING
                        ? RETURNING : -(int) Math.ceil(blade.health() * 2);
            } else {
                status[i] = (int) ((left + 19) / 20);
            }
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !Arrays.equals(tag.getIntArray(STATUS), status)) {
            stack.getOrCreateTag().putIntArray(STATUS, status);
        }
    }

    // Tooltip cập nhật mỗi giây, không để vật phẩm giật lên xuống theo.
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("mithril").get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String base = "tooltip.orexpansion.mithril_thousands_blades.";
        tooltip.add(Component.translatable(base + "ability"));
        tooltip.add(Component.translatable(base + "detail1"));

        int[] status = stack.getTag() == null ? new int[0] : stack.getTag().getIntArray(STATUS);
        for (int i = 0; i < MithrilBladesData.COUNT; i++) {
            int s = i < status.length ? status[i] : 0;
            Component state;
            if (s == RETURNING) {
                state = Component.translatable(base + "returning").withStyle(ChatFormatting.GOLD);
            } else if (s < 0) {
                state = Component.translatable(base + "active", s % 2 == 0 ? String.valueOf(-s / 2) : -s / 2 + ".5", (int) MithrilBladesData.MAX_HP)
                        .withStyle(ChatFormatting.AQUA);
            } else if (s > 0) {
                state = Component.translatable(base + "cooldown", s).withStyle(ChatFormatting.RED);
            } else {
                state = Component.translatable(base + "ready").withStyle(ChatFormatting.GREEN);
            }
            tooltip.add(Component.translatable(base + "blade", i + 1, state).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(base + "lore"));
    }

    // Kiếm / lưỡi hái: không đập được khối (cả sinh tồn lẫn sáng tạo).
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return 0.0F;
    }
}
