package com.orexpansion.item.weapon.voltaitedisc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Đĩa 3D xoay tròn liên tục trên tay (góc nhìn thứ nhất, thứ ba và Punchy!). */
public class VoltaiteDiscItemRenderer extends BlockEntityWithoutLevelRenderer {

    public static final ResourceLocation MODEL = new ResourceLocation(
            OrExpansion.MOD_ID, "item/weapon/voltaite_disc/model_3d");
    /** Thời gian quay hết một vòng (ms). */
    private static final long SPIN_MS = 900L;

    public VoltaiteDiscItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        // Đang bay: tay trống ở mọi góc nhìn (GUI / rơi đất dùng icon 2D nên không đi qua đây).
        if (stack.hasTag() && stack.getTag().hasUUID(VoltaiteDiscItem.OUT)) return;
        float angle = (Util.getMillis() % SPIN_MS) * 360.0F / SPIN_MS;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        draw(stack, pose, buffers, light, overlay);
        pose.popPose();
    }

    static void draw(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(MODEL);
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, model);
    }
}
