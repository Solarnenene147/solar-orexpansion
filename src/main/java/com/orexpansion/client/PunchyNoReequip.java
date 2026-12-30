package com.orexpansion.client;

import com.orexpansion.OrExpansion;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Punchy!: chỉ cho chạy animation cầm vật phẩm khi thật sự đổi đồ, không phải khi item hồi chiêu / đổi NBT. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PunchyNoReequip {

    private static final Item[] held = new Item[2]; // 0 = tay chính, 1 = tay phụ
    private static final long[] switchedAt = new long[2];
    private static int slot = -1;
    private static long ticks;
    private static final Set<String> seen = new HashSet<>();

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded("punchy")) return;
        event.enqueueWork(() -> {
            MinecraftForge.EVENT_BUS.addListener(PunchyNoReequip::tick);
            register();
        });
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        ticks++;
        Item main = player.getMainHandItem().getItem();
        Item off = player.getOffhandItem().getItem();
        if (slot != player.getInventory().selected || held[0] != main) switchedAt[0] = ticks;
        if (held[1] != off) switchedAt[1] = ticks;
        slot = player.getInventory().selected;
        held[0] = main;
        held[1] = off;
    }

    private static boolean allow(String name, boolean leftArm) {
        if (seen.add(name)) com.mojang.logging.LogUtils.getLogger().info("[OrExpansion] Punchy animation: {}", name);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !name.toLowerCase(Locale.ROOT).contains("equip")) return true;
        int hand = leftArm == (player.getMainArm() == HumanoidArm.LEFT) ? 0 : 1;
        ItemStack stack = hand == 0 ? player.getMainHandItem() : player.getOffhandItem();
        var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !key.getNamespace().equals(OrExpansion.MOD_ID)) return true;
        boolean switching = stack.getItem() != held[hand]
                || (hand == 0 && slot != player.getInventory().selected)
                || ticks - switchedAt[hand] < 10;
        return switching;
    }

    private static void register() {
        try {
            for (Method method : Class.forName("punchy.api.PunchyApi").getMethods()) {
                if (!method.getName().equals("filterAnimations") || method.getParameterCount() != 2) continue;
                Class<?> type = method.getParameterTypes()[1];
                Object filter = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                        (proxy, called, args) -> switch (called.getName()) {
                            case "equals" -> proxy == args[0];
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "toString" -> "orexpansion no reequip";
                            default -> {
                                boolean left = false;
                                StringBuilder name = new StringBuilder();
                                for (Object arg : args) {
                                    if (arg instanceof Boolean b) left = b;
                                    else name.append(arg);
                                }
                                yield allow(name.toString(), left);
                            }
                        });
                // id riêng để không ghi đè phần đăng ký của la bàn
                method.invoke(null, OrExpansion.MOD_ID + "/no_reequip", filter);
                return;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Punchy! no-reequip compat unavailable", e);
        }
    }

    private PunchyNoReequip() {}
}
