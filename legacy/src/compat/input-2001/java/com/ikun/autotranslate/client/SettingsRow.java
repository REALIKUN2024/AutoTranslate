package com.ikun.autotranslate.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;

abstract class SettingsRow<R extends SettingsRow<R>> extends ObjectSelectionList.Entry<R> {
    abstract void activate();
    abstract void drawRow(GuiGraphics graphics, int top, int left, int width);

    @Override
    public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                       int mouseX, int mouseY, boolean hovered, float partialTick) {
        drawRow(graphics, top, left, width);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        activate();
        return true;
    }
}
