package com.orexpansion.item.weapon.crysteelscythe;

import com.orexpansion.util.GradientText;
import com.orexpansion.registry.ModItems;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class CrysteelScytheItem extends SwordItem {

    public CrysteelScytheItem(Properties properties) {
        // Sát thương 5 = 1 (người chơi) + 2 (bậc sắt) + 2. Tốc độ 2.2 = 4.0 - 1.8
        super(Tiers.IRON, 2, -1.8F, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target.level() instanceof ServerLevel level) {
            CrystalGrowthEntity.addStack(level, target);
            // Tốc đánh 2.2 nhanh hơn thời gian bất tử mặc định, rút ngắn để đòn không bị nuốt
            target.invulnerableTime = 18;
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.ingot("crysteel").get());
    }

    /** Chuột phải vào đá cứng: lặn xuống. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (RockDiveEntity.isDiving(player)) return InteractionResult.PASS; // để use() xử lý ngoi lên
        if (!RockDiveEntity.isHard(level, context.getClickedPos()) || !RockDiveEntity.standsOnHard(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            RockDiveEntity.start(server);
            player.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Chuột phải lần nữa: ngoi lên. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !RockDiveEntity.isDiving(player)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) RockDiveEntity.surface(player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        return GradientText.name(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String key : new String[]{"ability1", "detail1", "detail2", "ability2", "detail3", "lore"}) {
            tooltip.add(Component.translatable("tooltip.orexpansion.crysteel_scythe." + key));
        }
    }
}
