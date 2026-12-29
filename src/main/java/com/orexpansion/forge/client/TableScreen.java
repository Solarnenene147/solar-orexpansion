package com.orexpansion.forge.client;

import com.orexpansion.OrExpansion;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.util.Mth;
import net.minecraftforge.client.model.data.ModelData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.orexpansion.forge.TableMenu;

/**
 * Nền GUI lấy từ textures/gui, màu chữ và màu ô lấy từ file lang,
 * nhờ vậy resource pack đổi được toàn bộ giao diện.
 */
abstract class TableScreen<T extends TableMenu> extends AbstractContainerScreen<T> {

    private final ResourceLocation background;

    TableScreen(T menu, Inventory inventory, Component title, String texture) {
        super(menu, inventory, title);
        background = new ResourceLocation(OrExpansion.MOD_ID, "textures/gui/" + texture + ".png");
        imageHeight = 190;
        inventoryLabelY = 97;
    }

    static int color(String key, int fallback) {
        try {
            return Integer.parseInt(I18n.get(key), 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    int textColor() {
        return color("gui.orexpansion.text_color", 0x404040);
    }

    void drawBackground(GuiGraphics g) {
        g.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, textColor(), false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, textColor(), false);
    }

    /** Đổi món gợi ý mỗi giây. */
    static int cycle(int size) {
        return (int) (Util.getMillis() / 1000 % size);
    }

    /** Gợi ý: chỉ viền xám nhạt theo hình icon, bên trong trong suốt, không nhấp nháy. */
    void hint(GuiGraphics g, int slotIndex, ItemStack stack) {
        Slot slot = menu.slots.get(slotIndex);
        if (slot.hasItem() || stack.isEmpty()) return;
        int x = leftPos + slot.x, y = topPos + slot.y;
        SpriteContents icon = icon(stack);
        int color = 0xFF000000 | color("gui.orexpansion.hint_color", 0xC4C4C4);
        for (int px = 0; px < 16; px++) {
            for (int py = 0; py < 16; py++) {
                if (solid(icon, px, py) && !(solid(icon, px - 1, py) && solid(icon, px + 1, py)
                        && solid(icon, px, py - 1) && solid(icon, px, py + 1))) {
                    g.fill(x + px, y + py, x + px + 1, y + py + 1, color);
                }
            }
        }
    }

    /** Hiện dần hình thật của món từ dưới lên: done/total chiều cao phần có hình. */
    void reveal(GuiGraphics g, int slotIndex, ItemStack stack, int done, int total) {
        Slot slot = menu.slots.get(slotIndex);
        if (slot.hasItem() || stack.isEmpty() || done <= 0) return;
        SpriteContents icon = icon(stack);
        int top = 16, bottom = 0;
        for (int px = 0; px < 16; px++) {
            for (int py = 0; py < 16; py++) {
                if (solid(icon, px, py)) {
                    top = Math.min(top, py);
                    bottom = Math.max(bottom, py + 1);
                }
            }
        }
        if (bottom <= top) return;
        int x = leftPos + slot.x, y = topPos + slot.y;
        int from = bottom - Mth.ceil((float) (bottom - top) * done / total);
        g.enableScissor(x, y + from, x + 16, y + 16);
        g.renderFakeItem(stack, x, y);
        g.disableScissor();
    }

    private SpriteContents icon(ItemStack stack) {
        return minecraft.getItemRenderer().getModel(stack, minecraft.level, null, 0)
                .applyTransform(ItemDisplayContext.GUI, new PoseStack(), false)
                .getParticleIcon(ModelData.EMPTY).contents();
    }

    /** Điểm (px, py) trên lưới 16x16 có nằm trong hình không. */
    private static boolean solid(SpriteContents icon, int px, int py) {
        if (px < 0 || py < 0 || px > 15 || py > 15) return false;
        return !icon.isTransparent(0, (px * icon.width() + icon.width() / 2) / 16,
                (py * icon.height() + icon.height() / 2) / 16);
    }
}
