package com.orexpansion.item.weapon.mithrilblades;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orexpansion.OrExpansion;
import com.orexpansion.client.render.HitAnim;
import com.orexpansion.registry.ModItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class MithrilBladeRenderer extends EntityRenderer<MithrilBladeEntity> {

    public static final ResourceLocation MODEL = new ResourceLocation(
            OrExpansion.MOD_ID, "item/weapon/mithril_thousands_blades/blade");

    public MithrilBladeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MithrilBladeEntity blade, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        Player owner = blade.owner();
        if (owner == null) return;

        pose.pushPose();
        if (blade.docked()) {
            // Bám theo chủ từng khung hình.
            float bodyYaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot);
            Vec3 home = MithrilBladeEntity.home(owner.getPosition(partialTick), bodyYaw, blade.slot());
            double bob = Math.sin((blade.tickCount + partialTick) * 0.1 + blade.slot() * 1.3) * 0.05;
            Vec3 offset = home.add(0, bob, 0).subtract(blade.getPosition(partialTick));
            pose.translate(offset.x, offset.y, offset.z);
        }
        pose.mulPose(blade.rotation(partialTick));
        pose.scale(0.8F, 0.8F, 0.8F);
        HitAnim.shake(pose, blade.hurtTime, partialTick);
        boolean broken = blade.state() == MithrilBladeEntity.RETURNING;
        if (broken) pose.mulPose(Axis.YP.rotationDegrees((blade.tickCount + partialTick) * 40.0F));

        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(MODEL);
        if (broken || blade.hurtTime > 0) HitAnim.drawRed(model, pose, buffers, light);
        else mc.getItemRenderer().render(new ItemStack(ModItems.MITHRIL_THOUSANDS_BLADES.get()), ItemDisplayContext.NONE,
                false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MithrilBladeEntity blade) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
