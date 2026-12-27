package com.orexpansion.item.weapon.crysteelscythe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;

/** Vẽ các mầm thạch anh tím mọc trên cơ thể mục tiêu, mỗi stack thêm 2 mầm. */
public class CrystalGrowthRenderer extends EntityRenderer<CrystalGrowthEntity> {

    // {góc quanh người, độ cao theo tỉ lệ thân}
    private static final float[][] SPOTS = {
        {20, 0.62F}, {200, 0.55F}, {110, 0.75F}, {290, 0.40F}, {340, 0.30F},
        {160, 0.35F}, {70, 0.45F}, {250, 0.70F}, {0, 0.82F}, {180, 0.80F}
    };

    private final BlockRenderDispatcher blocks;

    public CrystalGrowthRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(CrystalGrowthEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffer, int light) {
        LivingEntity target = entity.target();
        if (target == null) return;
        int stacks = entity.stacks();
        boolean frozen = stacks >= CrystalGrowthEntity.MAX_STACKS;

        // Bám theo vị trí nội suy của mục tiêu để không bị giật
        Vec3 offset = target.getPosition(partialTick).subtract(entity.getPosition(partialTick));
        float bodyYaw = Mth.rotLerp(partialTick, target.yBodyRotO, target.yBodyRot);
        float width = target.getBbWidth();
        float height = target.getBbHeight();
        float size = Mth.clamp(width, 0.45F, 1.6F) * 0.8F;

        pose.pushPose();
        pose.translate(offset.x, offset.y, offset.z);
        pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));

        for (int i = 0; i < Math.min(SPOTS.length, stacks * 2); i++) {
            Block block = frozen ? (i % 2 == 0 ? Blocks.AMETHYST_CLUSTER : Blocks.LARGE_AMETHYST_BUD)
                    : stacks >= 3 ? Blocks.MEDIUM_AMETHYST_BUD : Blocks.SMALL_AMETHYST_BUD;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(SPOTS[i][0]));
            pose.translate(0.0, height * SPOTS[i][1], width * 0.35);
            pose.mulPose(Axis.XP.rotationDegrees(75.0F)); // chĩa ra ngoài, hơi hướng lên
            bud(pose, buffer, light, block, size);
            pose.popPose();
        }
        if (frozen) {
            pose.pushPose();
            pose.translate(0.0, height - 0.1, 0.0);
            bud(pose, buffer, light, Blocks.AMETHYST_CLUSTER, size);
            pose.popPose();
        }
        pose.popPose();
    }

    private void bud(PoseStack pose, MultiBufferSource buffer, int light, Block block, float size) {
        pose.scale(size, size, size);
        pose.translate(-0.5, 0.0, -0.5);
        blocks.renderSingleBlock(block.defaultBlockState(), pose, buffer, light,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, Sheets.cutoutBlockSheet());
    }

    @Override
    public ResourceLocation getTextureLocation(CrystalGrowthEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
