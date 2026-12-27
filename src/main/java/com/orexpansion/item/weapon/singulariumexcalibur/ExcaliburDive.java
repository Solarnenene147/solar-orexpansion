package com.orexpansion.item.weapon.singulariumexcalibur;

import com.orexpansion.OrExpansion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client: chuyển động lao xuống, lái được bằng WASD. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public final class ExcaliburDive {

    private static int ticks;

    static void start() {
        ticks = ExcaliburAbilities.DIVE_MAX;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.phase != TickEvent.Phase.START || ticks <= 0) return;
        if (player == null || player.isInWater() || (player.onGround() && ticks < ExcaliburAbilities.DIVE_MAX - 2)) {
            ticks = 0;
            return;
        }
        ticks--;
        float yaw = player.getYRot() * ((float) Math.PI / 180.0F);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 left = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 wish = forward.scale(player.input.forwardImpulse).add(left.scale(player.input.leftImpulse));
        if (wish.lengthSqr() < 0.01) wish = forward.scale(0.4);
        else wish = wish.normalize();
        player.setDeltaMovement(wish.x * 1.1, -1.6, wish.z * 1.1);
    }

    private ExcaliburDive() {}
}
