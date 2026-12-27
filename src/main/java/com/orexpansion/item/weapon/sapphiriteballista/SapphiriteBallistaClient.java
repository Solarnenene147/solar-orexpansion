package com.orexpansion.item.weapon.sapphiriteballista;


import com.orexpansion.OrExpansion;
import com.orexpansion.item.weapon.sapphiriteballista.BallistaNetwork;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Điều khiển chuột trái, hoạt ảnh kéo dây, renderer. */
public class SapphiriteBallistaClient {

    private static boolean drawing;
    private static boolean wasAttackDown;

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.SAPPHIRE_ICE_ARROW.get(), SapphireIceArrowRenderer::new);
        }

        @SubscribeEvent
        public static void properties(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(ModItems.SAPPHIRITE_BALLISTA.get(),
                        new ResourceLocation(OrExpansion.MOD_ID, "pulling"),
                        (stack, level, entity, seed) -> using(entity, stack) ? 1.0F : 0.0F);
                ItemProperties.register(ModItems.SAPPHIRITE_BALLISTA.get(),
                        new ResourceLocation(OrExpansion.MOD_ID, "pull"),
                        (stack, level, entity, seed) -> using(entity, stack) ? progress(entity, stack) : 0.0F);
                // bắn thường = 3 mũi tên, bắn đặc biệt = 1 mũi
                ItemProperties.register(ModItems.SAPPHIRITE_BALLISTA.get(),
                        new ResourceLocation(OrExpansion.MOD_ID, "volley"),
                        (stack, level, entity, seed) -> SapphiriteBallistaItem.isVolley(stack) ? 1.0F : 0.0F);
            });
        }
    }

    private static boolean using(LivingEntity entity, ItemStack stack) {
        return entity != null && entity.isUsingItem() && entity.getUseItem() == stack;
    }

    private static float progress(LivingEntity entity, ItemStack stack) {
        float full = SapphiriteBallistaItem.isVolley(stack) ? 20.0F : SapphiriteBallistaItem.ICE_CHARGE;
        return Math.min(1.0F, (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / full);
    }

    private static boolean holding(LocalPlayer player) {
        return player != null && player.getMainHandItem().getItem() instanceof SapphiriteBallistaItem;
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
    public static class Controls {
        /** Cầm cung thì chuột trái không đánh/đào. */
        @SubscribeEvent
        public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
            if (event.isAttack() && holding(Minecraft.getInstance().player)) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.START) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || mc.gameMode == null) {
                drawing = false;
                return;
            }
            boolean down = mc.screen == null && mc.options.keyAttack.isDown();
            if (drawing) {
                if (down && holding(player) && player.isUsingItem()) {
                    mc.options.keyUse.setDown(true); // giữ để vanilla không tự nhả cung
                } else {
                    drawing = false;
                    if (player.isUsingItem()) mc.gameMode.releaseUsingItem(player);
                    mc.options.keyUse.setDown(false);
                }
            } else if (down && !wasAttackDown && holding(player) && !player.isUsingItem() && !player.isSpectator()) {
                BallistaNetwork.requestVolley();
                ((SapphiriteBallistaItem) player.getMainHandItem().getItem()).startVolley(player);
                if (player.isUsingItem()) {
                    drawing = true;
                    mc.options.keyUse.setDown(true);
                }
            }
            wasAttackDown = down;
        }

        /** Thu tầm nhìn khi kéo, giống cung vanilla. */
        @SubscribeEvent
        public static void onFov(ComputeFovModifierEvent event) {
            net.minecraft.world.entity.player.Player player = event.getPlayer();
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof SapphiriteBallistaItem) {
                float p = progress(player, player.getUseItem());
                event.setNewFovModifier(event.getNewFovModifier() * (1.0F - p * p * 0.15F));
            }
        }
    }
}
