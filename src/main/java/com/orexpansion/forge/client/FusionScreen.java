package com.orexpansion.forge.client;

import com.orexpansion.forge.Alloys;
import com.orexpansion.forge.FusionMenu;
import com.orexpansion.forge.FusionTableBlockEntity;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FusionScreen extends TableScreen<FusionMenu> {

    private static final int TANK_X = 80, TANK_Y = 26, TANK_W = 16, TANK_H = 40;

    public FusionScreen(FusionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "fusion_table");
    }

    private Alloys.Alloy alloy() {
        return Alloys.match(menu.slots.get(0).getItem(), menu.slots.get(1).getItem());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        drawBackground(g);

        // Lava động trong ống, vạch chia mỗi 1000 mB
        int filled = Mth.ceil((float) TANK_H * menu.lava() / FusionTableBlockEntity.CAPACITY);
        if (filled > 0) drawLava(g, x + TANK_X, y + TANK_Y + TANK_H - filled, TANK_W, filled);
        for (int i = 1; i < FusionTableBlockEntity.CAPACITY / 1000; i++) {
            int ly = y + TANK_Y + TANK_H - i * TANK_H * 1000 / FusionTableBlockEntity.CAPACITY;
            g.fill(x + TANK_X, ly, x + TANK_X + (i % 2 == 0 ? 8 : 5), ly + 1, 0xFFB8B8C8);
        }

        drawStreams(g, x, y);
    }

    private void drawLava(GuiGraphics g, int x, int y, int w, int h) {
        TextureAtlasSprite sprite = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(IClientFluidTypeExtensions.of(Fluids.LAVA).getStillTexture());
        g.enableScissor(x, y, x + w, y + h);
        for (int ty = y + h - 16; ty > y - 16; ty -= 16) g.blit(x, ty, 0, w, 16, sprite);
        g.disableScissor();
    }

    /**
     * Hai dòng kim loại: đi xuống từ ô nguyên liệu, chảy ngang vào giữa rồi rót xuống khuôn.
     * 15% thời gian đầu là đầu dòng chảy tới, sau đó chảy liên tục và khuôn đầy dần.
     */
    private void drawStreams(GuiGraphics g, int x, int y) {
        Alloys.Alloy alloy = alloy();
        int progress = menu.progress();
        if (alloy == null || progress <= 0) return;

        float done = Mth.clamp((float) progress / alloy.ticks(), 0, 1);
        float head = Mth.clamp(done / 0.15F, 0, 1);
        // Nguyên liệu a/b có thể nằm ở bên nào cũng được
        boolean swapped = Alloys.Base.of(menu.slots.get(0).getItem()) != alloy.a();
        int leftColor = swapped ? alloy.b().color : alloy.a().color;
        int rightColor = swapped ? alloy.a().color : alloy.b().color;

        stream(g, x + 33, y + 40, 1, leftColor, head);
        stream(g, x + 141, y + 40, -1, rightColor, head);

        if (head >= 1) {
            int mixed = mix(leftColor, rightColor);
            g.fill(x + 85, y + 80, x + 91, y + 86, 0xFF000000 | mixed);
            // Khuôn đầy dần
            int level = (int) (16 * (done - 0.15F) / 0.85F);
            g.fill(x + 80, y + 102 - level, x + 96, y + 102, 0xC0000000 | mixed);
        }
    }

    /** Vẽ từng ô 2x2 dọc theo đường đi, có gợn sáng chạy theo dòng. */
    private void stream(GuiGraphics g, int startX, int startY, int dir, int color, float head) {
        int down = 40, across = 52;
        int length = (int) ((down + across) * head);
        int phase = (int) (Util.getMillis() / 60 % 8);
        for (int i = 0; i < length; i += 2) {
            int px = i < down ? startX : startX + dir * (i - down);
            int py = i < down ? startY + i : startY + down;
            boolean shine = Math.floorMod(i / 2 - phase, 8) < 2;
            g.fill(px, py, px + 2, py + 2, 0xFF000000 | (shine ? mix(color, 0xFFFFFF) : color));
        }
    }

    private static int mix(int a, int b) {
        return ((a & 0xFEFEFE) >> 1) + ((b & 0xFEFEFE) >> 1);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);

        centered(g, Component.translatable("gui.orexpansion.fusion.lava_label"), 16);
        centered(g, Component.translatable("gui.orexpansion.fusion.amount",
                menu.lava(), FusionTableBlockEntity.CAPACITY), 69);

        Alloys.Alloy alloy = alloy();
        if (alloy != null) {
            String tier = "T" + alloy.tier();
            g.drawString(font, tier, leftPos + imageWidth - 8 - font.width(tier), topPos + 6, textColor(), false);
            if (menu.lava() < alloy.lava()) {
                g.drawString(font, Component.translatable("gui.orexpansion.fusion.need_lava", alloy.lava()),
                        leftPos + 100, topPos + 90, 0xE05050, false);
            } else if (menu.progress() > 0) {
                int seconds = (alloy.ticks() - menu.progress() + 19) / 20;
                g.drawString(font, seconds + "s", leftPos + 102, topPos + 90, textColor(), false);
            }
        }
        drawHints(g);
        renderTooltip(g, mouseX, mouseY);
    }

    private void centered(GuiGraphics g, Component text, int y) {
        g.drawString(font, text, leftPos + TANK_X + TANK_W / 2 - font.width(text) / 2, topPos + y,
                textColor(), false);
    }

    private void drawHints(GuiGraphics g) {
        Alloys.Base left = Alloys.Base.of(menu.slots.get(0).getItem());
        Alloys.Base right = Alloys.Base.of(menu.slots.get(1).getItem());
        hint(g, 0, material(right, 0));
        hint(g, 1, material(left, 1));

        Alloys.Alloy alloy = alloy();
        if (alloy == null) {
            List<Alloys.Alloy> possible = Arrays.stream(Alloys.ALL)
                    .filter(x -> (left == null || x.a() == left || x.b() == left)
                            && (right == null || x.a() == right || x.b() == right)).toList();
            if (!possible.isEmpty()) alloy = possible.get(cycle(possible.size()));
        }
        if (alloy != null) hint(g, 2, new ItemStack(alloy.ingot()));
    }

    /** Nguyên liệu gợi ý, bỏ qua loại đã nằm ở ô bên kia. */
    private ItemStack material(Alloys.Base other, int offset) {
        List<Alloys.Base> options = new ArrayList<>(List.of(Alloys.Base.values()));
        if (other != null) options.remove(other);
        return new ItemStack(options.get((cycle(options.size()) + offset) % options.size()).item());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && !menu.getCarried().isEmpty()
                && isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, FusionMenu.BUTTON_TANK);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
