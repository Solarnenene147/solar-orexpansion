
package com.orexpansion.item.weapon.astralitecompass;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.mesh.Mesh;
import com.orexpansion.client.mesh.MeshDrawer;


import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class CompassItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final String FOLDER = "item/weapon/astralite_compass/";

    static final ResourceLocation COMPASS = id("model_3d");
    static final ResourceLocation NEEDLE = id("needle");

    private static final float NEEDLE_SWING = 2.2F;
    private static final float NEEDLE_PIVOT_Y = -1.0F / 16.0F;

    /** Góc lật la bàn nằm ngửa khi dùng Punchy! (độ). Còn dốc thì tăng độ âm, ngửa quá thì giảm. */
    private static final float PUNCHY_TILT = -70.0F;

    static ResourceLocation id(String name) {
        return path(FOLDER + name);
    }

    static ResourceLocation path(String path) {
        return new ResourceLocation(OrExpansion.MOD_ID, path);
    }

    public CompassItemRenderer() {
        super(
                Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels()
        );
    }

    @Override
    public void renderByItem(
            ItemStack stack,
            ItemDisplayContext context,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay
    ) {
        boolean left =
                context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;

        boolean hand = left
                || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;

        Minecraft mc = Minecraft.getInstance();

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);

        // Punchy! vẽ góc nhìn thứ nhất bằng kiểu thứ ba: lật mặt la bàn (cả kim và vòng sao) lên trên
        if (hand && !context.firstPerson() && punchyView(stack)) {
            // xoay quanh tâm la bàn (translation thirdperson trong model_3d.json)
            pose.translate(0, 2.8 / 16, 0.5 / 16);
            pose.mulPose(Axis.XP.rotationDegrees(PUNCHY_TILT));
            pose.translate(0, -2.8 / 16, -0.5 / 16);
        }

        // Chỉ còn dạng la bàn đi qua đây; dạng vũ khí và icon do models/item/astralite_compass.json chọn
        Player chooser = hand ? chooser(stack) : null;

        if (chooser != null) {
            pose.pushPose();
            ring(chooser, context, left, pose, buffers);
            pose.popPose();
        }

        mc.getItemRenderer().render(stack, context, left, pose, buffers, light, overlay, model(COMPASS));
        needle(stack, context, left, pose, buffers, light, overlay, chooser);

        pose.popPose();
    }

    /**
     * La bàn đang được Punchy! vẽ ở góc nhìn thứ nhất. Punchy! có thể vẽ bằng bản sao của ItemStack
     * nên không so theo đúng đối tượng.
     */
    private static boolean punchyView(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (!ModList.get().isLoaded("punchy") || mc.player == null || mc.screen != null
                || !mc.options.getCameraType().isFirstPerson()) return false;
        return AstralitePunchy.drawingHands()
                || ItemStack.isSameItemSameTags(mc.player.getMainHandItem(), stack)
                || ItemStack.isSameItemSameTags(mc.player.getOffhandItem(), stack);
    }

    private static BakedModel model(ResourceLocation id) {
        return Minecraft.getInstance()
                .getModelManager()
                .getModel(id);
    }

    /** Người đang giữ chuột phải chính chiếc la bàn này. */
    private static Player chooser(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) return null;

        Player similar = null;

        for (Player p : mc.level.players()) {
            if (!CompassClient.choosing(p)) continue;

            if (p.getUseItem() == stack) return p;

            if (ItemStack.matches(p.getUseItem(), stack)) {
                similar = p;
            }
        }

        return similar;
    }

    /** Kim la bàn: lắc qua lắc lại theo vòng chọn. */
    private static void needle(
            ItemStack stack,
            ItemDisplayContext context,
            boolean left,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay,
            Player chooser
    ) {
        Minecraft mc = Minecraft.getInstance();

        float angle;

        if (chooser != null) {
            float held = chooser.getTicksUsingItem()
                    - AstraliteCompassItem.HOLD_TICKS
                    + mc.getFrameTime();

            angle = (float) Math.sin(
                    Math.PI * held / AstraliteCompassItem.STEP_TICKS
            ) * NEEDLE_SWING;

        } else {
            angle = (float) Math.sin(
                    Util.getMillis() % 6283L / 1000.0
            ) * 0.08F;
        }

        pose.pushPose();

        // SỬA LỖI: dùng getTransform(context).apply()
        model(COMPASS)
                .getTransforms()
                .getTransform(context)
                .apply(left, pose);

        pose.translate(0, NEEDLE_PIVOT_Y, 0);
        pose.mulPose(Axis.ZP.rotation(angle));
        pose.translate(0, -NEEDLE_PIVOT_Y, 0);

        mc.getItemRenderer().render(
                stack,
                ItemDisplayContext.NONE,
                false,
                pose,
                buffers,
                light,
                overlay,
                model(NEEDLE)
        );

        pose.popPose();
    }

    // ---- Vòng chòm sao nhỏ xoay phía trên mặt la bàn ----
    // Giống vòng quanh người ở bản trước (hai vành tím / xanh quay ngược chiều, bụi sao,
    // chòm sao luôn quay mặt về người nhìn, ô đang chọn xoay về phía người cầm), chỉ thu nhỏ lại.

    private static final float U = 1.0F / 16.0F;
    private static final float FACE_X = 8.0F;        // tâm mặt la bàn trong toạ độ model (1/16 block)
    private static final float FACE_Y = 8.0F;
    private static final float FACE_Z = 10.0F;       // mặt trên cùng của la bàn (đã dày thêm 1.5 lần)
    private static final float RING_LIFT = 3.4F;     // vòng lơ lửng cao hơn mặt la bàn
    private static final float RING_RADIUS = 5.4F;
    private static final int PURPLE = 0xB57BFF;
    private static final int CYAN = 0x5DF0E0;

    /** Điểm trên vòng nằm song song mặt la bàn: góc 0 hướng +X, z là độ cao so với tâm vòng. */
    private static Vector3f around(float angle, float radius, float z) {
        return new Vector3f((float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, z);
    }

    /** Điểm trên tấm phẳng luôn quay mặt về camera. */
    private static Vector3f on(Vector3f c, Vector3f right, Vector3f up, float gx, float gy) {
        return new Vector3f(c).add(
                right.x * gx + up.x * gy,
                right.y * gx + up.y * gy,
                right.z * gx + up.z * gy
        );
    }

    private static void ring(
            Player player,
            ItemDisplayContext context,
            boolean left,
            PoseStack pose,
            MultiBufferSource buffers
    ) {
        Minecraft mc = Minecraft.getInstance();

        // đặt gốc toạ độ ở tâm vòng: ngay phía trên mặt la bàn, theo display transform của model
        pose.pushPose();
        model(COMPASS).getTransforms().getTransform(context).apply(left, pose);
        pose.translate(-0.5, -0.5, -0.5);
        pose.translate(FACE_X * U, FACE_Y * U, (FACE_Z + RING_LIFT) * U);

        Matrix4f mat = pose.last().pose();
        Matrix3f inv = new Matrix3f(mat).invert();
        Vector3f at = mat.getTranslation(new Vector3f());

        // hướng "phải / trên / về phía camera" của màn hình, tính trong toạ độ model
        Vector3f right = inv.transform(new Vector3f(1, 0, 0)).normalize();
        Vector3f up = inv.transform(new Vector3f(0, 1, 0)).normalize();
        Vector3f front = inv.transform(new Vector3f(0, 0, 1)).normalize();

        // hướng từ tâm vòng tới mắt người cầm (chiếu lên mặt la bàn)
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 eye = player.getEyePosition(mc.getFrameTime()).subtract(camera.getPosition());
        Vector3f eyeView = new Vector3f((float) eye.x, (float) eye.y, (float) eye.z);
        camera.rotation().conjugate(new Quaternionf()).transform(eyeView);
        Vector3f toHolder = inv.transform(eyeView.sub(at));
        float facing = Math.hypot(toHolder.x, toHolder.y) < 1.0E-4F
                ? 0.0F : (float) Math.atan2(toHolder.y, toHolder.x);

        float held = player.getTicksUsingItem()
                - AstraliteCompassItem.HOLD_TICKS
                + mc.getFrameTime();

        int step = (int) (held / AstraliteCompassItem.STEP_TICKS);
        float t = Math.max(0, Math.min(1.0F, (held % AstraliteCompassItem.STEP_TICKS) / 3.0F));
        float turn = step == 0 ? 0 : step - 1 + t * t * (3 - 2 * t);
        float progress = AstraliteCompassItem.selected(player.getUseItem()) + turn;

        float fade = Math.max(0.0F, Math.min(1.0F, held / 6.0F));
        float radius = RING_RADIUS * Math.max(0.2F, Math.min(1.0F, held / 5.0F));
        float spin = held * 0.06F;

        Mesh m = new Mesh();

        // hai vành tím / xanh quay ngược chiều, xếp chồng nhau
        arcs(m, radius, -0.8F, spin, PURPLE, fade);
        arcs(m, radius * 1.08F, 0.9F, -spin * 1.3F, CYAN, fade);

        // bụi sao
        for (int i = 0; i < 24; i++) {
            float a = i * 0.2618F + spin * 0.6F;
            float r = radius * (0.9F + (i % 3) * 0.12F);
            float z = (float) Math.sin(i * 2.4F + held * 0.12F) * 1.5F;
            Vector3f p = around(a, r, z);
            diamond(m, p, right, up, 0.12F, (int) (fade * 255) << 24 | (i % 2 == 0 ? PURPLE : CYAN),
                    Mesh.Layer.CLEAR);
        }

        // các chòm sao: ô đang chọn luôn quay về phía người cầm
        Constellation[] all = Constellation.values();
        int current = AstraliteCompassItem.wheelIndex(
                player.getUseItem(), player.getTicksUsingItem());
        float slice = (float) (Math.PI * 2 / all.length);
        float grow = radius / RING_RADIUS;

        for (int i = 0; i < all.length; i++) {
            float angle = facing + (i - progress) * slice;
            Vector3f c = around(angle, radius, 0.0F);
            sign(m, c, right, up, front, all[i], i == current, fade * grow, held);
        }

        pose.scale(U, U, U);
        MeshDrawer.draw(m, pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** Vòng tròn chia 8 cung, giữa các cung có khe để thấy rõ đang quay. */
    private static void arcs(Mesh m, float radius, float z, float spin, int rgb, float fade) {
        float half = 0.35F;       // nửa bề dày theo trục vuông góc mặt la bàn
        float band = 0.3F;        // nửa bề rộng theo bán kính
        float seg = (float) (Math.PI / 32);

        for (int i = 0; i < 64; i++) {
            if (i % 8 == 7) continue;

            float a1 = spin + i * seg;
            float a2 = a1 + seg;
            int alpha = (int) (Math.min(1.0F, fade * (0.35F + (i % 8) * 0.09F)) * 255);
            int argb = alpha << 24 | rgb;

            // thành vòng (nhìn nghiêng) và mặt vòng (nhìn từ trên xuống)
            StarMesh.quad(m,
                    around(a1, radius, z - half), around(a2, radius, z - half),
                    around(a2, radius, z + half), around(a1, radius, z + half),
                    argb, Mesh.Layer.CLEAR);
            StarMesh.quad(m,
                    around(a1, radius - band, z), around(a2, radius - band, z),
                    around(a2, radius + band, z), around(a1, radius + band, z),
                    argb, Mesh.Layer.CLEAR);
        }
    }

    /** Hình chòm sao luôn quay mặt về camera của người đang nhìn. */
    private static void sign(
            Mesh m, Vector3f c, Vector3f right, Vector3f up, Vector3f front,
            Constellation sign, boolean chosen, float fade, float held
    ) {
        float unit = chosen ? 0.2F : 0.115F;
        int count = sign.stars.length;

        Vector3f[] p = new Vector3f[count];
        for (int i = 0; i < count; i++) {
            p[i] = on(c, right, up,
                    (sign.stars[i][0] - 8) * unit,
                    (8 - sign.stars[i][1]) * unit);
        }

        float width = chosen ? 0.075F : 0.04F;
        int lineAlpha = (int) (fade * (chosen ? 0.95F : 0.6F) * 255);

        for (int i = 0; i < sign.lines.length; i++) {
            Vector3f a = p[sign.lines[i][0]];
            Vector3f b = p[sign.lines[i][1]];
            Vector3f d = new Vector3f(b).sub(a);
            Vector3f side = new Vector3f(d).cross(front);
            if (side.lengthSquared() < 1.0E-10F) continue;
            side.normalize().mul(width);

            int color = chosen ? sign.color : i % 2 == 0 ? PURPLE : CYAN;
            StarMesh.quad(m,
                    new Vector3f(a).add(side), new Vector3f(b).add(side),
                    new Vector3f(b).sub(side), new Vector3f(a).sub(side),
                    lineAlpha << 24 | color, Mesh.Layer.CLEAR);
        }

        for (int i = 0; i < count; i++) {
            float twinkle = chosen ? 1.0F + 0.2F * (float) Math.sin(held * 0.3F + i * 1.7F) : 1.0F;

            // quầng sáng phía sau, lõi trắng phía trước để không bị trùng độ sâu
            Vector3f back = new Vector3f(p[i]).fma(-0.03F, front);
            Vector3f core = new Vector3f(p[i]).fma(0.03F, front);

            diamond(m, back, right, up, (chosen ? 0.4F : 0.2F) * twinkle,
                    (int) (fade * 0.35F * 255) << 24 | (chosen ? sign.color : PURPLE), Mesh.Layer.CLEAR);
            diamond(m, core, right, up, (chosen ? 0.2F : 0.11F) * twinkle,
                    (int) (fade * 255) << 24 | 0xFFFFFF, Mesh.Layer.CLEAR);
        }
    }

    /** Hình thoi luôn quay mặt về camera. */
    private static void diamond(Mesh m, Vector3f c, Vector3f right, Vector3f up, float s, int argb, Mesh.Layer layer) {
        StarMesh.quad(m,
                on(c, right, up, -s, 0), on(c, right, up, 0, s),
                on(c, right, up, s, 0), on(c, right, up, 0, -s),
                argb, layer);
    }
}
