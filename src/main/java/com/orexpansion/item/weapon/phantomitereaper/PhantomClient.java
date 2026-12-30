package com.orexpansion.item.weapon.phantomitereaper;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEntities;
import com.orexpansion.registry.ModItems;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Phím bấm, di chuyển xuyên tường và hình ảnh của Phantomite Reaper (client). */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT)
public final class PhantomClient {

    private static final double POSSESS_RANGE = 8.0;

    private record State(int mode, long end, int target) {}

    private static final Map<Integer, State> STATES = new HashMap<>();
    private static CameraType savedCamera;

    private PhantomClient() {}

    static void receive(int entity, int mode, int ticks, int target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (mode == PhantomNetwork.NONE) STATES.remove(entity);
        else STATES.put(entity, new State(mode, mc.level.getGameTime() + ticks + 20, target));
        if (entity != mc.player.getId()) return;
        if (mode == PhantomNetwork.POSSESSING) {
            savedCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (savedCamera != null) {
            mc.options.setCameraType(savedCamera);
            savedCamera = null;
        }
        if (mode == PhantomNetwork.NONE) {
            mc.player.noPhysics = false;
            mc.player.setForcedPose(null);
        }
    }

    private static State state(Entity e) {
        State s = e == null ? null : STATES.get(e.getId());
        return s != null && e.level().getGameTime() < s.end ? s : null;
    }

    private static int mode(Entity e) {
        State s = state(e);
        return s == null ? PhantomNetwork.NONE : s.mode;
    }

    @SubscribeEvent
    public static void onUseKey(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isUseItem() || player == null || event.getHand() != InteractionHand.MAIN_HAND) return;
        int type, target = 0;
        if (mode(player) == PhantomNetwork.POSSESSING) {
            type = PhantomNetwork.EXIT;
        } else {
            if (!player.getMainHandItem().is(ModItems.PHANTOMITE_REAPER.get())) return;
            if (player.isShiftKeyDown()) {
                type = PhantomNetwork.TOGGLE_PHANTOM;
            } else {
                Entity hit = aimed(player);
                if (hit == null) return;
                type = PhantomNetwork.POSSESS;
                target = hit.getId();
            }
        }
        PhantomNetwork.action(type, target);
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    private static Entity aimed(LocalPlayer player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(POSSESS_RANGE));
        Vec3 end = player.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, from, end,
                new AABB(from, end).inflate(1.0),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(), from.distanceToSqr(end));
        return hit == null ? null : hit.getEntity();
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Player player) || !player.level().isClientSide) return;
        State s = state(player);
        if (s == null) return;
        if (s.mode == PhantomNetwork.PHANTOM) {
            // đi bộ, xuyên tường ngang, không xuyên sàn (chỉ người chơi này tự mô phỏng chuyển động của mình)
            if (player instanceof LocalPlayer) PhantomWalk.tick(player);
            return;
        }
        player.noPhysics = true;
        player.setOnGround(false);
        player.setForcedPose(Pose.STANDING);
        player.fallDistance = 0;
        if (player instanceof LocalPlayer local) {
            local.getAbilities().flying = true;
            Entity target = s.mode == PhantomNetwork.POSSESSING ? player.level().getEntity(s.target) : null;
            if (target != null) {
                player.setPos(target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ());
                player.setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    @SubscribeEvent
    public static void onMoveInput(MovementInputUpdateEvent event) {
        if (mode(event.getEntity()) != PhantomNetwork.POSSESSING) return;
        event.getInput().leftImpulse = 0;
        event.getInput().forwardImpulse = 0;
        event.getInput().jumping = false;
        event.getInput().shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        int mode = mode(player);
        if (mode == PhantomNetwork.NONE) return;
        event.setCanceled(true);
        if (mode == PhantomNetwork.PHANTOM) {
            float partial = event.getPartialTick();
            float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
            PhantomRender.silhouette(player, event.getPoseStack(), event.getMultiBufferSource(),
                    yaw, partial, 0.55F, false, false);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (mode(Minecraft.getInstance().player) == PhantomNetwork.POSSESSING) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlockOverlay(RenderBlockScreenEffectEvent event) {
        if (mode(event.getPlayer()) != PhantomNetwork.NONE) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Pre event) {
        if (mode(Minecraft.getInstance().player) == PhantomNetwork.NONE) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight(), band = h / 4;
        g.fill(0, 0, w, h, 0x22200838);
        g.fillGradient(0, 0, w, band, 0x99260A45, 0x00260A45);
        g.fillGradient(0, h - band, w, h, 0x00260A45, 0x99260A45);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        STATES.clear();
        savedCamera = null;
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Renderers {
        @SubscribeEvent
        public static void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.PHANTOM_ECHO.get(), PhantomEchoRenderer::new);
        }
    }
}
