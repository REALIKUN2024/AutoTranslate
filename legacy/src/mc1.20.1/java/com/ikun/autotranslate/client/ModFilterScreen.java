package com.ikun.autotranslate.client;

import com.ikun.autotranslate.config.PrototypeConfig;
import com.ikun.autotranslate.translation.ModSourceRegistry;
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

/** Searchable list of loaded mods with a translation switch for each mod. */
public final class ModFilterScreen extends Screen {
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_HINT = 0xB0B0B0;
    private static final int COLOR_ON = 0x55FF55;
    private static final int COLOR_ERROR = 0xFF5555;
    private static final int ROW_HEIGHT = 24;

    private final Screen parent;
    private EditBox searchBox;
    private ModList list;
    private int left;
    private int contentWidth;
    private String status = "";
    private String lastQuery = "";

    public ModFilterScreen(Screen parent) {
        super(Component.literal("Auto Translate - 按模组屏蔽"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.contentWidth = Math.min(420, this.width - 24);
        this.left = (this.width - this.contentWidth) / 2;

        this.searchBox = new EditBox(this.font, this.left, 36, this.contentWidth, 20, Component.literal("搜索模组"));
        this.searchBox.setMaxLength(100);
        this.searchBox.setHint(Component.literal("搜索模组名或模组 ID..."));
        this.searchBox.setResponder(value -> this.refreshList());
        this.addRenderableWidget(this.searchBox);

        int gap = 8;
        int half = (this.contentWidth - gap) / 2;
        this.addRenderableWidget(Button.builder(Component.literal("全部启用"), button -> this.setAll(true))
                .bounds(this.left, 60, half, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("全部禁用"), button -> this.setAll(false))
                .bounds(this.left + half + gap, 60, this.contentWidth - half - gap, 20).build());

        int listTop = 86;
        int listHeight = Math.max(44, this.height - listTop - 38);
        this.list = new ModList(this.minecraft, this.contentWidth, listHeight,
                this.left, listTop, listTop + listHeight, ROW_HEIGHT);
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
        if (!query.equals(this.lastQuery)) {
            this.lastQuery = query;
            this.list.setScrollAmount(0.0);
        }
        List<ModRow> rows = new ArrayList<>();
        for (ModSourceRegistry.ModEntry entry : ClientTranslationRuntime.availableMods()) {
            if (query.isEmpty() || entry.id().toLowerCase(Locale.ROOT).contains(query)
                    || entry.name().toLowerCase(Locale.ROOT).contains(query)) {
                rows.add(new ModRow(entry));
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

    private void toggle(ModSourceRegistry.ModEntry entry) {
        PrototypeConfig config = ClientTranslationRuntime.getConfig();
        if (isDisabled(config, entry.id())) {
            config.disabledMods.removeIf(id -> id.equalsIgnoreCase(entry.id()));
        } else if (!isDisabled(config, entry.id())) {
            config.disabledMods.add(entry.id());
        }
        this.apply(config);
    }

    private void setAll(boolean enabled) {
        PrototypeConfig config = ClientTranslationRuntime.getConfig();
        config.disabledMods.clear();
        if (!enabled) {
            for (ModSourceRegistry.ModEntry entry : ClientTranslationRuntime.availableMods()) {
                config.disabledMods.add(entry.id());
            }
        }
        this.apply(config);
    }

    private void apply(PrototypeConfig config) {
        try {
            ClientTranslationRuntime.applyConfig(config);
            this.status = "";
        } catch (Exception exception) {
            this.status = "保存失败：" + exception.getMessage();
        }
        this.refreshList();
    }

    private static boolean isDisabled(PrototypeConfig config, String modId) {
        for (String disabled : config.disabledMods) {
            if (disabled != null && disabled.equalsIgnoreCase(modId)) {
                return true;
            }
        }
        return false;
    }

    private final class ModList extends ObjectSelectionList<ModRow> {
        private final int listLeft;
        private final int listTop;
        private final int listBottom;

        ModList(Minecraft minecraft, int width, int height, int x, int y0, int y1, int itemHeight) {
            super(minecraft, width, height, y0, y1, itemHeight);
            this.setLeftPos(x);
            this.listLeft = x;
            this.listTop = y0;
            this.listBottom = y1;
        }

        @Override
        public int getRowWidth() {
            return this.width - 24;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.listLeft + this.width - 6;
        }

        void setRows(List<ModRow> rows) {
            this.replaceEntries(rows);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (mouseY < this.listTop || mouseY > this.listBottom) {
                return false;
            }
            ModRow row = this.getEntryAtPosition(mouseX, mouseY);
            if (row != null && button == 0) {
                row.activate();
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    private final class ModRow extends ObjectSelectionList.Entry<ModRow> {
        private final ModSourceRegistry.ModEntry entry;

        ModRow(ModSourceRegistry.ModEntry entry) {
            this.entry = entry;
        }

        private void activate() {
            ModFilterScreen.this.toggle(this.entry);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            boolean disabled = ModFilterScreen.isDisabled(ClientTranslationRuntime.getConfig(), this.entry.id());
            int textWidth = width - 78;
            String label = this.entry.name().equalsIgnoreCase(this.entry.id())
                    ? this.entry.id() : this.entry.name() + "  [" + this.entry.id() + "]";
            graphics.drawString(ModFilterScreen.this.font,
                    ModFilterScreen.this.fit(label, textWidth), left + 4, top + 7, COLOR_TEXT, false);
            graphics.drawString(ModFilterScreen.this.font, disabled ? "翻译：关" : "翻译：开",
                    left + width - 64, top + 7, disabled ? COLOR_HINT : COLOR_ON, false);
        }

        @Override
        public Component getNarration() {
            boolean disabled = ModFilterScreen.isDisabled(ClientTranslationRuntime.getConfig(), this.entry.id());
            return Component.literal((disabled ? "翻译关：" : "翻译开：") + this.entry.name());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        TranslationGuard.enter();
        try {
            ClientCompat.renderBackground(this, graphics, mouseX, mouseY, partialTick);
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 10, COLOR_TEXT);
            String hint = this.status.isEmpty()
                    ? "点击条目切换；全部按钮作用于所有已加载模组。"
                    : this.status;
            graphics.drawString(this.font, hint, this.left, 23, this.status.isEmpty() ? COLOR_HINT : COLOR_ERROR, false);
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
