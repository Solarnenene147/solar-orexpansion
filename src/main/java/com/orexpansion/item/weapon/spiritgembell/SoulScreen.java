package com.orexpansion.item.weapon.spiritgembell;

import com.orexpansion.item.weapon.spiritgembell.BellNetwork;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class SoulScreen extends Screen {
    private final BellNetwork.Open data;

    public SoulScreen(BellNetwork.Open data) {
        super(data.replace()
                ? Component.translatable("gui.orexpansion.spiritgem_bell.replace", data.incoming())
                : Component.translatable("gui.orexpansion.spiritgem_bell.select"));
        this.data = data;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 70;
        for (int i = 0; i < data.names().size(); i++) {
            int index = i;
            MutableComponent label = data.names().get(i).copy();
            if (data.seconds().get(i) > 0) label.append(" (" + data.seconds().get(i) + "s)");
            if (!data.replace() && i == data.selected()) label = Component.literal("> ").append(label);
            addRenderableWidget(Button.builder(label, b -> {
                BellNetwork.choose(data.replace(), index);
                onClose();
            }).bounds(x, y + i * 24, 200, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable(data.replace()
                        ? "gui.orexpansion.spiritgem_bell.discard" : "gui.done"), b -> onClose())
                .bounds(x, y + data.names().size() * 24 + 6, 200, 20).build());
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
