package com.orexpansion.item.weapon.astralitecompass;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.hud.WeaponMessageOverlay;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

import java.util.List;

import com.orexpansion.registry.ModItems;
import com.orexpansion.registry.ModSounds;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.Minecraft;
import com.orexpansion.registry.ModEntities;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Âm thanh chọn chòm sao, phím tru và khung quặng nhìn xuyên tường. */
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

    static boolean choosing(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof AstraliteCompassItem
                && AstraliteCompassItem.form(player.getUseItem()) == AstraliteCompassItem.COMPASS
                && player.getTicksUsingItem() >= AstraliteCompassItem.HOLD_TICKS;
    }

    /** Kéo cung Orion thì thu hẹp góc nhìn như cung thường. */
    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        if (!player.isUsingItem() || !(player.getUseItem().getItem() instanceof AstraliteCompassItem)
                || !OrionBow.isBow(player.getUseItem())) return;
        float f = player.getTicksUsingItem() / 20.0F;
        f = f > 1.0F ? 1.0F : f * f;
        event.setNewFovModifier(event.getNewFovModifier() * (1.0F - f * 0.15F));
    }

    /** Đang cưỡi sói: chuột trái là tru. */
    @SubscribeEvent
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        Player player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || !(player.getVehicle() instanceof StarWolfEntity)
                || !(player.getMainHandItem().getItem() instanceof AstraliteCompassItem)) return;
        event.setCanceled(true);
        event.setSwingHand(true);
        CompassNetwork.howl();
    }

    /** Đang chọn chòm sao thì tạm ẩn dòng tên item để không đè lên nhau. */
    @SubscribeEvent
    public static void hideItemName(RenderGuiOverlayEvent.Pre event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && choosing(player)
                && event.getOverlay().id().equals(VanillaGuiOverlay.ITEM_NAME.id())) {
            event.setCanceled(true);
        }
    }

    /** Tên chòm sao đang trỏ tới: ngay trên hotbar, hoặc trên các thanh máu / giáp khi sinh tồn. */
    private static void drawName(ForgeGui gui, GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !choosing(mc.player)) return;
        Constellation sign = Constellation.byIndex(AstraliteCompassItem.wheelIndex(
                mc.player.getUseItem(), mc.player.getTicksUsingItem()));
        if (mc.options.hideGui) return;
        // cùng công thức vị trí với dòng tên item của Forge
        int y = height - Math.max(Math.max(gui.leftHeight, gui.rightHeight), 59);
        if (mc.gameMode != null && !mc.gameMode.canHurtPlayer()) y += 14;
        WeaponMessageOverlay.clear();
        g.drawCenteredString(mc.font, I18n.get(sign.nameKey()), width / 2, y, sign.color);
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Overlay {
        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("constellation_name",
                    (gui, g, partial, width, height) -> drawName(gui, g, width, height));
        }

        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional event) {
            event.register(CompassItemRenderer.COMPASS);
            event.register(CompassItemRenderer.NEEDLE);
            for (String name : StarModels.CREATURES) {
                event.register(CompassItemRenderer.path("item/weapon/" + name));
            }
        }

        /** Các giá trị mà overrides trong models/item/astralite_compass.json đọc. */
        @SubscribeEvent
        public static void properties(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                Item compass = ModItems.ASTRALITE_COMPASS.get();
                for (var summon : ModItems.ASTRALITE_SUMMONS.values()) properties(summon.get());
                // 0 = la bàn, (thứ tự chòm sao + 1) / 16 = đang là vũ khí
                ItemProperties.register(compass, CompassItemRenderer.path("star_form"),
                        (stack, level, entity, seed) -> AstraliteCompassItem.form(stack) == AstraliteCompassItem.COMPASS
                                ? 0.0F : (Math.floorMod(AstraliteCompassItem.selected(stack),
                                Constellation.values().length) + 1) / 16.0F);
                properties(compass);
            });
        }

        private static void properties(Item item) {
                // Orion: 3 mức kéo, cùng mốc với cung thường
                ItemProperties.register(item, CompassItemRenderer.path("star_pull"),
                        (stack, level, entity, seed) -> {
                            if (entity == null || entity.getUseItem() != stack || !OrionBow.isBow(stack)) return 0.0F;
                            float pull = entity.getTicksUsingItem() / 20.0F;
                            return pull >= 0.9F ? 0.75F : pull >= 0.65F ? 0.5F : 0.25F;
                        });
                // Volans đang xoay: kiếm chĩa dọc theo cánh tay (chỉ góc nhìn thứ ba)
                ItemProperties.register(item, CompassItemRenderer.path("star_spin"),
                        (stack, level, entity, seed) -> entity instanceof Player holder
                                && !(holder == Minecraft.getInstance().player
                                && Minecraft.getInstance().options.getCameraType().isFirstPerson())
                                && VolansTwin.casting(holder)
                                && Constellation.byIndex(AstraliteCompassItem.selected(stack)) == Constellation.VOLANS
                                // 1 = kiếm do VolansSpin vẽ, 2 = ẩn kiếm ở tay gốc
                                ? (VolansSpin.drawing ? 1.0F : 2.0F) : 0.0F);
                // Hydra đang phóng rắn: model không có đầu rắn
                ItemProperties.register(item, CompassItemRenderer.path("star_thrown"),
                        (stack, level, entity, seed) -> AstraliteCompassItem.form(stack) == AstraliteCompassItem.CASTING
                                && Constellation.byIndex(AstraliteCompassItem.selected(stack)) == Constellation.HYDRA
                                ? 1.0F : 0.0F);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.STAR_FX.get(), StarFxRenderer::new);
            event.registerEntityRenderer(ModEntities.STAR_WOLF.get(), StarWolfRenderer::new);
        }
    }
}
