package com.ikun.autotranslate.client;

import com.ikun.autotranslate.translation.FileTranslationCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Searchable cache list using Minecraft's native selection list with scrollbar and clipping. */
public final class CacheEntriesScreen extends Screen {
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_HINT = 0xB0B0B0;
    private static final int COLOR_OFF = 0x777777;
    private static final int ROW_HEIGHT = 36;

    private final Screen parent;
    private EditBox searchBox;
    private CacheList list;
    private int left;
    private int contentWidth;

    public CacheEntriesScreen(Screen parent) {
        super(Component.literal("Auto Translate - 缓存条目"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.contentWidth = Math.min(420, this.width - 24);
        this.left = (this.width - this.contentWidth) / 2;
        this.searchBox = new EditBox(this.font, this.left, 30, this.contentWidth, 20, Component.literal("搜索缓存"));
        this.searchBox.setMaxLength(100);
        this.searchBox.setHint(Component.literal("搜索原文或译文..."));
        this.searchBox.setResponder(value -> this.refreshList());
        this.addRenderableWidget(this.searchBox);

        int listHeight = Math.max(44, this.height - 58 - 38);
        this.list = new CacheList(this.minecraft, this.contentWidth, listHeight,
                this.left, 58, 58 + listHeight, ROW_HEIGHT);
        this.addRenderableWidget(this.list);
        this.addRenderableWidget(Button.builder(Component.literal("返回"), button -> this.onClose())
                .bounds(this.left, this.height - 30, this.contentWidth, 20).build());
        this.refreshList();
    }

    private void refreshList() {
        if (this.list == null) {
            return;
        }
        String query = this.searchBox == null ? "" : this.searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<CacheRow> rows = new ArrayList<>();
        for (FileTranslationCache.CacheEntry entry : ClientTranslationRuntime.cacheEntries()) {
            if (query.isEmpty() || entry.source().toLowerCase(Locale.ROOT).contains(query)
                    || entry.translation().toLowerCase(Locale.ROOT).contains(query)) {
                rows.add(new CacheRow(entry.source(), entry.translation(), entry.enabled()));
            }
        }
        this.list.setRows(rows);
    }

    private String fit(String text, int width) {
        String line = text == null ? "" : text.replace('\n', ' ').replace('\r', ' ');
        if (this.font.width(line) <= width) {
            return line;
        }
        return this.font.plainSubstrByWidth(line, Math.max(8, width - 8)) + "…";
    }

    private void toggle(String source, boolean enabled) {
        ClientTranslationRuntime.setCacheEntryEnabled(source, !enabled);
        this.refreshList();
    }

    private final class CacheList extends ObjectSelectionList<CacheRow> {
        private int listLeft; private int listTop; private int listBottom;
        CacheList(Minecraft minecraft, int width, int height, int x, int y0, int y1, int itemHeight) {
            super(minecraft, width, height, y0, y1, itemHeight);
            this.setLeftPos(x);
            this.listLeft = x; this.listTop = y0; this.listBottom = y1;
        }

        @Override
        public int getRowWidth() {
            return this.width - 24;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.listLeft + this.width - 6;
        }

        void setRows(List<CacheRow> rows) {
            this.replaceEntries(rows);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (mouseY < this.listTop || mouseY > this.listBottom) { return false; }
            CacheRow row = this.getEntryAtPosition(mouseX, mouseY);
            if (row != null && button == 0) {
                row.activate();
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    private final class CacheRow extends ObjectSelectionList.Entry<CacheRow> {
        private final String source;
        private final String translation;
        private final boolean enabled;

        CacheRow(String source, String translation, boolean enabled) {
            this.source = source;
            this.translation = translation;
            this.enabled = enabled;
        }

        private void activate() {
            CacheEntriesScreen.this.toggle(this.source, this.enabled);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            int textWidth = width - 78;
            graphics.drawString(CacheEntriesScreen.this.font,
                    "原文：" + CacheEntriesScreen.this.fit(this.source, textWidth),
                    left + 4, top + 3, COLOR_TEXT, false);
            graphics.drawString(CacheEntriesScreen.this.font,
                    "译文：" + CacheEntriesScreen.this.fit(this.translation, textWidth),
                    left + 4, top + 17, this.enabled ? COLOR_HINT : COLOR_OFF, false);
            graphics.drawString(CacheEntriesScreen.this.font,
                    this.enabled ? "启用：开" : "启用：关",
                    left + width - 64, top + 11, this.enabled ? COLOR_HINT : COLOR_OFF, false);
        }

        @Override
        public Component getNarration() {
            return Component.literal((this.enabled ? "启用：" : "停用：") + this.source + " → " + this.translation);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        TranslationGuard.enter();
        try {
            ClientCompat.renderBackground(this, graphics, mouseX, mouseY, partialTick);
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, COLOR_TEXT);
            graphics.drawString(this.font, "搜索", this.left, 20, COLOR_HINT, false);
        } finally {
            TranslationGuard.exit();
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(new AutoTranslateConfigScreen(this.parent));
        }
    }
}
