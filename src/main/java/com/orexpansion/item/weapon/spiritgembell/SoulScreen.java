package com.orexpansion.item.weapon.spiritgembell;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Chuông đầy: chọn linh hồn bị thay. */
public class SoulScreen extends Screen {
    private final BellNetwork.Open data;

    public SoulScreen(BellNetwork.Open data) {
        super(Component.translatable("gui.orexpansion.spiritgem_bell.replace", data.incoming()));
        this.data = data;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 70;
        for (int i = 0; i < data.names().size(); i++) {
            int index = i;
            addRenderableWidget(Button.builder(data.names().get(i), b -> {
                onClose();
                BellNetwork.choose(index);
            }).bounds(x, y + i * 24, 200, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.orexpansion.spiritgem_bell.discard"),
                b -> onClose()).bounds(x, y + data.names().size() * 24 + 6, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 90, 0xC9A6FF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
