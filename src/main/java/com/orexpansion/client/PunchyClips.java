package com.orexpansion.client;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Supplier;

/** Punchy!: phát clip có sẵn của Punchy! qua reflection (cần API 3), không cần jar khi build. */
public final class PunchyClips {

    /** Mức ưu tiên CLIP_TWO_HANDED của Punchy!. */
    private static final int PRIORITY = 90;

    /** Clip Punchy! sẽ dùng cho stack này ở moment {@code type}; không hỏi được thì dùng {@code fallback}. */
    public static String clipFor(Object stack, boolean mainHand, String type, String fallback) {
        try {
            Object clip = method("clipFor", 3).invoke(null, stack, mainHand, type);
            return clip instanceof String name ? name : fallback;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return fallback;
        }
    }

    /** Phát một lần. protect: không cho đòn đánh Punchy! tự nhận diện chen ngang. */
    public static void play(String id, String clip, boolean mainHand) {
        try {
            Object request = request(clip, mainHand);
            call(request, "protect", boolean.class, true);
            method("playClip", 2).invoke(null, id, request);
        } catch (ReflectiveOperationException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Punchy! playClip unavailable", e);
        }
    }

    /** Clip hai tay giữ liên tục; {@code wanted} trả về null thì Punchy! tự blend ra. */
    public static void drive(String id, Supplier<Draw> wanted) {
        try {
            Method drive = method("driveClip", 2);
            Class<?> type = drive.getParameterTypes()[1];
            Object driver = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                    (proxy, called, args) -> switch (called.getName()) {
                        case "equals" -> proxy == args[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "toString" -> "orexpansion clip driver " + id;
                        default -> {
                            Draw draw = wanted.get();
                            if (draw == null) yield null;
                            Object request = request(draw.clip(), draw.mainHand());
                            request.getClass().getMethod("bothArms").invoke(request);
                            request.getClass().getMethod("holdLastFrame").invoke(request);
                            yield request;
                        }
                    });
            drive.invoke(null, id, driver);
        } catch (ReflectiveOperationException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Punchy! driveClip unavailable", e);
        }
    }

    public record Draw(String clip, boolean mainHand) {}

    private static Object request(String clip, boolean mainHand) throws ReflectiveOperationException {
        Object request = Class.forName("punchy.api.PunchyApi$ClipRequest")
                .getMethod("named", String.class).invoke(null, clip);
        call(request, "hand", boolean.class, mainHand);
        call(request, "priority", int.class, PRIORITY);
        return request;
    }

    private static void call(Object target, String name, Class<?> type, Object value)
            throws ReflectiveOperationException {
        target.getClass().getMethod(name, type).invoke(target, value);
    }

    private static Method method(String name, int parameters) throws ReflectiveOperationException {
        for (Method m : Class.forName("punchy.api.PunchyApi").getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == parameters) return m;
        }
        throw new NoSuchMethodException(name);
    }

    private PunchyClips() {}
}
