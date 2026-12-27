package com.orexpansion.item.weapon.electrumorbit;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hàng giáp đất riêng, nằm trên thanh giáp thường. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class EarthArmorOverlay {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(OrExpansion.MOD_ID, "textures/gui/earth_armor.png");

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.ARMOR_LEVEL.id(), "earth_armor",
                (gui, graphics, partialTick, width, height) -> {
                    LocalPlayer player = Minecraft.getInstance().player;
                    if (player == null || Minecraft.getInstance().options.hideGui
                            || !gui.shouldDrawSurvivalElements()) return;
                    MobEffectInstance effect = player.getEffect(ModEffects.EARTH_ARMOR.get());
                    if (effect == null) return;

                    int points = effect.getAmplifier() + 1;
                    int left = width / 2 - 91;
                    // Không mặc giáp thì dùng luôn chỗ của thanh giáp
                    boolean noArmor = player.getArmorValue() == 0;
                    int y = height - gui.leftHeight + (noArmor ? 10 : 0);
                    for (int i = 0; i * 2 < points; i++) {
                        int u = i * 2 + 1 < points ? 0 : 9; // đầy / nửa
                        graphics.blit(TEXTURE, left + i * 8, y, u, 0, 9, 9, 18, 9);
                    }
                    if (!noArmor) gui.leftHeight += 10;
                });
    }
}
