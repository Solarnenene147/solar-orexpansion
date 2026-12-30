package com.orexpansion.item.weapon.spiritgembell;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Đặt tên linh hồn vừa thu. Enter để trống (hoặc Esc) = giữ tên mob. */
public class SoulNameScreen extends Screen {
    private final BellNetwork.AskName data;
    private EditBox box;

    public SoulNameScreen(BellNetwork.AskName data) {
        super(Component.translatable("gui.orexpansion.spiritgem_bell.name", data.fallback()));
        this.data = data;
    }

    @Override
    protected void init() {
        String typed = box == null ? "" : box.getValue(); // giữ chữ khi đổi cỡ cửa sổ
        box = new EditBox(font, width / 2 - 100, height / 2 - 10, 200, 20, title);
        box.setMaxLength(32);
        box.setValue(typed);
        addRenderableWidget(box);
        setInitialFocus(box);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            BellNetwork.setName(data.soul(), box.getValue());
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void tick() {
        box.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 32, 0xC9A6FF);
        graphics.drawCenteredString(font, Component.translatable("gui.orexpansion.spiritgem_bell.name_hint"),
                width / 2, height / 2 + 18, 0xAAAAAA);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
