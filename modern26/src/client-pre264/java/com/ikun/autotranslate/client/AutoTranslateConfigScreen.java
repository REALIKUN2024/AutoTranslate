package com.ikun.autotranslate.client;

import com.ikun.autotranslate.config.PrototypeConfig;
import com.ikun.autotranslate.translation.EdgeTranslationProvider;
import com.ikun.autotranslate.translation.OpenAiCompatibleProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpTimeoutException;

/**
 * In-game DeepSeek API configuration screen, reachable from
 * Mods -> Auto Translate -> Config.
 *
 * <p>The whole screen renders inside {@link TranslationGuard}, so typed API
 * keys and endpoint text can never be sent to the translation backend.</p>
 */
public final class AutoTranslateConfigScreen extends Screen {
    // 26.x GUI extraction checks ARGB alpha: colors without FF are ignored.
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_LABEL = 0xFFA0A0A0;
    private static final int COLOR_HINT = 0xFFB0B0B0;
    private static final int COLOR_SUCCESS = 0xFF55FF55;
    private static final int COLOR_ERROR = 0xFFFF5555;
    private static final int FIELD_HEIGHT = 20;
    private static final int ROW_STEP = 31;
    private static final int STATUS_Y = 157;
    private static final String TEST_SOURCE = "Singleplayer";

    private final Screen parent;
    private PrototypeConfig draft;

    private EditBox apiKeyBox;
    private EditBox endpointBox;
    private EditBox modelBox;
    private EditBox concurrencyBox;
    private Button enabledButton;
    private Button showKeyButton;
    private Button testButton;
    private Button clearCacheButton;
    private Button openCacheButton;
    private Button openIgnoreButton;
    private Button openModsButton;
    private Button providerButton;
    private Button edgeLanguageButton;

    private boolean showKey;
    private boolean testing;
    private long testGeneration;
    private String statusText;
    private int statusColor = COLOR_HINT;

    private int contentLeft;
    private int contentWidth;
    private int apiKeyLabelY;
    private int endpointLabelY;
    private int modelLabelY;
    private int bottomButtonsY;

    public AutoTranslateConfigScreen(Screen parent) {
        super(Component.literal("Auto Translate - 翻译设置"));
        this.parent = parent;
        this.draft = ClientTranslationRuntime.getConfig();
        this.statusText = defaultStatus();
    }

    @Override
    protected void init() {
        if (this.apiKeyBox != null) {
            syncDraftFromFields();
        }

        this.contentWidth = Math.min(300, this.width - 24);
        this.contentLeft = (this.width - this.contentWidth) / 2;
        if (!isEdgeProvider(this.draft)) {
            this.draft.provider = PrototypeConfig.PROVIDER_DEEPSEEK;
        }
        this.apiKeyLabelY = 40;
        this.endpointLabelY = this.apiKeyLabelY + ROW_STEP;
        this.modelLabelY = this.apiKeyLabelY + ROW_STEP * 2;
        this.bottomButtonsY = this.height - 24;

        int showWidth = 52;
        int gap = 6;
        int keyFieldWidth = this.contentWidth - showWidth - gap;
        int keyBoxY = this.apiKeyLabelY + 11;

        this.apiKeyBox = new EditBox(this.font, this.contentLeft, keyBoxY, keyFieldWidth, FIELD_HEIGHT,
                Component.literal("API Key"));
        this.apiKeyBox.setMaxLength(400);
        this.apiKeyBox.setValue(this.draft.deepseek.apiKey == null ? "" : this.draft.deepseek.apiKey);
        this.apiKeyBox.setHint(Component.literal(ClientTranslationRuntime.isUsingEnvironmentApiKey(this.draft)
                ? "已从环境变量读取，留空即可"
                : "sk-..."));
        this.apiKeyBox.addFormatter((value, cursor) ->
                this.showKey ? this.showPlain(value, cursor) : this.maskKey(value, cursor));
        this.apiKeyBox.setResponder(value -> this.onFieldEdited());
        this.addRenderableWidget(this.apiKeyBox);

        this.showKeyButton = Button.builder(showKeyLabel(), button -> {
            this.showKey = !this.showKey;
            button.setMessage(showKeyLabel());
        }).bounds(this.contentLeft + keyFieldWidth + gap, keyBoxY, showWidth, FIELD_HEIGHT).build();
        this.addRenderableWidget(this.showKeyButton);

        this.endpointBox = new EditBox(this.font, this.contentLeft, this.endpointLabelY + 11,
                this.contentWidth, FIELD_HEIGHT, Component.literal("API 地址"));
        this.endpointBox.setMaxLength(400);
        this.endpointBox.setValue(this.draft.deepseek.endpoint == null ? "" : this.draft.deepseek.endpoint);
        this.endpointBox.setHint(Component.literal("https://api.deepseek.com/chat/completions"));
        this.endpointBox.setResponder(value -> this.onFieldEdited());
        this.addRenderableWidget(this.endpointBox);

        this.modelBox = new EditBox(this.font, this.contentLeft, this.modelLabelY + 11,
                this.contentWidth, FIELD_HEIGHT, Component.literal("模型"));
        this.modelBox.setMaxLength(100);
        this.modelBox.setValue(this.draft.deepseek.model == null ? "" : this.draft.deepseek.model);
        this.modelBox.setHint(Component.literal("deepseek-chat"));
        this.modelBox.setResponder(value -> this.onFieldEdited());
        this.addRenderableWidget(this.modelBox);

        this.concurrencyBox = new EditBox(this.font, this.contentLeft, 180, 52, FIELD_HEIGHT,
                Component.literal("并发请求数"));
        this.concurrencyBox.setMaxLength(2);
        this.concurrencyBox.setValue(Integer.toString(this.draft.maxConcurrentRequests));
        this.concurrencyBox.setHint(Component.literal("1-24"));
        this.concurrencyBox.setResponder(value -> {
            Integer valueInt = this.parseConcurrency();
            if (valueInt != null) {
                this.draft.maxConcurrentRequests = valueInt;
            }
            this.onFieldEdited();
        });
        this.addRenderableWidget(this.concurrencyBox);

        int buttonY = this.modelLabelY + 11 + FIELD_HEIGHT + 2;
        int halfWidth = (this.contentWidth - 8) / 2;
        this.enabledButton = Button.builder(enabledLabel(), button -> {
            this.draft.enabled = !this.draft.enabled;
            button.setMessage(enabledLabel());
            this.statusText = defaultStatus();
            this.statusColor = COLOR_HINT;
        }).bounds(this.contentLeft, buttonY, halfWidth, FIELD_HEIGHT).build();
        this.addRenderableWidget(this.enabledButton);

        this.testButton = Button.builder(Component.literal("测试连接"), button -> this.testConnection())
                .bounds(this.contentLeft + halfWidth + 8, buttonY, this.contentWidth - halfWidth - 8, FIELD_HEIGHT)
                .build();
        this.addRenderableWidget(this.testButton);

        int bottomGap = 8;
        int thirdWidth = (this.contentWidth - bottomGap * 2) / 3;
        this.addRenderableWidget(Button.builder(Component.literal("保存并应用"), button -> this.saveAndClose())
                .bounds(this.contentLeft, this.bottomButtonsY, thirdWidth, FIELD_HEIGHT).build());
        this.clearCacheButton = Button.builder(Component.literal("清除缓存"), button -> this.clearCache())
                .bounds(this.contentLeft + thirdWidth + bottomGap, this.bottomButtonsY, thirdWidth, FIELD_HEIGHT)
                .build();
        this.addRenderableWidget(this.clearCacheButton);
        this.addRenderableWidget(Button.builder(Component.literal("取消"), button -> this.onClose())
                .bounds(this.contentLeft + (thirdWidth + bottomGap) * 2, this.bottomButtonsY,
                        this.contentWidth - (thirdWidth + bottomGap) * 2, FIELD_HEIGHT).build());

        int manageWidth = (this.contentWidth - bottomGap * 2) / 3;
        this.openCacheButton = Button.builder(Component.literal("管理缓存条目"), button -> this.saveAndOpenCache())
                .bounds(this.contentLeft, 203, manageWidth, FIELD_HEIGHT).build();
        this.addRenderableWidget(this.openCacheButton);
        this.openIgnoreButton = Button.builder(Component.literal("忽略项设置"), button -> this.saveAndOpenIgnore())
                .bounds(this.contentLeft + manageWidth + bottomGap, 203,
                        manageWidth, FIELD_HEIGHT).build();
        this.addRenderableWidget(this.openIgnoreButton);
        this.openModsButton = Button.builder(Component.literal("按模组屏蔽"), button -> this.saveAndOpenMods())
                .bounds(this.contentLeft + (manageWidth + bottomGap) * 2, 203,
                        this.contentWidth - (manageWidth + bottomGap) * 2, FIELD_HEIGHT).build();
        this.addRenderableWidget(this.openModsButton);

        this.providerButton = Button.builder(providerLabel(), button -> {
            this.draft.provider = isEdgeProvider(this.draft)
                    ? PrototypeConfig.PROVIDER_DEEPSEEK
                    : PrototypeConfig.PROVIDER_EDGE;
            this.statusText = defaultStatus();
            this.statusColor = COLOR_HINT;
            this.updateProviderVisibility();
        }).bounds(this.contentLeft, 17, this.contentWidth, FIELD_HEIGHT).build();
        this.addRenderableWidget(this.providerButton);

        this.edgeLanguageButton = Button.builder(edgeLanguageLabel(), button -> {
            this.draft.edgeTargetLanguage = nextEdgeLanguage(this.draft.edgeTargetLanguage);
            button.setMessage(edgeLanguageLabel());
            this.onFieldEdited();
        }).bounds(this.contentLeft, 82, this.contentWidth, FIELD_HEIGHT).build();
        this.addRenderableWidget(this.edgeLanguageButton);

        this.updateProviderVisibility();
        this.applyTestingState();
    }

    private Component enabledLabel() {
        return Component.literal(this.draft.enabled ? "自动翻译：开" : "自动翻译：关");
    }

    private Component showKeyLabel() {
        return Component.literal(this.showKey ? "隐藏 Key" : "显示 Key");
    }

    private static boolean isEdgeProvider(PrototypeConfig config) {
        return PrototypeConfig.PROVIDER_EDGE.equalsIgnoreCase(config.provider);
    }

    private Component providerLabel() {
        return Component.literal("翻译提供商："
                + (isEdgeProvider(this.draft) ? "Microsoft Edge" : "DeepSeek"));
    }

    private Component edgeLanguageLabel() {
        String tag = this.draft.edgeTargetLanguage == null ? "zh-Hans" : this.draft.edgeTargetLanguage;
        String name = switch (tag) {
            case "zh-Hant" -> "繁體中文";
            case "en" -> "English";
            case "ja" -> "日本語";
            default -> "简体中文";
        };
        return Component.literal("目标语言：" + name + " (" + tag + ")");
    }

    private static String nextEdgeLanguage(String current) {
        String[] languages = PrototypeConfig.EDGE_TARGET_LANGUAGES;
        for (int i = 0; i < languages.length; i++) {
            if (languages[i].equals(current)) {
                return languages[(i + 1) % languages.length];
            }
        }
        return PrototypeConfig.DEFAULT_EDGE_TARGET_LANGUAGE;
    }

    private void updateProviderVisibility() {
        boolean edge = isEdgeProvider(this.draft);
        if (this.providerButton != null) {
            this.providerButton.setMessage(providerLabel());
        }
        if (this.apiKeyBox != null) {
            setWidgetVisible(this.apiKeyBox, !edge);
            setWidgetVisible(this.showKeyButton, !edge);
            setWidgetVisible(this.endpointBox, !edge);
            setWidgetVisible(this.modelBox, !edge);
            setWidgetVisible(this.edgeLanguageButton, edge);
            this.edgeLanguageButton.setMessage(edgeLanguageLabel());
        }
    }

    private static void setWidgetVisible(net.minecraft.client.gui.components.AbstractWidget widget, boolean visible) {
        widget.visible = visible;
    }

    private FormattedCharSequence maskKey(String value, int cursorPosition) {
        return FormattedCharSequence.forward("*".repeat(value.length()), Style.EMPTY);
    }

    private FormattedCharSequence showPlain(String value, int cursorPosition) {
        return FormattedCharSequence.forward(value, Style.EMPTY);
    }

    private void syncDraftFromFields() {
        if (this.apiKeyBox != null) {
            this.draft.deepseek.apiKey = this.apiKeyBox.getValue().trim();
        }
        if (this.endpointBox != null) {
            this.draft.deepseek.endpoint = this.endpointBox.getValue().trim();
        }
        if (this.modelBox != null) {
            this.draft.deepseek.model = this.modelBox.getValue().trim();
        }
        if (this.concurrencyBox != null) {
            Integer value = this.parseConcurrency();
            if (value != null) {
                this.draft.maxConcurrentRequests = value;
            }
        }
    }

    private Integer parseConcurrency() {
        if (this.concurrencyBox == null) {
            return this.draft.maxConcurrentRequests;
        }
        try {
            int value = Integer.parseInt(this.concurrencyBox.getValue().trim());
            return value >= PrototypeConfig.MIN_CONCURRENT_REQUESTS
                    && value <= PrototypeConfig.MAX_CONCURRENT_REQUESTS ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private void onFieldEdited() {
        if (this.testing) {
            return;
        }
        syncDraftFromFields();
        this.statusText = defaultStatus();
        this.statusColor = COLOR_HINT;
    }

    private String defaultStatus() {
        if (!this.draft.enabled) {
            return "自动翻译已关闭；保存后不会发出翻译请求。";
        }
        if (PrototypeConfig.PROVIDER_OFFLINE.equalsIgnoreCase(this.draft.provider)) {
            return "当前配置为离线演示模式；保存后会切换为 DeepSeek 在线翻译。";
        }
        if (isEdgeProvider(this.draft)) {
            return "Microsoft Edge 翻译（实验性）：无需 API Key；原文会发送给 Microsoft。";
        }
        if (ClientTranslationRuntime.resolveApiKey(this.draft).isBlank()) {
            return "尚未配置 API Key；填写后请先测试连接，再保存。";
        }
        String model = this.draft.deepseek.model == null || this.draft.deepseek.model.isBlank()
                ? "(未填写模型)"
                : this.draft.deepseek.model;
        String environment = ClientTranslationRuntime.isUsingEnvironmentApiKey(this.draft)
                ? "（Key 来自环境变量）"
                : "";
        return "已载入 " + model + environment + "。修改后请测试连接并保存。";
    }

    private void testConnection() {
        if (this.testing) {
            return;
        }
        syncDraftFromFields();

        if (isEdgeProvider(this.draft)) {
            testEdgeConnection();
            return;
        }

        String apiKey = ClientTranslationRuntime.resolveApiKey(this.draft);
        if (apiKey.isBlank()) {
            setStatus("请先填写 API Key；也可以设置环境变量 DEEPSEEK_API_KEY。", COLOR_ERROR);
            return;
        }
        String endpoint = this.draft.deepseek.endpoint == null ? "" : this.draft.deepseek.endpoint.trim();
        String model = this.draft.deepseek.model == null ? "" : this.draft.deepseek.model.trim();
        if (endpoint.isEmpty() || model.isEmpty()) {
            setStatus("API 地址和模型不能为空。", COLOR_ERROR);
            return;
        }
        if (!isValidEndpoint(endpoint)) {
            setStatus("API 地址格式无效，请填写完整的 http(s) 地址。", COLOR_ERROR);
            return;
        }

        long generation = ++this.testGeneration;
        int timeoutSeconds = this.draft.deepseek.timeoutSeconds;
        setTesting(true);
        setStatus("正在测试 DeepSeek 连接...", COLOR_HINT);

        Thread thread = new Thread(() -> {
            String result;
            int color;
            try {
                OpenAiCompatibleProvider provider = new OpenAiCompatibleProvider(endpoint, apiKey, model, timeoutSeconds);
                String translated = provider.translate(TEST_SOURCE);
                if (translated == null || translated.isBlank()) {
                    throw new IOException("服务没有返回译文");
                }
                String preview = translated.strip();
                if (preview.length() > 80) {
                    preview = preview.substring(0, 80) + "…";
                }
                result = "连接成功：" + TEST_SOURCE + " → " + preview;
                color = COLOR_SUCCESS;
            } catch (Throwable throwable) {
                result = "连接失败：" + describeFailure(throwable);
                color = COLOR_ERROR;
            }

            final String resultText = result;
            final int resultColor = color;
            Minecraft.getInstance().execute(() -> {
                if (this.testGeneration != generation || ScreenCompat.currentScreen(Minecraft.getInstance()) != this) {
                    return;
                }
                setTesting(false);
                setStatus(resultText, resultColor);
            });
        }, "autotranslate-config-test");
        thread.setDaemon(true);
        thread.start();
    }

    private void testEdgeConnection() {
        long generation = ++this.testGeneration;
        setTesting(true);
        setStatus("正在测试 Microsoft Edge 连接...", COLOR_HINT);
        String target = this.draft.edgeTargetLanguage;
        Thread thread = new Thread(() -> {
            String result;
            int color;
            try {
                EdgeTranslationProvider provider = new EdgeTranslationProvider(target);
                String translated = provider.translate(TEST_SOURCE);
                if (translated == null || translated.isBlank()) {
                    throw new IOException("服务没有返回译文");
                }
                String preview = translated.strip();
                if (preview.length() > 80) {
                    preview = preview.substring(0, 80) + "…";
                }
                result = "连接成功（Edge）：" + TEST_SOURCE + " → " + preview;
                color = COLOR_SUCCESS;
            } catch (Throwable throwable) {
                result = "连接失败：" + describeFailure(throwable);
                color = COLOR_ERROR;
            }
            final String resultText = result;
            final int resultColor = color;
            Minecraft.getInstance().execute(() -> {
                if (this.testGeneration != generation || ScreenCompat.currentScreen(Minecraft.getInstance()) != this) {
                    return;
                }
                setTesting(false);
                setStatus(resultText, resultColor);
            });
        }, "autotranslate-edge-config-test");
        thread.setDaemon(true);
        thread.start();
    }

    private static String describeFailure(Throwable throwable) {
        if (throwable instanceof HttpTimeoutException || throwable instanceof SocketTimeoutException) {
            return "连接超时";
        }
        if (throwable instanceof InterruptedException) {
            return "请求被取消";
        }
        String message = throwable.getMessage();
        if (message == null || message.isBlank()) {
            return throwable.getClass().getSimpleName();
        }
        int httpIndex = message.indexOf("returned HTTP ");
        if (httpIndex >= 0) {
            String code = message.substring(httpIndex + "returned HTTP ".length()).trim();
            return switch (code) {
                case "401" -> "API Key 无效或无权限（HTTP 401）";
                case "402" -> "账户余额不足（HTTP 402）";
                case "429" -> "请求过于频繁（HTTP 429）";
                default -> "服务返回 HTTP " + code;
            };
        }
        if (message.startsWith("Unexpected translation endpoint response")) {
            return "服务返回了无法解析的响应";
        }
        return message.length() > 120 ? message.substring(0, 120) + "…" : message;
    }

    private void setTesting(boolean testing) {
        this.testing = testing;
        applyTestingState();
    }

    private void applyTestingState() {
        boolean editable = !this.testing;
        if (this.apiKeyBox != null) {
            this.apiKeyBox.setEditable(editable);
            this.endpointBox.setEditable(editable);
            this.modelBox.setEditable(editable);
            this.concurrencyBox.setEditable(editable);
            this.enabledButton.active = editable;
            this.showKeyButton.active = editable;
            this.providerButton.active = editable;
            this.edgeLanguageButton.active = editable && isEdgeProvider(this.draft);
            this.testButton.active = editable;
            this.clearCacheButton.active = editable;
            this.openCacheButton.active = editable;
        this.openIgnoreButton.active = editable;
        this.openModsButton.active = editable;
            this.testButton.setMessage(Component.literal(this.testing ? "测试中..." : "测试连接"));
        }
    }

    private void setStatus(String text, int color) {
        this.statusText = text;
        this.statusColor = color;
    }

    private void clearCache() {
        int removed = ClientTranslationRuntime.clearCache();
        setStatus("已清除 " + removed + " 条缓存；关闭此页面后，重新出现的文本会重新翻译。", COLOR_HINT);
    }

    private void saveAndClose() {
        if (!saveDraft()) {
            return;
        }
        if (this.minecraft != null) {
            ScreenCompat.setScreen(this.minecraft, this.parent);
        }
    }

    private void saveAndOpenCache() {
        if (!saveDraft()) {
            return;
        }
        if (this.minecraft != null) {
            ScreenCompat.setScreen(this.minecraft, new CacheEntriesScreen(this.parent));
        }
    }

    private void saveAndOpenIgnore() {
        if (!saveDraft()) {
            return;
        }
        if (this.minecraft != null) {
            ScreenCompat.setScreen(this.minecraft, new IgnoreSettingsScreen(this.parent));
        }
    }

    private void saveAndOpenMods() {
        if (!saveDraft()) {
            return;
        }
        if (this.minecraft != null) {
            ScreenCompat.setScreen(this.minecraft, new ModFilterScreen(this.parent));
        }
    }

    private boolean saveDraft() {
        syncDraftFromFields();
        Integer concurrency = parseConcurrency();
        if (concurrency == null) {
            setStatus("保存失败：并发请求数必须是 1–24 的整数。", COLOR_ERROR);
            return false;
        }
        this.draft.maxConcurrentRequests = concurrency;
        try {
            this.draft.normalize();
            if (!isEdgeProvider(this.draft) && !isValidEndpoint(this.draft.deepseek.endpoint)) {
                setStatus("保存失败：API 地址格式无效，请填写完整的 http(s) 地址。", COLOR_ERROR);
                return false;
            }
            ClientTranslationRuntime.applyConfig(this.draft);
        } catch (Exception exception) {
            String message = exception.getMessage();
            setStatus("保存失败：" + (message == null ? exception.getClass().getSimpleName() : message), COLOR_ERROR);
            return false;
        }
        return true;
    }

    private static boolean isValidEndpoint(String endpoint) {
        try {
            URI uri = new URI(endpoint);
            String scheme = uri.getScheme();
            return scheme != null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null;
        } catch (Exception exception) {
            return false;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        ClientTranslationRuntime.setSensitiveText(this.draft.deepseek.apiKey);
        ClientTranslationRuntime.setHideSensitive(!this.showKey);
        TranslationGuard.enter();
        try {
            // The framework calls extractBackground() before this method. Do
            // not render it again here (the second pass blurs our text).
            graphics.centeredText(this.font, this.title, this.width / 2, 4, COLOR_TEXT);
            graphics.fill(this.contentLeft, 14, this.contentLeft + this.contentWidth, 15, 0x60FFFFFF);

            if (isEdgeProvider(this.draft)) {
                graphics.text(this.font, "Microsoft Edge 翻译（实验性）", this.contentLeft, 40, COLOR_HINT, false);
                graphics.text(this.font, "无需 API Key；原文会发送给 Microsoft。", this.contentLeft, 51, COLOR_HINT, false);
                graphics.text(this.font, "非官方匿名接口，可能限流或变更。", this.contentLeft, 62, COLOR_HINT, false);
            } else {
                graphics.text(this.font, "API Key", this.contentLeft, this.apiKeyLabelY, COLOR_LABEL, false);
                graphics.text(this.font, "API 地址", this.contentLeft, this.endpointLabelY, COLOR_LABEL, false);
                graphics.text(this.font, "模型", this.contentLeft, this.modelLabelY, COLOR_LABEL, false);
            }

            if (this.statusText != null && !this.statusText.isEmpty()) {
                String status = this.statusText;
                if (this.font.width(status) > this.contentWidth) {
                    status = this.font.plainSubstrByWidth(status, this.contentWidth);
                }
                graphics.text(this.font, status, this.contentLeft, STATUS_Y, this.statusColor, false);
            }
            graphics.text(this.font, "并发请求数（1–24）", this.contentLeft, 169, COLOR_LABEL, false);
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        } finally {
            TranslationGuard.exit();
        }
    }

    @Override
    public void removed() {
        ClientTranslationRuntime.setHideSensitive(false);
        this.testGeneration++;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            ScreenCompat.setScreen(this.minecraft, this.parent);
        }
    }
}
