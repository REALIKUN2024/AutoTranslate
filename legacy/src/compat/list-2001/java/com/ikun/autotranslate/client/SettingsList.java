package com.ikun.autotranslate.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;

import java.util.List;

final class SettingsList<R extends SettingsRow<R>> extends ObjectSelectionList<R> {
    private final int left;

    SettingsList(Minecraft minecraft, int width, int height, int x, int top, int itemHeight) {
        super(minecraft, width, height, top, top + height, itemHeight);
        this.setLeftPos(x);
        this.left = x;
    }

    @Override
    public int getRowWidth() {
        return this.width - 24;
    }

    @Override
    protected int getScrollbarPosition() {
        return this.left + this.width - 6;
    }

    void setRows(List<R> rows) {
        this.replaceEntries(rows);
    }
}
