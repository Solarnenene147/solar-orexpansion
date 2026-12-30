package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.OrExpansion;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Punchy!: báo đúng loại vũ khí cho từng dạng. Gọi qua reflection nên không cần jar Punchy! khi build. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AstralitePunchy {

    private static String kind(ItemStack stack) {
        if (!(stack.getItem() instanceof AstraliteCompassItem)
                || AstraliteCompassItem.form(stack) == AstraliteCompassItem.COMPASS) return null;
        return switch (Constellation.byIndex(AstraliteCompassItem.selected(stack))) {
            case ORION -> "BOW";
            case LEO, CRATER -> "AXE";
            default -> "SWORD";
        };
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded("punchy")) return;
        event.enqueueWork(() -> {
            try {
                Class<?> api = Class.forName("punchy.api.PunchyApi");
                // lúc Volans đang lao: để Minecraft vẽ tay, giữ đúng hoạt ảnh Riptide
                Predicate<Object> diving = o -> o instanceof ItemStack stack && VolansDive.isVolansCasting(stack)
                        && Minecraft.getInstance().player != null
                        && Minecraft.getInstance().player.isAutoSpinAttack();
                api.getMethod("leaveItemsToMinecraft", String.class, Predicate.class)
                        .invoke(null, OrExpansion.MOD_ID, diving);
                // itemKind có từ Punchy! 3.2
                for (Method method : api.getMethods()) {
                    if (!method.getName().equals("itemKind") || method.getParameterCount() != 2) continue;
                    Class<?> type = method.getParameterTypes()[1];
                    Object answer = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                            (proxy, m, args) -> switch (m.getName()) {
                                case "equals" -> proxy == args[0];
                                case "hashCode" -> System.identityHashCode(proxy);
                                case "toString" -> "orexpansion item kind";
                                default -> args[0] instanceof ItemStack stack ? kind(stack) : null;
                            });
                    method.invoke(null, OrExpansion.MOD_ID, answer);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Punchy! compat unavailable", e);
            }
            calmCompass();
        });
    }

    // ---- Dạng la bàn: tay đứng yên khi giữ chuột phải để chọn chòm sao ----

    private static boolean isCompass(Object o) {
        return o instanceof ItemStack stack && stack.getItem() instanceof AstraliteCompassItem
                && AstraliteCompassItem.form(stack) == AstraliteCompassItem.COMPASS;
    }

    /** Đang giữ chuột phải với la bàn ở cánh tay này. */
    private static boolean choosingWith(boolean leftArm) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !mc.options.keyUse.isDown()) return false;
        boolean mainArm = leftArm == (mc.player.getMainArm() == HumanoidArm.LEFT);
        return isCompass(mainArm ? mc.player.getMainHandItem() : mc.player.getOffhandItem());
    }

    /** Mỗi lệnh đăng ký riêng: bản Punchy! cũ thiếu lệnh nào thì chỉ bỏ lệnh đó. */
    private static void calmCompass() {
        // không cho Punchy! phát animation nào trên tay đang giữ la bàn
        register("filterAnimations", (name, args) -> {
            boolean left = false;
            for (Object arg : args) if (arg instanceof Boolean b) left = b;
            return !choosingWith(left);
        });
        // huỷ luôn tín hiệu "dùng đồ" (Punchy! 3.2)
        register("onMoment", (name, args) -> {
            Object moment = args[0];
            try {
                if ("use".equals(moment.getClass().getMethod("name").invoke(moment))
                        && isCompass(moment.getClass().getMethod("stack").invoke(moment))) {
                    moment.getClass().getMethod("cancel").invoke(moment);
                }
            } catch (ReflectiveOperationException e) {
                com.mojang.logging.LogUtils.getLogger().debug("Punchy! moment unavailable", e);
            }
            return null;
        }, "use");
        // đánh dấu lúc Punchy! đang vẽ tay, để lật la bàn ngay từ khi vừa cầm lên
        register("onFrame", (name, args) -> {
            handPass = true;
            return null;
        }, "start");
        register("onFrame", (name, args) -> {
            handPass = false;
            return null;
        }, "end");
        // luôn vẽ la bàn bằng kiểu góc nhìn thứ ba để CompassItemRenderer lật ngửa được (Punchy! 3.2)
        register("itemDisplay", (name, args) -> isCompass(args[0]) ? "thirdperson" : null);
    }

    /** Đang trong lượt vẽ tay góc nhìn thứ nhất (Punchy! 3.2 báo trước và sau khi vẽ). */
    private static boolean handPass;

    static boolean drawingHands() {
        return handPass;
    }

    private interface Answer {
        Object get(String method, Object[] args);
    }

    /** Gọi PunchyApi.method(modId, [extra...], callback) qua reflection. */
    private static void register(String method, Answer answer, Object... extra) {
        try {
            for (Method m : Class.forName("punchy.api.PunchyApi").getMethods()) {
                if (!m.getName().equals(method) || m.getParameterCount() != extra.length + 2) continue;
                Class<?> type = m.getParameterTypes()[extra.length + 1];
                Object callback = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                        (proxy, called, args) -> switch (called.getName()) {
                            case "equals" -> proxy == args[0];
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "toString" -> "orexpansion compass " + method;
                            default -> answer.get(called.getName(), args);
                        });
                Object[] call = new Object[extra.length + 2];
                call[0] = OrExpansion.MOD_ID;
                System.arraycopy(extra, 0, call, 1, extra.length);
                call[extra.length + 1] = callback;
                m.invoke(null, call);
                return;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Punchy! " + method + " unavailable", e);
        }
    }

    private AstralitePunchy() {}
}
