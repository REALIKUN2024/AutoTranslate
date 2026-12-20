package com.ikun.autotranslate.client;

import com.ikun.autotranslate.config.PrototypeConfig;
import com.ikun.autotranslate.translation.ModSourceRegistry;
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

/** Searchable list of loaded mods with a translation switch for each mod. */
public final class ModFilterScreen extends Screen {
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_HINT = 0xFFB0B0B0;
    private static final int COLOR_ON = 0xFF55FF55;
    private static final int COLOR_ERROR = 0xFFFF5555;
    private static final int ROW_HEIGHT = 24;

    private final Screen parent;
    private EditBox searchBox;
    private ModList list;
    private int left;
    private int listTop;
    private int contentWidth;
    private String status = "";
    private String lastQuery = "";

    public ModFilterScreen(Screen parent) {
        super(Component.literal("Auto Translate - 按模组屏蔽"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.contentWidth = Math.min(460, this.width - 24);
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

        this.listTop = 86;
        int listHeight = Math.max(44, this.height - this.listTop - 38);
        this.list = new ModList(this.minecraft, this.contentWidth, listHeight, this.listTop, ROW_HEIGHT);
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
        this.list.replaceEntries(rows);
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
        ModList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
        }
    }

    private final class ModRow extends ObjectSelectionList.Entry<ModRow> {
        private final ModSourceRegistry.ModEntry entry;

        ModRow(ModSourceRegistry.ModEntry entry) {
            this.entry = entry;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
                                   float partialTick) {
            boolean disabled = ModFilterScreen.isDisabled(ClientTranslationRuntime.getConfig(), this.entry.id());
            int x = this.getContentX() + 4;
            int y = this.getContentY() + 7;
            int textWidth = this.getContentWidth() - 78;
            String label = this.entry.name().equalsIgnoreCase(this.entry.id())
                    ? this.entry.id() : this.entry.name() + "  [" + this.entry.id() + "]";
            graphics.text(ModFilterScreen.this.font, ModFilterScreen.this.fit(label, textWidth),
                    x, y, COLOR_TEXT, false);
            graphics.text(ModFilterScreen.this.font, disabled ? "翻译：关" : "翻译：开",
                    this.getContentRight() - 64, y, disabled ? COLOR_HINT : COLOR_ON, false);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            ModFilterScreen.this.toggle(this.entry);
            return true;
        }

        @Override
        public Component getNarration() {
            boolean disabled = ModFilterScreen.isDisabled(ClientTranslationRuntime.getConfig(), this.entry.id());
            return Component.literal((disabled ? "翻译关：" : "翻译开：") + this.entry.name());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        TranslationGuard.enter();
        try {
            graphics.centeredText(this.font, this.title, this.width / 2, 10, COLOR_TEXT);
            String hint = this.status.isEmpty()
                    ? "点击条目切换；全部按钮作用于所有已加载模组。"
                    : this.status;
            graphics.text(this.font, hint, this.left, 23, this.status.isEmpty() ? COLOR_HINT : COLOR_ERROR, false);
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
