package com.ikun.autotranslate.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.ObjectSelectionList;

abstract class SettingsRow<R extends SettingsRow<R>> extends ObjectSelectionList.Entry<R> {
    abstract void activate();
    abstract void drawRow(GuiGraphics graphics, int top, int left, int width);

    @Override
    public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
        drawRow(graphics, getContentY(), getContentX(), getContentWidth());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        activate();
        return true;
    }
}
