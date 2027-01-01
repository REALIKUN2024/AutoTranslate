package com.ikun.autotranslate.client;

import com.ikun.autotranslate.config.PrototypeConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Scrollable native list of the confirmed ignore-category switches. */
public final class IgnoreSettingsScreen extends Screen {
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_HINT = 0xFFB0B0B0;
    private static final int COLOR_ON = 0xFF55FF55;
    private static final int COLOR_ERROR = 0xFFFF5555;
    private static final int ROW_HEIGHT = 26;
    private static final int[] IDS = {1, 2, 3, 4, 5, 6, 7, 8, 12, 13};
    private static final String[] LABELS = {
            "指令文本",
            "玩家名字",
            "告示牌内容",
            "书籍内容",
            "玩家聊天消息",
            "所有文本输入框",
            "玩家自定义物品名 / Lore",
            "命令执行反馈与自然语言错误说明",
            "物品提示框",
            "其他聊天文本"
    };

    private final Screen parent;
    private IgnoreList list;
    private int left;
    private int listTop;
    private int contentWidth;
    private String status = "";

    public IgnoreSettingsScreen(Screen parent) {
        super(Component.literal("Auto Translate - 忽略项设置"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.contentWidth = Math.min(460, this.width - 24);
        this.left = (this.width - this.contentWidth) / 2;
        this.listTop = 58;
        int listHeight = Math.min(IDS.length * ROW_HEIGHT, Math.max(44, this.height - this.listTop - 38));
        this.list = new IgnoreList(this.minecraft, this.contentWidth, listHeight, this.listTop, ROW_HEIGHT);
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
        List<IgnoreRow> rows = new ArrayList<>();
        PrototypeConfig config = ClientTranslationRuntime.getConfig();
        for (int id : IDS) {
            rows.add(new IgnoreRow(id, get(config, id)));
        }
        this.list.replaceEntries(rows);
    }

    private void toggle(int id) {
        PrototypeConfig config = ClientTranslationRuntime.getConfig();
        set(config, id, !get(config, id));
        if (id == 2) {
            // Player-name mode changes the meaning of cached translations.
            ClientTranslationRuntime.clearCache();
        }
        try {
            ClientTranslationRuntime.applyConfig(config);
            this.status = "";
        } catch (Exception exception) {
            this.status = "保存失败：" + exception.getMessage();
        }
        this.refreshList();
    }

    private static boolean get(PrototypeConfig config, int id) {
        return switch (id) {
            case 1 -> config.ignore.commandText;
            case 2 -> config.ignore.playerNames;
            case 3 -> config.ignore.signText;
            case 4 -> config.ignore.bookText;
            case 5 -> config.ignore.playerChat;
            case 6 -> config.ignore.textInputs;
            case 7 -> config.ignore.customItemText;
            case 8 -> config.ignore.commandFeedback;
            case 12 -> config.ignore.itemTooltips;
            case 13 -> config.ignore.otherChat;
            default -> false;
        };
    }

    private static void set(PrototypeConfig config, int id, boolean value) {
        switch (id) {
            case 1 -> config.ignore.commandText = value;
            case 2 -> config.ignore.playerNames = value;
            case 3 -> config.ignore.signText = value;
            case 4 -> config.ignore.bookText = value;
            case 5 -> config.ignore.playerChat = value;
            case 6 -> config.ignore.textInputs = value;
            case 7 -> config.ignore.customItemText = value;
            case 8 -> config.ignore.commandFeedback = value;
            case 12 -> config.ignore.itemTooltips = value;
            case 13 -> config.ignore.otherChat = value;
            default -> {
            }
        }
    }

    private static String labelFor(int id) {
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i] == id) {
                return LABELS[i];
            }
        }
        return "";
    }

    private final class IgnoreList extends ObjectSelectionList<IgnoreRow> {
        IgnoreList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
        }
    }

    private final class IgnoreRow extends ObjectSelectionList.Entry<IgnoreRow> {
        private final int id;
        private final boolean ignored;

        IgnoreRow(int id, boolean ignored) {
            this.ignored = ignored;
            this.id = id;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
                                   float partialTick) {
            int x = this.getContentX() + 4;
            int y = this.getContentY() + 6;
            graphics.text(IgnoreSettingsScreen.this.font, this.id + ". " + labelFor(this.id),
                    x, y, COLOR_TEXT, false);
            graphics.text(IgnoreSettingsScreen.this.font, ignored ? "翻译：关" : "翻译：开",
                    this.getContentRight() - 64, y, ignored ? COLOR_HINT : COLOR_ON, false);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            IgnoreSettingsScreen.this.toggle(this.id);
            return true;
        }

        @Override
        public Component getNarration() {
            return Component.literal(labelFor(this.id));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        TranslationGuard.enter();
        try {
            graphics.centeredText(this.font, this.title, this.width / 2, 12, COLOR_TEXT);
            graphics.text(this.font, "点击条目切换；翻译：开 = 正常翻译，翻译：关 = 保持原文。", this.left, 28,
                    COLOR_HINT, false);
            if (!this.status.isEmpty()) {
                graphics.text(this.font, this.status, this.left, 42, COLOR_ERROR, false);
            }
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
