package com.ikun.autotranslate.client;

import com.ikun.autotranslate.config.PrototypeConfig;
import com.ikun.autotranslate.translation.FileTranslationCache;
import com.ikun.autotranslate.translation.ModSourceRegistry;
import com.ikun.autotranslate.translation.EdgeTranslationProvider;
import com.ikun.autotranslate.translation.OfflineDictionaryProvider;
import com.ikun.autotranslate.translation.OpenAiCompatibleProvider;
import com.ikun.autotranslate.translation.PlayerContentRegistry;
import com.ikun.autotranslate.translation.PlayerNameRegistry;
import com.ikun.autotranslate.translation.CommandContextPolicy;
import com.ikun.autotranslate.translation.TranslationProvider;
import com.ikun.autotranslate.translation.TranslationService;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ClientTranslationRuntime {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static final String TARGET_LANGUAGE = "zh-CN";
    private static final String[] API_KEY_ENVIRONMENT_VARIABLES = {"DEEPSEEK_API_KEY", "AUTOTRANSLATE_API_KEY"};

    private static Path configDir;
    private static Path configFile;
    private static Path configuredConfigDir;
    private static volatile PrototypeConfig config;
    private static volatile FileTranslationCache cache;
    private static volatile TranslationService service;
    private static volatile String sensitiveText;
    private static volatile boolean hideSensitive;
    private static boolean shutdownHookRegistered;
    private static volatile boolean tooltipTextClassification;
    private static volatile boolean contextScopedSigns;
    private static volatile long stateGeneration;
    private static volatile boolean allModsDisabled;
    private static final int MAX_PERSISTED_CUSTOM_ITEM_NAMES = 2000;
    private static final java.util.LinkedHashSet<String> PERSISTED_CUSTOM_ITEM_NAMES = new java.util.LinkedHashSet<>();
    private static Path customItemNamesFile;

    private ClientTranslationRuntime() {
    }

    /** Called by each loader adapter with its platform config directory. */
    public static synchronized void setConfigDir(Path directory) {
        configuredConfigDir = directory;
    }

    public static synchronized void initialize() {
        if (config != null) {
            return;
        }

        if (configuredConfigDir == null) {
            throw new IllegalStateException("Auto Translate config directory was not set by the loader adapter");
        }
        configDir = configuredConfigDir;
        configFile = configDir.resolve("config.json");
        loadCustomItemNames();
        PrototypeConfig loaded;
        try {
            loaded = PrototypeConfig.loadOrCreate(configFile);
        } catch (Exception exception) {
            LOGGER.error("Could not load config {}; starting disabled until Config is saved: {}",
                    configFile, exception.toString());
            backupUnreadableConfig();
            loaded = new PrototypeConfig();
            loaded.enabled = false;
        }

        config = loaded;
        cache = openCache(loaded);
        if (!shutdownHookRegistered) {
            shutdownHookRegistered = true;
            Runtime.getRuntime().addShutdownHook(new Thread(ClientTranslationRuntime::shutdown, "autotranslate-shutdown"));
        }
        applyRuntimeState(loaded);
    }

    private static void backupUnreadableConfig() {
        if (configFile == null || !Files.isRegularFile(configFile)) {
            return;
        }
        try {
            Path backup = configFile.resolveSibling(configFile.getFileName() + ".corrupt");
            Files.move(configFile, backup, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("Moved unreadable config to {}", backup);
        } catch (IOException exception) {
            LOGGER.warn("Could not back up unreadable config: {}", exception.toString());
        }
    }

    private static void applyRuntimeState(PrototypeConfig current) {
        stateGeneration++;
        allModsDisabled = ModSourceRegistry.areAllLoadedModsDisabled(current.disabledMods);
        TextTranslation.clearIgnoredSignSequences();
        String sensitive = resolveApiKey(current);
        setSensitiveText(sensitive);
        setHideSensitive(false);
        stopService();
        FileTranslationCache desiredCache = openCache(current);
        if (cache == null || !cache.file().equals(desiredCache.file())) {
            cache = desiredCache;
        }
        if (cache != null && cache.scrubSensitive(sensitive) > 0) {
            cache.save();
            LOGGER.info("Removed sensitive entries from translation cache");
        }
        if (!current.enabled) {
            LOGGER.info("Auto translation is disabled in {}", configFile);
            return;
        }

        TranslationProvider provider = createProvider(current);
        if (provider == null) {
            return;
        }
        String targetLanguage = PrototypeConfig.PROVIDER_EDGE.equalsIgnoreCase(current.provider)
                ? current.edgeTargetLanguage : "zh-CN";
        service = new TranslationService(provider, cache, current.maxSourceLength, current.debugLogMisses,
                current.maxConcurrentRequests, current.ignore.playerNames, targetLanguage);
        if (PrototypeConfig.PROVIDER_EDGE.equalsIgnoreCase(current.provider)) {
            LOGGER.info("Auto translation active: provider=edge, target={}, cachedEntries={}, cacheFile={}",
                    current.edgeTargetLanguage, cache.size(), cache.file());
        } else {
            LOGGER.info("Auto translation active: provider={}, model={}, endpoint={}, cachedEntries={}, cacheFile={}",
                    current.provider, current.deepseek.model, current.deepseek.endpoint, cache.size(), cache.file());
        }
    }

    private static FileTranslationCache openCache(PrototypeConfig current) {
        if (PrototypeConfig.PROVIDER_EDGE.equalsIgnoreCase(current.provider)) {
            String target = current.edgeTargetLanguage == null ? "zh-Hans" : current.edgeTargetLanguage;
            String safeTarget = target.replaceAll("[^A-Za-z0-9_-]", "_");
            return new FileTranslationCache(configDir.resolve("cache_edge_" + safeTarget + ".json"), target);
        }
        return new FileTranslationCache(configDir.resolve("cache_zh-CN.json"), TARGET_LANGUAGE);
    }

    private static TranslationProvider createProvider(PrototypeConfig current) {
        String requested = current.provider.toLowerCase(Locale.ROOT);
        if (PrototypeConfig.PROVIDER_OFFLINE.equals(requested)) {
            LOGGER.info("Using offline demo dictionary (provider=offline); this is not real translation");
            return OfflineDictionaryProvider.load(configDir.resolve("dictionary_zh_cn.json"));
        }

        if (PrototypeConfig.PROVIDER_EDGE.equals(requested)) {
            LOGGER.info("Using Microsoft Edge anonymous translation (experimental): target={}",
                    current.edgeTargetLanguage);
            return new EdgeTranslationProvider(current.edgeTargetLanguage);
        }

        if (PrototypeConfig.PROVIDER_DEEPSEEK.equals(requested)
                || "openai".equals(requested)
                || "openai_compatible".equals(requested)) {
            String apiKey = resolveApiKey(current);
            if (apiKey.isBlank()) {
                LOGGER.info("DeepSeek API key is not configured. Open Mods > Auto Translate > Config to set it.");
                return null;
            }
            try {
                LOGGER.info("Using DeepSeek chat completions: model={}, endpoint={}, keySource={}",
                        current.deepseek.model, current.deepseek.endpoint,
                        isUsingEnvironmentApiKey(current) ? "environment" : "config");
                return new OpenAiCompatibleProvider(
                        current.deepseek.endpoint,
                        apiKey,
                        current.deepseek.model,
                        current.deepseek.timeoutSeconds);
            } catch (Exception exception) {
                LOGGER.warn("Invalid DeepSeek configuration ({}); translation is idle", exception.toString());
                return null;
            }
        }

        LOGGER.warn("Unknown provider '{}'; translation is idle", current.provider);
        return null;
    }

    /**
     * Returns the effective API key: explicit config value first, then the
     * DEEPSEEK_API_KEY / AUTOTRANSLATE_API_KEY environment variables.
     */
    public static String resolveApiKey(PrototypeConfig candidate) {
        if (candidate != null && candidate.deepseek != null && candidate.deepseek.apiKey != null
                && !candidate.deepseek.apiKey.isBlank()) {
            return candidate.deepseek.apiKey.strip();
        }
        for (String variable : API_KEY_ENVIRONMENT_VARIABLES) {
            String value = System.getenv(variable);
            if (value != null && !value.isBlank()) {
                return value.strip();
            }
        }
        return "";
    }

    public static boolean isUsingEnvironmentApiKey(PrototypeConfig candidate) {
        boolean blankInConfig = candidate == null || candidate.deepseek == null
                || candidate.deepseek.apiKey == null || candidate.deepseek.apiKey.isBlank();
        if (!blankInConfig) {
            return false;
        }
        for (String variable : API_KEY_ENVIRONMENT_VARIABLES) {
            String value = System.getenv(variable);
            if (value != null && !value.isBlank()) {
                return true;
            }
        }
        return false;
    }

    public static synchronized PrototypeConfig getConfig() {
        PrototypeConfig current = config;
        return current == null ? new PrototypeConfig() : current.copy();
    }

    /**
     * Saves the form values to disk and restarts the translation worker with
     * the new endpoint/key/model immediately. Must be called on the client thread.
     */
    public static synchronized void applyConfig(PrototypeConfig updated) throws IOException {
        if (configFile == null) {
            throw new IllegalStateException("Auto translation runtime is not initialized");
        }
        if (updated == null) {
            throw new IllegalArgumentException("config must not be null");
        }
        PrototypeConfig copy = updated.copy();
        PrototypeConfig.save(configFile, copy);
        config = copy;
        LOGGER.info("Config saved to {}", configFile);
        applyRuntimeState(copy);
    }

    public static int cacheSize() {
        FileTranslationCache current = cache;
        return current == null ? 0 : current.size();
    }

    public static List<FileTranslationCache.CacheEntry> cacheEntries() {
        FileTranslationCache current = cache;
        return current == null ? List.of() : current.snapshot();
    }

    public static boolean setCacheEntryEnabled(String source, boolean enabled) {
        FileTranslationCache current = cache;
        if (current == null || !current.setEnabled(source, enabled)) {
            return false;
        }
        current.save();
        return true;
    }

    /**
     * Clears both the in-memory and on-disk translation memory immediately.
     * In-flight provider responses from the previous cache generation are
     * discarded by TranslationService, so they cannot refill the cache.
     */
    public static synchronized int clearCache() {
        FileTranslationCache current = cache;
        if (current == null) {
            return 0;
        }
        int removed = current.size();
        current.clear();
        current.save();
        restoreCustomItemNames();
        stateGeneration++;
        TextTranslation.clearIgnoredSignSequences();
        LOGGER.info("Translation cache cleared from Config screen ({} entries)", removed);
        return removed;
    }

    private static synchronized void loadCustomItemNames() {
        customItemNamesFile = configDir.resolve("player_item_names.txt");
        PERSISTED_CUSTOM_ITEM_NAMES.clear();
        if (!Files.isRegularFile(customItemNamesFile)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(customItemNamesFile, java.nio.charset.StandardCharsets.UTF_8)) {
                String name = line.strip();
                if (!name.isEmpty() && name.length() <= 256) {
                    PERSISTED_CUSTOM_ITEM_NAMES.add(name);
                    PlayerContentRegistry.rememberCustomItemText(name);
                }
            }
            while (PERSISTED_CUSTOM_ITEM_NAMES.size() > MAX_PERSISTED_CUSTOM_ITEM_NAMES) {
                java.util.Iterator<String> iterator = PERSISTED_CUSTOM_ITEM_NAMES.iterator();
                iterator.next();
                iterator.remove();
            }
        } catch (Exception exception) {
            LOGGER.warn("Could not load persisted player item names: {}", exception.toString());
        }
    }

    private static synchronized void saveCustomItemNames() {
        if (customItemNamesFile == null) {
            return;
        }
        try {
            Path parent = customItemNamesFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = customItemNamesFile.resolveSibling(customItemNamesFile.getFileName() + ".tmp");
            Files.write(temp, new ArrayList<>(PERSISTED_CUSTOM_ITEM_NAMES),
                    java.nio.charset.StandardCharsets.UTF_8);
            Files.move(temp, customItemNamesFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception exception) {
            LOGGER.warn("Could not save persisted player item names: {}", exception.toString());
        }
    }

    private static synchronized void restoreCustomItemNames() {
        for (String name : PERSISTED_CUSTOM_ITEM_NAMES) {
            PlayerContentRegistry.rememberCustomItemText(name);
        }
    }

    public static boolean isActive() {
        return service != null;
    }

    public static void rememberPlayerMessage(String plainText) {
        PlayerNameRegistry.rememberFromChatLine(plainText);
        PlayerContentRegistry.rememberPlayerMessage(plainText);
    }

    public static void rememberPlayerLine(String plainText) {
        PlayerContentRegistry.rememberPlayerLine(plainText);
    }

    public static void rememberCommandMessage(String plainText) {
        PlayerContentRegistry.rememberCommandMessage(plainText);
    }

    public static void rememberCommandLine(String plainText) {
        PlayerContentRegistry.rememberCommandLine(plainText);
    }

    public static void rememberOtherChatMessage(String plainText) {
        PlayerContentRegistry.rememberOtherChatMessage(plainText);
        if (System.currentTimeMillis() - lastOutgoingCommandAtMs <= 6000L) {
            PlayerContentRegistry.rememberCommandFeedback(plainText);
        }
    }

    public static void rememberOtherChatLine(String plainText) {
        PlayerContentRegistry.rememberOtherChatLine(plainText);
        if (System.currentTimeMillis() - lastOutgoingCommandAtMs <= 6000L) {
            PlayerContentRegistry.rememberCommandFeedback(plainText);
        }
    }

    public static void rememberOutgoingMessage(String plainText) {
        if (plainText != null && plainText.strip().startsWith("/")) {
            lastOutgoingCommandAtMs = System.currentTimeMillis();
        }
        PlayerContentRegistry.rememberOutgoingMessage(plainText);
    }

    public static synchronized void rememberCustomItemText(String plainText) {
        if (plainText == null) {
            return;
        }
        String name = plainText.strip();
        if (name.isEmpty()) {
            return;
        }
        PlayerContentRegistry.rememberCustomItemText(name);
        if (name.length() <= 256 && PERSISTED_CUSTOM_ITEM_NAMES.add(name)) {
            while (PERSISTED_CUSTOM_ITEM_NAMES.size() > MAX_PERSISTED_CUSTOM_ITEM_NAMES) {
                java.util.Iterator<String> iterator = PERSISTED_CUSTOM_ITEM_NAMES.iterator();
                iterator.next();
                iterator.remove();
            }
            saveCustomItemNames();
        }
    }

    public static void rememberPlayerName(String name) {
        PlayerNameRegistry.remember(name);
    }

    public static void rememberOutgoingCommand(String command) {
        lastOutgoingCommandAtMs = System.currentTimeMillis();
    }

    public static void rememberTooltipText(String plainText) {
        PlayerContentRegistry.rememberTooltipText(plainText);
    }

    public static void rememberSignLine(String plainText) {
        PlayerContentRegistry.rememberSignLine(plainText);
    }

    public static boolean isPlayerAuthored(String plainText) {
        return PlayerContentRegistry.isPlayerChat(plainText);
    }

    /**
     * The server sends the command-context line as a second system chat message
     * ("waypoint move 10&lt;--[HERE]"). Only this line is protected; the error
     * header before it remains normal translatable chat.
     */
    public static boolean isCommandContextMessage(Component component) {
        if (component == null) {
            return false;
        }
        List<String> keys = new ArrayList<>();
        collectTranslationKeys(component, keys);
        return CommandContextPolicy.isCommandContext(component.getString(), keys);
    }

    private static void collectTranslationKeys(Component component, List<String> keys) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            keys.add(translatable.getKey());
        }
        for (Component sibling : component.getSiblings()) {
            collectTranslationKeys(sibling, keys);
        }
    }

    private static volatile long lastOutgoingCommandAtMs;

    public static boolean shouldIgnoreCommandText() {
        PrototypeConfig c = config;
        return c == null || c.ignore.commandText;
    }

    public static boolean shouldIgnoreSigns() {
        PrototypeConfig c = config;
        return c == null || c.ignore.signText;
    }

    public static boolean shouldIgnoreBooks() {
        PrototypeConfig c = config;
        return c == null || c.ignore.bookText;
    }

    public static boolean shouldIgnoreTextInputs() {
        PrototypeConfig c = config;
        return c == null || c.ignore.textInputs;
    }

    private static boolean isExcludedBySettings(String source) {
        if (PlayerContentRegistry.isCommandContext(source)
                || source.contains(CommandContextPolicy.HERE_MARKER)) {
            return true;
        }
        PrototypeConfig c = config;
        if (c == null) {
            return false;
        }
        PrototypeConfig.IgnoreSettings ignore = c.ignore;
        return (ignore.playerChat && PlayerContentRegistry.isPlayerChat(source))
                || (ignore.otherChat && PlayerContentRegistry.isOtherChat(source))
                || (ignore.commandFeedback && PlayerContentRegistry.isCommandFeedback(source))
                || (!tooltipTextClassification && ignore.customItemText
                    && PlayerContentRegistry.isCustomItemText(source))
                || (ignore.itemTooltips && PlayerContentRegistry.isTooltipText(source))
                || (!contextScopedSigns && ignore.signText && PlayerContentRegistry.isSignText(source));
    }

    public static void clearPlayerContent() {
        PlayerContentRegistry.clear();
        PlayerNameRegistry.clear();
        lastOutgoingCommandAtMs = 0L;
        restoreCustomItemNames();
    }

    /** Enables context-scoped custom-item filtering when the loader records tooltip lines. */
    public static void enableTooltipTextClassification() {
        try {
            // 26.1.2 still calls its HUD class Gui; only 26.2+ has the Hud guard mixin.
            Class.forName("net.minecraft.client.gui.Hud", false,
                    ClientTranslationRuntime.class.getClassLoader());
            tooltipTextClassification = true;
        } catch (ClassNotFoundException ignored) {
            // Keep the legacy global fallback on 26.1.2 until it has a Gui HUD guard.
        }
    }

    public static void enableContextScopedSigns() {
        contextScopedSigns = true;
    }

    public static long stateGeneration() {
        return stateGeneration;
    }

    public static boolean shouldIgnoreCustomItemText() {
        PrototypeConfig current = config;
        return current != null && current.ignore != null && current.ignore.customItemText;
    }

    public static void setAvailableMods(List<ModSourceRegistry.ModEntry> mods) {
        ModSourceRegistry.setLoadedMods(mods);
        PrototypeConfig current = config;
        allModsDisabled = current != null && ModSourceRegistry.areAllLoadedModsDisabled(current.disabledMods);
    }

    public static List<ModSourceRegistry.ModEntry> availableMods() {
        return ModSourceRegistry.loadedMods();
    }

    /** Remembers the mod(s) behind a component before it is flattened for rendering. */
    public static void rememberModSource(Component source, String plainText) {
        if (source == null || plainText == null || plainText.isBlank()) {
            return;
        }
        List<String> keys = new ArrayList<>();
        collectTranslationKeys(source, keys);
        if (!keys.isEmpty()) {
            ModSourceRegistry.rememberSourceOwners(plainText, keys);
        }
    }

    /**
     * Marks the API key currently shown by the config screen. While masked it
     * must never reach the font layer as plain text, and even when revealed it
     * must never be sent to the translation provider.
     */
    public static void setSensitiveText(String text) {
        sensitiveText = (text == null || text.isEmpty()) ? null : text;
    }

    public static void setHideSensitive(boolean hide) {
        hideSensitive = hide;
    }

    public static void clearSensitiveText() {
        sensitiveText = null;
        hideSensitive = false;
    }

    public static boolean isSensitiveText(String source) {
        if (source == null || source.isEmpty()) {
            return false;
        }
        String candidate = source.trim();
        return matchesSensitiveKey(candidate);
    }

    public static String protectSensitive(String source) {
        if (source == null || source.isEmpty()) {
            return source;
        }
        String candidate = source.trim();
        if (!matchesSensitiveKey(candidate)) {
            return source;
        }
        return hideSensitive ? "*".repeat(source.length()) : source;
    }

    private static boolean matchesSensitiveKey(String candidate) {
        String sensitive = sensitiveText;
        if (sensitive == null || candidate.isEmpty()) {
            return false;
        }
        if (!candidate.startsWith("sk-") || candidate.length() < 6) {
            return false;
        }
        for (int i = 0; i + 6 <= candidate.length(); i++) {
            if (sensitive.contains(candidate.substring(i, i + 6))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Called from the Font mixin for every candidate string. Must stay
     * non-blocking because it runs on the render thread.
     */
    public static String translate(String source) {
        if (source == null) {
            return null;
        }
        if (isSensitiveText(source)) {
            return protectSensitive(source);
        }
        PrototypeConfig currentConfig = config;
        if (currentConfig != null
                && (allModsDisabled
                || ModSourceRegistry.isBlockedByDisabledMod(source, currentConfig.disabledMods))) {
            return source;
        }
        TranslationService current = service;
        if (current == null || TranslationGuard.isSuppressed()
                || isExcludedBySettings(source)) {
            return source;
        }
        return current.translate(source);
    }

    private static void stopService() {
        TranslationService current = service;
        service = null;
        if (current != null) {
            current.close();
        }
    }

    private static void shutdown() {
        TranslationService current = service;
        service = null;
        if (current != null) {
            current.close();
        }
    }
}
