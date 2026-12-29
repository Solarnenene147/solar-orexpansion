package com.orexpansion.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.forge.Alloys;
import com.orexpansion.forge.ForgeTableBlock;
import com.orexpansion.forge.ForgeTableBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;

/**
 * Bàn trống thì trơn. Có template: trải blueprint. Có thêm ingot: ingot bên trái.
 * Đang rèn: vũ khí hiện dần theo số cú đập; rèn xong thì nảy ra ngoài.
 */
public class ForgeTableRenderer implements BlockEntityRenderer<ForgeTableBlockEntity> {

    static final ResourceLocation BLUEPRINT = new ResourceLocation(OrExpansion.MOD_ID, "block/forge_blueprint");

    public ForgeTableRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ForgeTableBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffer,
                       int light, int overlay) {
        if (be.getLevel() == null) return;
        int above = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
        ItemStack template = be.items.getStackInSlot(ForgeTableBlockEntity.TEMPLATE);
        ItemStack ingot = be.items.getStackInSlot(ForgeTableBlockEntity.INGOT);

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        // Sau khi xoay: +Z hướng về người chơi, +X là bên phải của họ
        pose.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(ForgeTableBlock.FACING).toYRot()));
        pose.translate(-0.5, 0, -0.5);
        if (!template.isEmpty()) {
            model(BLUEPRINT, pose, buffer, above);
        }
        if (!ingot.isEmpty()) lay(be, ingot, 0.22, 0.30F, pose, buffer, above);
        Item weapon = Alloys.weapon(Alloys.byIngot(ingot));
        if (weapon != null && !template.isEmpty() && be.hits() > 0) {
            reveal(be, new ItemStack(weapon), be.hits() / (float) ForgeTableBlockEntity.HITS_NEEDED,
                    pose, buffer, above);
        }
        pose.popPose();

        if (weapon != null && !template.isEmpty() && !ForgeMinigameClient.isForging(be.getBlockPos())) {
            label(be, Component.translatable("gui.orexpansion.forge.use_maul"), pose, buffer);
        }
    }

    private void model(ResourceLocation id, PoseStack pose, MultiBufferSource buffer, int light) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffer.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1, 1, 1, light,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
    }

    private void lay(ForgeTableBlockEntity be, ItemStack stack, double x, float scale, PoseStack pose,
                     MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.translate(x, 14.1 / 16 + scale / 32, 0.56);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GUI, light,
                OverlayTexture.NO_OVERLAY, pose, buffer, be.getLevel(), 0);
        pose.popPose();
    }

    /** Vũ khí hiện dần trên mặt bàn: mỗi cú đập trúng lộ thêm 1/5 icon, tính từ dưới lên. */
    private void reveal(ForgeTableBlockEntity be, ItemStack weapon, float shown, PoseStack pose,
                        MultiBufferSource buffer, int light) {
        BakedModel icon = Minecraft.getInstance().getItemRenderer().getModel(weapon, be.getLevel(), null, 0)
                .applyTransform(ItemDisplayContext.GUI, new PoseStack(), false);
        TextureAtlasSprite sprite = icon.getParticleIcon(ModelData.EMPTY);

        float size = 0.6F, x0 = 0.5F - size / 2, x1 = 0.5F + size / 2;
        float near = 0.56F + size / 2, far = near - size * shown;
        float y = 14.2F / 16;
        float u0 = sprite.getU(0), u1 = sprite.getU(16);
        float vNear = sprite.getV(16), vFar = sprite.getV(16 - 16 * shown);

        VertexConsumer out = buffer.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        vertex(out, pose, x0, y, far, u0, vFar, light);
        vertex(out, pose, x0, y, near, u0, vNear, light);
        vertex(out, pose, x1, y, near, u1, vNear, light);
        vertex(out, pose, x1, y, far, u1, vFar, light);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, float x, float y, float z,
                               float u, float v, int light) {
        out.vertex(pose.last().pose(), x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(pose.last().normal(), 0, 1, 0).endVertex();
    }

    /** Dòng chữ nổi phía trên bàn, luôn quay về phía người xem. */
    private void label(ForgeTableBlockEntity be, Component text, PoseStack pose, MultiBufferSource buffer) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(be.getBlockPos().getCenter()) > 64) return;
        pose.pushPose();
        pose.translate(0.5, 1.45, 0.5);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.018F, -0.018F, 0.018F);
        mc.font.drawInBatch(text, -mc.font.width(text) / 2.0F, 0, 0xFFFFB63D, false, pose.last().pose(),
                buffer, Font.DisplayMode.NORMAL, 0x80000000, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}

