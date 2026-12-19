package com.ikun.autotranslate.client;

import com.ikun.autotranslate.translation.FileTranslationCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Searchable cache list using Minecraft's native selection list (native
 * scrollbar, mouse-wheel scrolling and clipping of entries).
 */
public final class CacheEntriesScreen extends Screen {
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_HINT = 0xFFB0B0B0;
    private static final int COLOR_OFF = 0xFF777777;
    private static final int ROW_HEIGHT = 36;

    private final Screen parent;
    private EditBox searchBox;
    private CacheList list;
    private int left;
    private int listTop;
    private int contentWidth;

    public CacheEntriesScreen(Screen parent) {
        super(Component.literal("Auto Translate - 缓存条目"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.contentWidth = Math.min(460, this.width - 24);
        this.left = (this.width - this.contentWidth) / 2;
        this.listTop = 58;
        this.searchBox = new EditBox(this.font, this.left, 30, this.contentWidth, 20, Component.literal("搜索缓存"));
        this.searchBox.setMaxLength(100);
        this.searchBox.setHint(Component.literal("搜索原文或译文..."));
        this.searchBox.setResponder(value -> this.refreshList());
        this.addRenderableWidget(this.searchBox);

        int listHeight = Math.max(44, this.height - this.listTop - 38);
        this.list = new CacheList(this.minecraft, this.contentWidth, listHeight, this.listTop, ROW_HEIGHT);
        this.list.setX(this.left);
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
        this.list.replaceEntries(rows);
    }

    private String fit(String text, int width) {
        String line = text == null ? "" : text.replace('\n', ' ').replace('\r', ' ');
        if (this.font.width(line) <= width) {
            return line;
        }
        return this.font.plainSubstrByWidth(line, Math.max(8, width - 8)) + "…";
    }

    private final class CacheList extends ObjectSelectionList<CacheRow> {
        CacheList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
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

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
                                   float partialTick) {
            int x = this.getContentX() + 4;
            int y = this.getContentY();
            int textWidth = this.getContentWidth() - 78;
            graphics.text(CacheEntriesScreen.this.font, "原文：" + CacheEntriesScreen.this.fit(this.source, textWidth),
                    x, y + 3, COLOR_TEXT, false);
            graphics.text(CacheEntriesScreen.this.font, "译文：" + CacheEntriesScreen.this.fit(this.translation, textWidth),
                    x, y + 17, this.enabled ? COLOR_HINT : COLOR_OFF, false);
            graphics.text(CacheEntriesScreen.this.font, this.enabled ? "启用：开" : "启用：关",
                    this.getContentRight() - 64, y + 11, this.enabled ? COLOR_HINT : COLOR_OFF, false);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            ClientTranslationRuntime.setCacheEntryEnabled(this.source, !this.enabled);
            CacheEntriesScreen.this.refreshList();
            return true;
        }

        @Override
        public Component getNarration() {
            return Component.literal((this.enabled ? "启用：" : "停用：") + this.source + " → " + this.translation);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        TranslationGuard.enter();
        try {
            graphics.centeredText(this.font, this.title, this.width / 2, 12, COLOR_TEXT);
            graphics.text(this.font, "搜索", this.left, 20, COLOR_HINT, false);
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        } finally {
            TranslationGuard.exit();
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            ScreenCompat.setScreen(this.minecraft, new AutoTranslateConfigScreen(this.parent));
        }
    }
}
