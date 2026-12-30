package com.orexpansion.item.weapon.mithrilblades;

import com.orexpansion.OrExpansion;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID)
public class MithrilBladesEvents {

    // Ghi nhớ mục tiêu: kẻ đang đánh chủ, hoặc kẻ vừa bị chủ đánh (cái mới nhất được ưu tiên).
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        // Đòn do chính lưỡi kiếm gây ra thì không đổi mục tiêu.
        if (event.getSource().getDirectEntity() instanceof MithrilBladeEntity) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;

        if (victim instanceof ServerPlayer owner) mark(owner, attacker);
        if (attacker instanceof ServerPlayer owner) mark(owner, victim);
    }

    private static void mark(ServerPlayer owner, LivingEntity target) {
        if (owner.isAlliedTo(target) || com.orexpansion.util.Allies.sameSide(owner, target)) return;
        if (target instanceof TamableAnimal pet && pet.isOwnedBy(owner)) return;
        if (target instanceof Player other && !owner.canHarmPlayer(other)) return;
        owner.getPersistentData().putUUID(MithrilBladeEntity.TARGET_TAG, target.getUUID());
    }

    // Tên / đạn của chủ bay xuyên qua kiếm của mình.
    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof MithrilBladeEntity blade
                && blade.isOwnedBy(event.getProjectile().getOwner())) {
            event.setCanceled(true);
        }
    }
}
