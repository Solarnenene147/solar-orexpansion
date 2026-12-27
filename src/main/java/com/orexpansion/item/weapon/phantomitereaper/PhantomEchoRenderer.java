package com.orexpansion.item.weapon.phantomitereaper;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

public class PhantomEchoRenderer extends EntityRenderer<PhantomEchoEntity> {

    public PhantomEchoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PhantomEchoEntity echo, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (echo.owner() != null
                && echo.level().getPlayerByUUID(echo.owner()) instanceof AbstractClientPlayer owner) {
            PhantomRender.silhouette(owner, pose, buffers, echo.getYRot(), partial,
                    echo.lunging() ? 0.75F : 0.35F, true, echo.lunging());
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(PhantomEchoEntity echo) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
