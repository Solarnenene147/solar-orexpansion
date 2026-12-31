package com.orexpansion.enchant.table;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vẽ vũ khí nằm giữa bàn và sách trên giá. */
public class RuneTableRenderer implements BlockEntityRenderer<RuneTableBlockEntity> {

    public RuneTableRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(RuneTableBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        float yaw = -be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot() + 180;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-0.5, 0, -0.5);
        // vũ khí: nằm phẳng giữa mặt bàn
        draw(be, be.weapon(), pose, buffers, light, overlay, 8, 13.8F, 8, 90, 0.55F);
        // sách: tựa trên giá góc sau
        draw(be, be.book(), pose, buffers, light, overlay, 3.5F, 19, 13, 20, 0.5F);
        pose.popPose();
    }

    private static void draw(RuneTableBlockEntity be, ItemStack stack, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay, float x, float y, float z, float tilt, float scale) {
        if (stack.isEmpty()) return;
        pose.pushPose();
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay,
                pose, buffers, be.getLevel(), 0);
        pose.popPose();
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModForge.RUNE_TABLE_BE.get(), RuneTableRenderer::new);
        }
    }
}
