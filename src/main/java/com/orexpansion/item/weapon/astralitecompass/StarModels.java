package com.orexpansion.item.weapon.astralitecompass;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.model.data.ModelData;

/**
 * Vẽ model Blockbench (models/item/weapon/astralite_(tên chòm sao)/) cho sinh vật triệu hồi.
 * Gốc xoay của model là điểm (8, 8, 8) trong Blockbench.
 */
final class StarModels {

    /** Tên các model phải đăng ký thêm (xem CompassClient). */
    static final String[] CREATURES = {
            "astralite_corvus/raven_body", "astralite_corvus/raven_wing", "astralite_hydra/snake_head",
            "astralite_lupus/wolf_body", "astralite_lupus/wolf_leg", "astralite_lupus/wolf_tail"
    };

    static void draw(PoseStack pose, MultiBufferSource buffers, String name) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(CompassItemRenderer.path("item/weapon/" + name));
        pose.pushPose();
        pose.translate(-0.5, -0.5, -0.5);
        mc.getBlockRenderer().getModelRenderer().renderModel(
                pose.last(),
                buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS)),
                null, model, 1.0F, 1.0F, 1.0F,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                ModelData.EMPTY, null);
        pose.popPose();
    }

    private StarModels() {}
}
