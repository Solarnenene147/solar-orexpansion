package com.orexpansion.item.weapon.electrumorbit;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.client.model.data.ModelData;

/** Vẽ khối băng trong suốt vừa với kích thước mục tiêu. */
public class IceShellRenderer extends EntityRenderer<IceShellEntity> {

    private final BlockRenderDispatcher blocks;

    public IceShellRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(IceShellEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        LivingEntity target = entity.target();
        if (target == null) return;
        float width = target.getBbWidth() + 0.3F;
        float height = target.getBbHeight() + 0.2F;

        if (entity.isSpiked()) {
            pose.pushPose();
            pose.scale(width, height, width);
            com.orexpansion.client.mesh.MeshDrawer.draw(
                    com.orexpansion.client.mesh.ProjectileMeshes.ICE_CLUSTER, pose, buffer, light);
            pose.popPose();
        }

        pose.pushPose();
        pose.translate(-width / 2, 0.0, -width / 2);
        pose.scale(width, height, width);
        blocks.renderSingleBlock(Blocks.ICE.defaultBlockState(), pose, buffer, light,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, Sheets.translucentCullBlockSheet());
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(IceShellEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
