package com.orexpansion.relic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Kiếm rỉ cắm mũi xuống đá. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class SwordStoneRenderer implements BlockEntityRenderer<SwordStoneBlockEntity> {

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(RelicRegistry.SWORD_STONE_BE.get(), context -> new SwordStoneRenderer());
    }

    @Override
    public void render(SwordStoneBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffer,
                       int light, int overlay) {
        if (be.getLevel() == null || !be.getBlockState().getValue(SwordStoneBlock.HAS_SWORD)) return;
        int above = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
        pose.pushPose();
        pose.translate(0.5, 1.275, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(20));
        pose.mulPose(Axis.ZP.rotationDegrees(180)); // mũi kiếm quay xuống
        pose.scale(0.75F, 0.75F, 0.75F);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(ModItems.RUSTED_EXCALIBUR.get()),
                ItemDisplayContext.NONE, above, OverlayTexture.NO_OVERLAY, pose, buffer, be.getLevel(), 0);
        pose.popPose();
    }
}
