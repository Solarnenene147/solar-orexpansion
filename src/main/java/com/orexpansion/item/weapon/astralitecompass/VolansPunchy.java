package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.OrExpansion;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.BiFunction;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Punchy!: vẽ cây Volans thứ hai thẳng lên cánh tay còn lại của Punchy!, cả lúc cầm lẫn lúc lao (cần API 3). */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VolansPunchy {

    private static final String ID = OrExpansion.MOD_ID + "/volans";
    private static Method handOwner;

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded("punchy")) return;
        event.enqueueWork(() -> {
            try {
                Class<?> api = Class.forName("punchy.api.PunchyApi");
                register(api, "offArmVisibility",
                        (type, args) -> {
                            if (!(args[0] instanceof Player player) || !holdingOne(player)) return null;
                            // cầm ở tay chính: ẩn tay phụ dáng tay không, drawTwin vẽ tay đối xứng thay thế
                            return VolansTwin.isVolans(player.getMainHandItem()) ? Boolean.FALSE : Boolean.TRUE;
                        });
                boolean drawing = register(api, "drawOnArm", (type, args) -> {
                    drawTwin(type, args[0]);
                    return null;
                });
                // chỉ khi vẽ được thì VolansTwin mới nhường cho Punchy!
                if (drawing) handOwner = api.getMethod("handOwner", boolean.class);
            } catch (ReflectiveOperationException | RuntimeException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Punchy! compat for Volans unavailable", e);
            }
        });
    }

    /** Punchy! đang vẽ tay này (khi đó VolansTwin không tự vẽ nữa). */
    static boolean draws(InteractionHand hand) {
        if (handOwner == null) return false;
        try {
            // tay phụ bị ẩn vẫn tính là Punchy! lo, tránh vẽ trùng
            return "punchy".equals(handOwner.invoke(null, hand == InteractionHand.MAIN_HAND))
                    || "punchy".equals(handOwner.invoke(null, hand != InteractionHand.MAIN_HAND));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static boolean holdingOne(Player player) {
        return VolansTwin.isVolans(player.getMainHandItem()) != VolansTwin.isVolans(player.getOffhandItem());
    }

    /** Gọi mỗi khung hình cho từng cánh tay Punchy! vẽ; đặt kiếm vào bàn tay như góc nhìn thứ ba. */
    private static void drawTwin(Class<?> type, Object arm) {
        try {
            if (!(type.getMethod("player").invoke(arm) instanceof AbstractClientPlayer player)) return;
            boolean left = (Boolean) type.getMethod("leftArm").invoke(arm);
            boolean mainHand = left == (player.getMainArm() == HumanoidArm.LEFT);
            ItemStack own = mainHand ? player.getMainHandItem() : player.getOffhandItem();
            ItemStack other = mainHand ? player.getOffhandItem() : player.getMainHandItem();
            // vẽ từ tay đang cầm kiếm thật, lật gương qua giữa màn hình
            if (!VolansTwin.isVolans(own) || VolansTwin.isVolans(other)) return;

            PoseStack pose = (PoseStack) type.getMethod("poseStack").invoke(arm);
            ModelPart part = (ModelPart) type.getMethod("armPart").invoke(arm);
            MultiBufferSource buffers = (MultiBufferSource) type.getMethod("sink").invoke(arm);
            int light = (Integer) type.getMethod("light").invoke(arm);
            boolean slim = (Boolean) type.getMethod("slim").invoke(arm);

            if (mainHand) drawMirrorArm(player, pose, part, buffers, light, left, slim);

            pose.pushPose();
            if (slim) pose.translate((left ? -0.5F : 0.5F) / 16.0F, 0, 0);
            part.translateAndRotate(pose);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
            mirror(pose);
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, own,
                    left ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                    !left, pose, buffers, light);
            pose.popPose();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Lật tư thế qua mặt phẳng giữa màn hình (S·M·S nên không bị lộn mặt). */
    private static void mirror(PoseStack pose) {
        Matrix4f m = pose.last().pose();
        m.set(new Matrix4f().scaling(-1, 1, 1).mul(m).scale(-1, 1, 1));
        Matrix3f n = pose.last().normal();
        n.set(new Matrix3f().scaling(-1, 1, 1).mul(n).scale(-1, 1, 1));
    }

    /** Ảnh gương của tay đang cầm kiếm: tự dựng từng mặt, không dùng ModelPart.render. */
    private static void drawMirrorArm(AbstractClientPlayer player, PoseStack pose, ModelPart part,
                                      MultiBufferSource buffers, int light, boolean left, boolean slim) {
        pose.pushPose();
        part.translateAndRotate(pose);
        // chỉ S·M: toạ độ đỉnh giữ nguyên của tay thật nên ra đúng ảnh gương (kiểu vẽ này không cắt mặt sau)
        Matrix4f m = pose.last().pose();
        m.set(new Matrix4f().scaling(-1, 1, 1).mul(m));
        Matrix3f n = pose.last().normal();
        n.set(new Matrix3f().scaling(-1, 1, 1).mul(n));

        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        float x0 = left ? -1 : slim ? -2 : -3;
        float x1 = left ? (slim ? 2 : 3) : 1;
        box(out, pose, light, x0, x1, 0.0F, left ? 32 : 40, left ? 48 : 16);
        if (player.isModelPartShown(left ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE)) {
            box(out, pose, light, x0, x1, 0.25F, left ? 48 : 40, left ? 48 : 32);
        }
        pose.popPose();
    }

    /** Hộp cánh tay (cao 12, sâu 4) với UV của skin; grow = độ phồng của lớp áo ngoài. */
    static void box(VertexConsumer out, PoseStack pose, int light,
                            float x0, float x1, float grow, int u, int v) {
        float w = x1 - x0;
        float ax = x0 - grow, bx = x1 + grow, ay = -2 - grow, by = 10 + grow, az = -2 - grow, bz = 2 + grow;
        // mỗi mặt: góc trên trái, trên phải, dưới phải, dưới trái
        face(out, pose, light, u, v + 4, 4, 12, -1, 0, 0,
                new float[] {ax, ay, bz, ax, ay, az, ax, by, az, ax, by, bz});
        face(out, pose, light, u + 4, v + 4, w, 12, 0, 0, -1,
                new float[] {ax, ay, az, bx, ay, az, bx, by, az, ax, by, az});
        face(out, pose, light, u + 4 + w, v + 4, 4, 12, 1, 0, 0,
                new float[] {bx, ay, az, bx, ay, bz, bx, by, bz, bx, by, az});
        face(out, pose, light, u + 8 + w, v + 4, w, 12, 0, 0, 1,
                new float[] {bx, ay, bz, ax, ay, bz, ax, by, bz, bx, by, bz});
        face(out, pose, light, u + 4, v, w, 4, 0, -1, 0,
                new float[] {ax, ay, bz, bx, ay, bz, bx, ay, az, ax, ay, az});
        face(out, pose, light, u + 4 + w, v, w, 4, 0, 1, 0,
                new float[] {ax, by, bz, bx, by, bz, bx, by, az, ax, by, az});
    }

    private static void face(VertexConsumer out, PoseStack pose, int light, float u, float v, float w, float h,
                             float nx, float ny, float nz, float[] p) {
        float[] us = {u, u + w, u + w, u};
        float[] vs = {v, v, v + h, v + h};
        for (int i = 0; i < 4; i++) {
            out.vertex(pose.last().pose(), p[i * 3] / 16.0F, p[i * 3 + 1] / 16.0F, p[i * 3 + 2] / 16.0F)
                    .color(255, 255, 255, 255)
                    .uv(us[i] / 64.0F, vs[i] / 64.0F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(pose.last().normal(), nx, ny, nz)
                    .endVertex();
        }
    }

    private static boolean register(Class<?> api, String name, BiFunction<Class<?>, Object[], Object> answer)
            throws ReflectiveOperationException {
        for (Method method : api.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != 2) continue;
            Class<?> type = method.getParameterTypes()[1];
            // kiểu tham số công khai của callback, dùng để gọi các hàm của nó
            Class<?> argument = null;
            for (Method m : type.getMethods()) {
                if (java.lang.reflect.Modifier.isAbstract(m.getModifiers()) && m.getParameterCount() > 0) {
                    argument = m.getParameterTypes()[0];
                }
            }
            Class<?> first = argument;
            Object callback = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                    (proxy, called, args) -> switch (called.getName()) {
                        case "equals" -> proxy == args[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "toString" -> "orexpansion volans " + name;
                        default -> answer.apply(first, args);
                    });
            method.invoke(null, ID, callback);
            return true;
        }
        com.mojang.logging.LogUtils.getLogger().warn("Punchy! {} unavailable", name);
        return false;
    }

    private VolansPunchy() {}
}
