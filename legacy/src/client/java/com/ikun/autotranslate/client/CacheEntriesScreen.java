package com.ikun.autotranslate.client;

import com.ikun.autotranslate.translation.FileTranslationCache;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Searchable cache-entry list with a per-entry enable toggle. */
public final class CacheEntriesScreen extends Screen {
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_HINT = 0xB0B0B0;
    private static final int PAGE_SIZE = 6;
    private static final int ROW_Y = 68;
    private static final int ROW_HEIGHT = 40;

    private final Screen parent;
    private EditBox searchBox;
    private Button[] toggleButtons;
    private Button prevButton;
    private Button nextButton;
    private List<FileTranslationCache.CacheEntry> pageEntries = List.of();
    private int page;
    private int left;
    private int contentWidth;
    private String status = "";

    public CacheEntriesScreen(Screen parent) {
        super(Component.literal("Auto Translate - 缓存条目"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.contentWidth = Math.min(420, this.width - 24);
        this.left = (this.width - this.contentWidth) / 2;
        this.searchBox = new EditBox(this.font, this.left, 34, this.contentWidth, 20, Component.literal("搜索缓存"));
        this.searchBox.setMaxLength(100);
        this.searchBox.setHint(Component.literal("搜索原文或译文..."));
        this.searchBox.setResponder(value -> {
            this.page = 0;
            this.refresh();
        });
        this.addRenderableWidget(this.searchBox);

        this.toggleButtons = new Button[PAGE_SIZE];
        for (int i = 0; i < PAGE_SIZE; i++) {
            final int slot = i;
            this.toggleButtons[i] = Button.builder(Component.literal(""), button -> this.toggle(slot))
                    .bounds(this.left + this.contentWidth - 70, ROW_Y + i * ROW_HEIGHT + 9, 70, 20).build();
            this.addRenderableWidget(this.toggleButtons[i]);
        }
        int controlsY = Math.min(this.height - 28, ROW_Y + PAGE_SIZE * ROW_HEIGHT + 26);
        this.prevButton = Button.builder(Component.literal("上一页"), button -> {
            if (this.page > 0) {
                this.page--;
                this.refresh();
            }
        }).bounds(this.left, controlsY, 62, 20).build();
        this.addRenderableWidget(this.prevButton);
        this.nextButton = Button.builder(Component.literal("下一页"), button -> {
            this.page++;
            this.refresh();
        }).bounds(this.left + 68, controlsY, 62, 20).build();
        this.addRenderableWidget(this.nextButton);
        this.addRenderableWidget(Button.builder(Component.literal("返回"), button -> this.onClose())
                .bounds(this.left + this.contentWidth - 88, controlsY, 88, 20).build());
        this.refresh();
    }

    private void toggle(int slot) {
        if (slot < 0 || slot >= this.pageEntries.size()) {
            return;
        }
        FileTranslationCache.CacheEntry entry = this.pageEntries.get(slot);
        boolean changed = ClientTranslationRuntime.setCacheEntryEnabled(entry.source(), !entry.enabled());
        this.status = changed ? "已将条目设为" + (entry.enabled() ? "停用" : "启用") : "修改失败";
        this.refresh();
    }

    private void refresh() {
        if (this.toggleButtons == null) {
            return;
        }
        List<FileTranslationCache.CacheEntry> all = ClientTranslationRuntime.cacheEntries();
        String query = this.searchBox == null ? "" : this.searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<FileTranslationCache.CacheEntry> filtered = new ArrayList<>();
        for (FileTranslationCache.CacheEntry entry : all) {
            if (query.isEmpty() || entry.source().toLowerCase(Locale.ROOT).contains(query)
                    || entry.translation().toLowerCase(Locale.ROOT).contains(query)) {
                filtered.add(entry);
            }
        }
        int pages = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (this.page >= pages) {
            this.page = pages - 1;
        }
        int from = this.page * PAGE_SIZE;
        int to = Math.min(filtered.size(), from + PAGE_SIZE);
        this.pageEntries = from < to ? List.copyOf(filtered.subList(from, to)) : List.of();
        for (int i = 0; i < PAGE_SIZE; i++) {
            Button button = this.toggleButtons[i];
            if (i < this.pageEntries.size()) {
                button.visible = true;
                button.active = true;
                button.setMessage(Component.literal(this.pageEntries.get(i).enabled() ? "启用：开" : "启用：关"));
            } else {
                button.visible = false;
            }
        }
        this.prevButton.active = this.page > 0;
        this.nextButton.active = this.page + 1 < pages;
        if (this.status.isEmpty()) {
            this.status = "共 " + filtered.size() + " 条（第 " + (this.page + 1) + "/" + pages + " 页）";
        }
    }

    private static String limit(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String singleLine = text.replace('\n', ' ').replace('\r', ' ');
        return singleLine.length() <= maxLength ? singleLine : singleLine.substring(0, maxLength - 1) + "…";
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        TranslationGuard.enter();
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, COLOR_TEXT);
            graphics.drawString(this.font, "搜索", this.left, 23, COLOR_HINT, false);
            for (int i = 0; i < this.pageEntries.size(); i++) {
                FileTranslationCache.CacheEntry entry = this.pageEntries.get(i);
                int y = ROW_Y + i * ROW_HEIGHT;
                graphics.drawString(this.font, "原文：" + limit(entry.source(), 58), this.left, y + 2, COLOR_TEXT, false);
                graphics.drawString(this.font, "译文：" + limit(entry.translation(), 58), this.left, y + 15,
                        entry.enabled() ? COLOR_HINT : 0x777777, false);
            }
            if (this.pageEntries.isEmpty()) {
                graphics.drawString(this.font, "暂无缓存条目", this.left, ROW_Y + 10, COLOR_HINT, false);
            }
            int controlsY = Math.min(this.height - 28, ROW_Y + PAGE_SIZE * ROW_HEIGHT + 26);
            graphics.drawString(this.font, this.status, this.left, ROW_Y + PAGE_SIZE * ROW_HEIGHT + 6, COLOR_HINT, false);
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
