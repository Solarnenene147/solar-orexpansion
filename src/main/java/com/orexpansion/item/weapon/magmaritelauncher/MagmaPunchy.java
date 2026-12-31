package com.orexpansion.item.weapon.magmaritelauncher;

import com.orexpansion.OrExpansion;
import com.orexpansion.client.PunchyClips;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Punchy!: tự bắt chuột trái cho Huyết Trảm, và chém bằng hoạt ảnh của Punchy!. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MagmaPunchy {

    private static final String ID = OrExpansion.MOD_ID + "/magmarite_launcher";
    private static long lastFlash = -100; // bằng giá trị ban đầu của MagmaClient.flashStart

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded("punchy")) return;
        event.enqueueWork(() -> {
            MinecraftForge.EVENT_BUS.addListener(MagmaPunchy::tick);
            MinecraftForge.EVENT_BUS.addListener(MagmaPunchy::animate);
        });
    }

    /** Server báo đã chém (flashStart đổi) thì phát đòn chém của Punchy!. Vệt chém do MagmaClient vẽ riêng. */
    private static void animate(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || lastFlash == MagmaClient.flashStart) return;
        lastFlash = MagmaClient.flashStart;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof MagmariteLauncherItem)) return;
        PunchyClips.play(ID, PunchyClips.clipFor(stack, true, "attack", "attack"), true);
    }

    /** Lấy cú bấm ở đầu tick, trước khi game (hay mod khác) xử lý nó như đòn đánh thường. */
    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || mc.getOverlay() != null
                || mc.player.isSpectator() || mc.player.isUsingItem()) return;
        ItemStack stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof MagmariteLauncherItem)
                || !MagmariteLauncherItem.bladeCharged(stack)) return;
        boolean clicked = false;
        while (mc.options.keyAttack.consumeClick()) clicked = true;
        if (!clicked) return;
        mc.player.swing(InteractionHand.MAIN_HAND);
        MagmaNetwork.slash();
    }

    private MagmaPunchy() {}
}
