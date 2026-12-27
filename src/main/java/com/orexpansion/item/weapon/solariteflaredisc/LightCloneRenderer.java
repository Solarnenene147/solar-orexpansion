package com.orexpansion.item.weapon.solariteflaredisc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** Skin người chơi, phủ trắng và bán trong suốt. */
public class LightCloneRenderer extends LivingEntityRenderer<LightCloneEntity, PlayerModel<LightCloneEntity>> {
    private final PlayerModel<LightCloneEntity> wide;
    private final PlayerModel<LightCloneEntity> slim;

    public LightCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.0F);
        this.wide = this.model;
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    private static PlayerInfo info(UUID id) {
        var connection = Minecraft.getInstance().getConnection();
        return connection == null || id == null ? null : connection.getPlayerInfo(id);
    }

    @Override
    public ResourceLocation getTextureLocation(LightCloneEntity entity) {
        PlayerInfo info = info(entity.owner());
        if (info != null) return info.getSkinLocation();
        return DefaultPlayerSkin.getDefaultSkin(entity.owner() == null ? entity.getUUID() : entity.owner());
    }

    @Override
    public void render(LightCloneEntity entity, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        PlayerInfo info = info(entity.owner());
        this.model = info != null && "slim".equals(info.getModelName()) ? slim : wide;
        super.render(entity, yaw, partial, pose, type -> new Faded(buffers.getBuffer(type)), 0xF000F0);
    }

    @Override
    protected RenderType getRenderType(LightCloneEntity entity, boolean visible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(getTextureLocation(entity));
    }

    @Override
    protected float getWhiteOverlayProgress(LightCloneEntity entity, float partial) {
        return 0.85F;
    }

    @Override
    protected void scale(LightCloneEntity entity, PoseStack pose, float partial) {
        pose.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    protected boolean shouldShowName(LightCloneEntity entity) {
        return false;
    }

    private record Faded(VertexConsumer to) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { to.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { to.color(r, g, b, a * 160 / 255); return this; }
        @Override public VertexConsumer uv(float u, float v) { to.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { to.overlayCoords(u, v); return this; }
        @Override public VertexConsumer uv2(int u, int v) { to.uv2(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { to.normal(x, y, z); return this; }
        @Override public void endVertex() { to.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { to.defaultColor(r, g, b, a); }
        @Override public void unsetDefaultColor() { to.unsetDefaultColor(); }
    }
}
