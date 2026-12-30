package com.orexpansion.item.weapon.azuritelantern;

import com.orexpansion.util.CooldownBypass;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import com.orexpansion.registry.ModSounds;
import com.orexpansion.OrExpansion;
import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModEntities;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class AzuriteLanternItem extends Item implements CooldownBypass {
    private static final String ACTIVE = "AzuriteLantern";
    private static final String IMMUNE = "AzuriteImmune";
    private static final int USES = 10;

    public AzuriteLanternItem(Properties properties) {
        super(properties.durability(USES));
    }

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag saved = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, saved);
        return saved;
    }

    public static UUID activeLantern(Player player) {
        return data(player).hasUUID(ACTIVE) ? data(player).getUUID(ACTIVE) : null;
    }

    public static boolean isImmune(Player owner, LivingEntity target) {
        return data(owner).getCompound(IMMUNE).getBoolean(target.getStringUUID());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (player.isShiftKeyDown() && recall((ServerPlayer) player)) return InteractionResult.CONSUME;
            BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
            AzuriteLanternEntity lantern = ModEntities.AZURITE_LANTERN.get().create(level);
            if (lantern == null) return InteractionResult.FAIL;
            lantern.setPos(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5);
            lantern.setOwner(player.getUUID());
            data(player).putUUID(ACTIVE, lantern.getUUID());
            level.addFreshEntity(lantern);
            level.playSound(null, lantern.blockPosition(), ModSounds.LANTERN_PLACE.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
            player.getCooldowns().addCooldown(this, 40);
            ctx.getItemInHand().hurtAndBreak(1, player,
                    p -> p.broadcastBreakEvent(ctx.getHand()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean recall(ServerPlayer player) {
        UUID id = activeLantern(player);
        if (id == null) return false;
        for (ServerLevel level : player.server.getAllLevels()) {
            if (level.getEntity(id) instanceof AzuriteLanternEntity lantern && !lantern.isDying()) {
                lantern.discard();
                return true;
            }
        }
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer server) recall(server);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean usableOnCooldown(Player player, ItemStack stack) {
        return player.isShiftKeyDown();
    }

    @Override
    public void useOnCooldown(ServerPlayer player, InteractionHand hand) {
        recall(player);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (!player.isShiftKeyDown() || !(event.getItemStack().getItem() instanceof AzuriteLanternItem)) return;
        if (!(event.getTarget() instanceof LivingEntity target)
                || !(target instanceof Player || target instanceof net.minecraft.world.entity.Mob)) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!(player instanceof ServerPlayer sp)) return;

        CompoundTag immune = data(sp).getCompound(IMMUNE);
        boolean on = !immune.getBoolean(target.getStringUUID());
        if (on) immune.putBoolean(target.getStringUUID(), true);
        else immune.remove(target.getStringUUID());
        data(sp).put(IMMUNE, immune);

        sp.connection.send(new ClientboundSetTitlesAnimationPacket(5, 30, 10));
        sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(
                on ? "message.orexpansion.immune_on" : "message.orexpansion.immune_off",
                target.getDisplayName())));
        sp.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.orexpansion.azurite_lantern"));
        tooltip.add(Component.translatable("tooltip.orexpansion.azurite_lantern.desc"));
        tooltip.add(Component.literal("§7Lasts 30s. " + USES + " uses."));
        tooltip.add(Component.translatable("tooltip.orexpansion.azurite_lantern.lore"));
    }
}