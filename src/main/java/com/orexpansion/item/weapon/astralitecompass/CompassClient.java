package com.orexpansion.item.weapon.astralitecompass;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.orexpansion.OrExpansion;

import java.util.List;

import com.orexpansion.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Vòng chòm sao quanh người và khung quặng nhìn xuyên tường. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public class CompassClient {

    private static final int SHOW_TICKS = 8 * 20;
    private static List<CompassNetwork.Ore> ores = List.of();
    private static Level oreLevel;
    private static long until;

    static void showOres(List<CompassNetwork.Ore> list) {
        ores = list;
        oreLevel = Minecraft.getInstance().level;
        if (oreLevel != null) until = oreLevel.getGameTime() + SHOW_TICKS;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        if (level != oreLevel || level.getGameTime() > until) ores = List.of();
        renderRings(event, level);
        renderSky(event, level);
        renderOres(event, level);
    }

    private static void renderOres(RenderLevelStageEvent event, Level level) {
        if (ores.isEmpty()) return;
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f matrix = event.getPoseStack().last().pose();

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        for (CompassNetwork.Ore ore : ores) {
            if (level.getBlockState(ore.pos()).isAir()) continue; // đã đào
            float x = (float) (ore.pos().getX() - cam.x);
            float y = (float) (ore.pos().getY() - cam.y);
            float z = (float) (ore.pos().getZ() - cam.z);
            box(buffer, matrix, x, y, z, ore.color());
        }
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private static void box(BufferBuilder b, Matrix4f m, float x, float y, float z, int color) {
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit <= 4; bit <<= 1) {
                if ((i & bit) != 0) continue; // mỗi cạnh một lần
                for (int v : new int[] { i, i | bit }) {
                    b.vertex(m, x + (v & 1), y + (v >> 1 & 1), z + (v >> 2 & 1))
                            .color(color >> 16 & 255, color >> 8 & 255, color & 255, 230).endVertex();
                }
            }
        }
    }

    // ---- Vòng chòm sao quay quanh người (mọi người chơi đều thấy) ----
    private static final float RING_RADIUS = 1.7F;
    private static final int PURPLE = 0xB57BFF;
    private static final int CYAN = 0x5DF0E0;

    private static final float SKY_HEIGHT = 12.0F;
    private static final float SKY_RADIUS = 5.0F;

    /** Chòm sao đã khoá hiện trên trời, kèm vòng sáng chiếu xuống người cầm. */
    private static void renderSky(RenderLevelStageEvent event, Level level) {
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f matrix = event.getPoseStack().last().pose();
        float partial = event.getPartialTick();

        for (Player player : level.players()) {
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof AstraliteCompassItem)) stack = player.getOffhandItem();
            if (!(stack.getItem() instanceof AstraliteCompassItem) || !AstraliteCompassItem.armed(stack)
                    || player.isInvisible() || player.isSpectator()) continue;
            Constellation sign = Constellation.byIndex(AstraliteCompassItem.selected(stack));

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            Vec3 pos = player.getPosition(partial);
            Vector3f ground = new Vector3f((float) (pos.x - cam.x), (float) (pos.y - cam.y) + 0.05F,
                    (float) (pos.z - cam.z));
            Vector3f sky = new Vector3f(ground).add(0, SKY_HEIGHT, 0);
            float time = player.tickCount + partial;
            float spin = time * 0.02F;

            // vòng trên trời và vòng dưới chân
            arcs(buffer, matrix, sky, SKY_RADIUS, 0, spin, sign.color, 1.0F);
            arcs(buffer, matrix, sky, SKY_RADIUS * 1.12F, 0, -spin, PURPLE, 0.8F);
            arcs(buffer, matrix, ground, 1.3F, 0, -spin * 2, sign.color, 0.9F);
            // cột sáng mờ chiếu xuống
            for (int i = 0; i < 32; i++) {
                float a1 = i * (float) (Math.PI / 16);
                float a2 = a1 + (float) (Math.PI / 16);
                vertex(buffer, matrix, around(sky, a1, SKY_RADIUS, 0), sign.color, 0.16F);
                vertex(buffer, matrix, around(sky, a2, SKY_RADIUS, 0), sign.color, 0.16F);
                vertex(buffer, matrix, around(ground, a2, 1.3F, 0), sign.color, 0.04F);
                vertex(buffer, matrix, around(ground, a1, 1.3F, 0), sign.color, 0.04F);
            }
            // hình chòm sao nằm ngang giữa vòng trời
            float unit = SKY_RADIUS / 12.0F;
            Vector3f x = new Vector3f(1, 0, 0);
            Vector3f z = new Vector3f(0, 0, 1);
            Vector3f[] p = new Vector3f[sign.stars.length];
            for (int i = 0; i < p.length; i++) {
                p[i] = new Vector3f(sky).add((sign.stars[i][0] - 8) * unit, 0, (sign.stars[i][1] - 8) * unit);
            }
            for (int[] l : sign.lines) {
                Vector3f side = new Vector3f(p[l[1]]).sub(p[l[0]]).cross(0, 1, 0).normalize().mul(0.08F);
                vertex(buffer, matrix, new Vector3f(p[l[0]]).add(side), sign.color, 0.9F);
                vertex(buffer, matrix, new Vector3f(p[l[1]]).add(side), sign.color, 0.9F);
                vertex(buffer, matrix, new Vector3f(p[l[1]]).sub(side), sign.color, 0.9F);
                vertex(buffer, matrix, new Vector3f(p[l[0]]).sub(side), sign.color, 0.9F);
            }
            for (int i = 0; i < p.length; i++) {
                float twinkle = 1.0F + 0.2F * (float) Math.sin(time * 0.15F + i * 1.7F);
                square(buffer, matrix, p[i], x, z, 0.5F * twinkle, sign.color, 0.4F);
                square(buffer, matrix, p[i], x, z, 0.24F * twinkle, 0xFFFFFF, 1.0F);
            }

            Tesselator.getInstance().end();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }

    private static int lastWheel = -1;

    /** Âm thanh cho người đang chọn: mở vòng, mỗi lần sang chòm sao khác. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.isPaused() || !choosing(player)) {
            lastWheel = -1;
            return;
        }
        int wheel = AstraliteCompassItem.wheelIndex(player.getUseItem(), player.getTicksUsingItem());
        if (lastWheel == -1) {
            ui(mc, ModSounds.COMPASS_OPEN.get(), 1.0F, 0.6F);
        } else if (wheel != lastWheel) {
            // càng đi xa trên vòng, cao độ nhích lên nhẹ cho đỡ đơn điệu
            ui(mc, ModSounds.COMPASS_TICK.get(), 0.9F + (wheel % 4) * 0.06F, 0.5F);
        }
        lastWheel = wheel;
    }

    private static void ui(Minecraft mc, SoundEvent sound, float pitch, float volume) {
        mc.player.playSound(sound, volume, pitch);
    }

    private static boolean choosing(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof AstraliteCompassItem
                && player.getTicksUsingItem() >= AstraliteCompassItem.HOLD_TICKS;
    }

    private static void renderRings(RenderLevelStageEvent event, Level level) {
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f matrix = event.getPoseStack().last().pose();
        float partial = event.getPartialTick();
        Vector3f left = new Vector3f(event.getCamera().getLeftVector());
        Vector3f up = new Vector3f(event.getCamera().getUpVector());

        for (Player player : level.players()) {
            if (!choosing(player) || player.isInvisible() || player.isSpectator()) continue;

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            Vec3 pos = player.getPosition(partial);
            Vector3f center = new Vector3f((float) (pos.x - cam.x), (float) (pos.y - cam.y) + 1.1F,
                    (float) (pos.z - cam.z));
            float held = player.getTicksUsingItem() - AstraliteCompassItem.HOLD_TICKS + partial;
            float spin = held * 0.06F;
            float fade = Math.min(1.0F, held / 6.0F);

            // hai vòng tím / xanh quay ngược chiều
            arcs(buffer, matrix, center, RING_RADIUS, -0.28F, spin, PURPLE, fade);
            arcs(buffer, matrix, center, RING_RADIUS * 1.08F, 0.38F, -spin * 1.3F, CYAN, fade);
            // bụi sao
            for (int i = 0; i < 24; i++) {
                float a = i * 0.2618F + spin * 0.6F;
                Vector3f p = around(center, a, RING_RADIUS * (0.9F + (i % 3) * 0.12F),
                        (float) Math.sin(i * 2.4F + held * 0.12F) * 0.45F);
                square(buffer, matrix, p, left, up, 0.018F, i % 2 == 0 ? PURPLE : CYAN, fade);
            }

            // ô đang chọn luôn quay về trước mặt người cầm
            int step = (int) (held / AstraliteCompassItem.STEP_TICKS);
            float t = Math.min(1.0F, (held % AstraliteCompassItem.STEP_TICKS) / 3.0F);
            float turn = step == 0 ? 0 : step - 1 + t * t * (3 - 2 * t);
            float progress = AstraliteCompassItem.selected(player.getUseItem()) + turn;
            float yaw = (float) Math.toRadians(player.getViewYRot(partial));
            int current = AstraliteCompassItem.wheelIndex(player.getUseItem(), player.getTicksUsingItem());
            Constellation[] all = Constellation.values();
            for (int i = 0; i < all.length; i++) {
                float a = yaw + (i - progress) * (float) (Math.PI * 2 / all.length);
                drawSign(buffer, matrix, around(center, a, RING_RADIUS, 0.05F), left, up,
                        all[i], i == current, fade);
            }

            Tesselator.getInstance().end();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }

    /** Góc theo kiểu yaw của Minecraft: 0 = hướng +Z. */
    private static Vector3f around(Vector3f c, float angle, float radius, float height) {
        return new Vector3f(c.x - (float) Math.sin(angle) * radius, c.y + height,
                c.z + (float) Math.cos(angle) * radius);
    }

    /** Vòng tròn chia 8 cung, giữa các cung có khe để thấy rõ đang quay. */
    private static void arcs(BufferBuilder b, Matrix4f m, Vector3f c, float radius, float height,
                             float spin, int color, float fade) {
        for (int i = 0; i < 64; i++) {
            if (i % 8 == 7) continue;
            float a1 = spin + i * (float) (Math.PI / 32);
            float a2 = a1 + (float) (Math.PI / 32);
            float alpha = fade * (0.35F + (i % 8) * 0.09F);
            vertex(b, m, around(c, a1, radius, height - 0.025F), color, alpha);
            vertex(b, m, around(c, a2, radius, height - 0.025F), color, alpha);
            vertex(b, m, around(c, a2, radius, height + 0.025F), color, alpha);
            vertex(b, m, around(c, a1, radius, height + 0.025F), color, alpha);
        }
    }

    /** Hình chòm sao luôn quay mặt về camera của người đang nhìn. */
    private static void drawSign(BufferBuilder b, Matrix4f m, Vector3f c, Vector3f left, Vector3f up,
                                 Constellation sign, boolean on, float fade) {
        float unit = on ? 0.042F : 0.026F;
        Vector3f[] p = new Vector3f[sign.stars.length];
        for (int i = 0; i < p.length; i++) {
            p[i] = new Vector3f(c)
                    .add(new Vector3f(left).mul((8 - sign.stars[i][0]) * unit))
                    .add(new Vector3f(up).mul((8 - sign.stars[i][1]) * unit));
        }
        Vector3f view = new Vector3f(left).cross(up);
        for (int i = 0; i < sign.lines.length; i++) {
            Vector3f a = p[sign.lines[i][0]];
            Vector3f z = p[sign.lines[i][1]];
            Vector3f side = new Vector3f(z).sub(a).cross(view).normalize().mul(on ? 0.016F : 0.009F);
            int color = on ? sign.color : i % 2 == 0 ? PURPLE : CYAN;
            float alpha = fade * (on ? 0.95F : 0.6F);
            vertex(b, m, new Vector3f(a).add(side), color, alpha);
            vertex(b, m, new Vector3f(z).add(side), color, alpha);
            vertex(b, m, new Vector3f(z).sub(side), color, alpha);
            vertex(b, m, new Vector3f(a).sub(side), color, alpha);
        }
        for (Vector3f star : p) {
            square(b, m, star, left, up, on ? 0.065F : 0.035F, on ? sign.color : PURPLE, fade * 0.35F);
            square(b, m, star, left, up, on ? 0.03F : 0.018F, 0xFFFFFF, fade);
        }
    }

    private static void square(BufferBuilder b, Matrix4f m, Vector3f c, Vector3f left, Vector3f up,
                               float size, int color, float alpha) {
        vertex(b, m, new Vector3f(c).add(new Vector3f(left).mul(size)), color, alpha);
        vertex(b, m, new Vector3f(c).add(new Vector3f(up).mul(size)), color, alpha);
        vertex(b, m, new Vector3f(c).sub(new Vector3f(left).mul(size)), color, alpha);
        vertex(b, m, new Vector3f(c).sub(new Vector3f(up).mul(size)), color, alpha);
    }

    private static void vertex(BufferBuilder b, Matrix4f m, Vector3f p, int color, float alpha) {
        b.vertex(m, p.x, p.y, p.z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (alpha * 255)).endVertex();
    }

    /** Người cầm chỉ thấy thêm tên chòm sao đang trỏ tới ở dưới tâm ngắm. */
    private static void drawName(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !choosing(mc.player)) return;
        Constellation sign = Constellation.byIndex(AstraliteCompassItem.wheelIndex(
                mc.player.getUseItem(), mc.player.getTicksUsingItem()));
        g.drawCenteredString(mc.font, I18n.get(sign.nameKey()), width / 2, height / 2 + 24, sign.color);
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Overlay {
        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("constellation_name",
                    (gui, g, partial, width, height) -> drawName(g, width, height));
        }
    }
}
