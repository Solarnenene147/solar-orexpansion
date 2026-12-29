package com.orexpansion.forge.client;

import com.orexpansion.forge.Alloys;
import com.orexpansion.forge.ForgeMenu;
import com.orexpansion.forge.ForgeTableBlockEntity;
import com.orexpansion.registry.ModItems;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;

public class ForgeScreen extends TableScreen<ForgeMenu> {

    private Button confirm;
    private long noMaulUntil;

    public ForgeScreen(ForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "weapon_forge");
    }

    @Override
    protected void init() {
        super.init();
        confirm = addRenderableWidget(Button.builder(Component.translatable("gui.orexpansion.forge.confirm"),
                b -> start()).bounds(leftPos + 58, topPos + 58, 60, 18).build());
    }

    private Alloys.Alloy alloy() {
        return Alloys.byIngot(menu.slots.get(1).getItem());
    }

    private boolean ready() {
        return menu.slots.get(0).hasItem() && !menu.slots.get(2).hasItem() && Alloys.weapon(alloy()) != null;
    }

    private boolean hasMaul() {
        return minecraft.player.getOffhandItem().is(ModItems.FERRUMITE_MAUL.get())
                || minecraft.player.getInventory().items.stream().anyMatch(i -> i.is(ModItems.FERRUMITE_MAUL.get()));
    }

    /** Server kiểm tra lại, đóng GUI và mở minigame. */
    private void start() {
        if (!menu.active() && !ready()) return;
        if (!hasMaul()) {
            noMaulUntil = Util.getMillis() + 2000;
            return;
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ForgeMenu.BUTTON_START);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        drawBackground(g);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        confirm.setMessage(Component.translatable(
                menu.active() ? "gui.orexpansion.forge.resume" : "gui.orexpansion.forge.confirm"));
        confirm.active = menu.active() || ready();
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);

        if (Util.getMillis() < noMaulUntil) {
            Component text = Component.translatable("gui.orexpansion.forge.no_maul");
            g.drawString(font, text, leftPos + (imageWidth - font.width(text)) / 2, topPos + 44, 0xC02020, false);
        }
        drawHints(g);
        renderTooltip(g, mouseX, mouseY);
    }

    private void drawHints(GuiGraphics g) {
        hint(g, 0, new ItemStack(ModItems.WEAPON_TEMPLATE.get()));
        List<Alloys.Alloy> options = Arrays.stream(Alloys.ALL).filter(a -> Alloys.weapon(a) != null).toList();
        hint(g, 1, new ItemStack(options.get(cycle(options.size())).ingot()));
        // Ô kết quả: xem trước vũ khí sẽ đúc ra
        if (Alloys.weapon(alloy()) != null) {
            ItemStack result = new ItemStack(Alloys.weapon(alloy()));
            // Mỗi cú đập trúng hiện thêm 1/5 vũ khí
            if (menu.active()) reveal(g, 2, result, menu.hits(), ForgeTableBlockEntity.HITS_NEEDED);
            hint(g, 2, result);
        }
    }
}
