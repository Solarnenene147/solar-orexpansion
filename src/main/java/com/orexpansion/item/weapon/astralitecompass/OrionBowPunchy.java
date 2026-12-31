package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.OrExpansion;
import com.orexpansion.client.PunchyClips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Punchy!: cung Orion dùng hoạt ảnh kéo và bắn cung của Punchy!. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class OrionBowPunchy {

    private static final String ID = OrExpansion.MOD_ID + "/orion_bow";

    // trạng thái kéo cung ở tick trước, để biết lúc nào thả
    private static boolean wasDrawing;
    private static boolean drawMain;
    private static int drawTicks;
    private static int drawSlot;

    private static boolean isOrion(ItemStack stack) {
        return stack.getItem() instanceof AstraliteCompassItem && OrionBow.isBow(stack);
    }

    private static boolean drawing(LocalPlayer player) {
        return player != null && player.isUsingItem() && isOrion(player.getUseItem());
    }

    /** Lấy đúng clip mà Punchy! dùng cho cung thường. */
    private static String clip(boolean mainHand, String type) {
        return PunchyClips.clipFor(new ItemStack(Items.BOW), mainHand, type, type);
    }

    private static PunchyClips.Draw wanted() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!drawing(player)) return null;
        boolean main = player.getUsedItemHand() == InteractionHand.MAIN_HAND;
        return new PunchyClips.Draw(clip(main, "use_bow"), main);
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (drawing(player)) {
            wasDrawing = true;
            drawMain = player.getUsedItemHand() == InteractionHand.MAIN_HAND;
            drawTicks = player.getTicksUsingItem();
            drawSlot = player.getInventory().selected;
            return;
        }
        if (!wasDrawing) return;
        wasDrawing = false;
        if (player == null || drawSlot != player.getInventory().selected
                || BowItem.getPowerForTime(drawTicks) < 0.1F
                || !isOrion(drawMain ? player.getMainHandItem() : player.getOffhandItem())) return;
        PunchyClips.play(ID + "/shot", clip(drawMain, "use_bow_shot"), drawMain);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded("punchy")) return;
        event.enqueueWork(() -> {
            MinecraftForge.EVENT_BUS.addListener(OrionBowPunchy::tick);
            PunchyClips.drive(ID, OrionBowPunchy::wanted);
        });
    }

    private OrionBowPunchy() {}
}
