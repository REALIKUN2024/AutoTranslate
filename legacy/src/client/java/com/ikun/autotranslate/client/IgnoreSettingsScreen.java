package com.ikun.autotranslate.client;

import com.ikun.autotranslate.config.PrototypeConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Per-ignore-category switches, reachable from the main config screen. */
public final class IgnoreSettingsScreen extends Screen {
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_HINT = 0xB0B0B0;
    private static final int COLOR_ERROR = 0xFF5555;
    private static final int[] IDS = {1, 2, 3, 4, 5, 6, 7, 8, 12, 13};
    private static final String[] LABELS = {
            "1 指令文本（输入/补全/用法）",
            "2 玩家名字（含句子和聊天中的名字）",
            "3 告示牌内容",
            "4 书籍内容",
            "5 玩家聊天消息",
            "6 所有文本输入框",
            "7 玩家自定义物品名/Lore",
            "8 命令反馈与错误解释",
            "12 物品提示框（Tooltip）",
            "13 其他聊天文本（非玩家消息）"
    };

    private final Screen parent;
    private Button[] toggles;
    private String status = "";
    private int left;
    private int contentWidth;

    public IgnoreSettingsScreen(Screen parent) {
        super(Component.literal("Auto Translate - 忽略项设置"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.contentWidth = Math.min(380, this.width - 24);
        this.left = (this.width - this.contentWidth) / 2;
        this.toggles = new Button[IDS.length];
        for (int i = 0; i < IDS.length; i++) {
            final int index = i;
            this.toggles[i] = Button.builder(Component.literal(""), button -> this.toggle(index))
                    .bounds(this.left + this.contentWidth - 150, 44 + i * 26, 150, 20).build();
            this.addRenderableWidget(this.toggles[i]);
        }
        this.addRenderableWidget(Button.builder(Component.literal("返回"), button -> this.onClose())
                .bounds(this.left, Math.min(this.height - 28, 44 + IDS.length * 26 + 12),
                        this.contentWidth, 20).build());
        this.refreshLabels();
    }

    private void toggle(int index) {
        PrototypeConfig config = ClientTranslationRuntime.getConfig();
        boolean next = !get(config, IDS[index]);
        set(config, IDS[index], next);
        try {
            ClientTranslationRuntime.applyConfig(config);
            this.status = "";
        } catch (Exception exception) {
            this.status = "保存失败：" + exception.getMessage();
        }
        this.refreshLabels();
    }

    private void refreshLabels() {
        PrototypeConfig config = ClientTranslationRuntime.getConfig();
        for (int i = 0; i < IDS.length; i++) {
            if (this.toggles[i] != null) {
                boolean ignored = get(config, IDS[i]);
                this.toggles[i].setMessage(Component.literal(ignored ? "忽略：开" : "翻译：开"));
            }
        }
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

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        TranslationGuard.enter();
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, COLOR_TEXT);
            graphics.drawString(this.font, "开启：保持原文，不翻译。关闭：正常翻译。", this.left, 32, COLOR_HINT, false);
            for (int i = 0; i < IDS.length; i++) {
                graphics.drawString(this.font, LABELS[i], this.left, 50 + i * 26, COLOR_TEXT, false);
            }
            if (!this.status.isEmpty()) {
                graphics.drawString(this.font, this.status, this.left, 44 + IDS.length * 26 - 6, COLOR_ERROR, false);
            }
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
