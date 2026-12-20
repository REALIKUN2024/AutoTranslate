package com.ikun.autotranslate.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * Small JSON config for the feasibility prototype. It intentionally avoids
 * Forge's config system so the translation core stays easy to unit test.
 */
public final class PrototypeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final String PROVIDER_DEEPSEEK = "deepseek";
    public static final String PROVIDER_OFFLINE = "offline";
    public static final String PROVIDER_EDGE = "edge";
    public static final String DEFAULT_EDGE_TARGET_LANGUAGE = "zh-Hans";
    public static final String[] EDGE_TARGET_LANGUAGES = {
            DEFAULT_EDGE_TARGET_LANGUAGE, "zh-Hant", "en", "ja"
    };
    public static final int MIN_CONCURRENT_REQUESTS = 1;
    public static final int MAX_CONCURRENT_REQUESTS = 24;
    public static final int DEFAULT_CONCURRENT_REQUESTS = 5;

    public boolean enabled = true;
    /** "deepseek" uses the configured chat endpoint; "offline" is the bundled demo dictionary. */
    public String provider = PROVIDER_DEEPSEEK;
    /** Microsoft Edge anonymous translation target language (BCP-47 tag). */
    public String edgeTargetLanguage = DEFAULT_EDGE_TARGET_LANGUAGE;
    public int maxSourceLength = 1000;
    public int maxConcurrentRequests = DEFAULT_CONCURRENT_REQUESTS;
    /** Diagnostic only: log each new candidate string once. Off by default because chat is private. */
    public boolean debugLogMisses = false;
    public DeepSeekSettings deepseek = new DeepSeekSettings();
    public IgnoreSettings ignore = new IgnoreSettings();
    /** Lower-case mod ids whose text should always stay in its current language. */
    public LinkedHashSet<String> disabledMods = new LinkedHashSet<>();

    public static PrototypeConfig loadOrCreate(Path file) throws IOException {
        if (!Files.exists(file)) {
            PrototypeConfig config = new PrototypeConfig();
            save(file, config);
            return config;
        }

        JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
        if (!parsed.isJsonObject()) {
            throw new IOException("Config root must be a JSON object");
        }
        JsonObject root = parsed.getAsJsonObject();
        // The first feasibility prototype called this section "openai". Migrate it silently.
        if (!root.has("deepseek") && root.has("openai")) {
            root.add("deepseek", root.get("openai"));
            root.remove("openai");
        }

        PrototypeConfig config = GSON.fromJson(root, PrototypeConfig.class);
        if (config == null) {
            config = new PrototypeConfig();
        }
        config.normalize();
        return config;
    }

    public static void save(Path file, PrototypeConfig config) throws IOException {
        config.normalize();
        Path absolute = file.toAbsolutePath();
        Path parent = absolute.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = absolute.resolveSibling(absolute.getFileName() + ".tmp");
        Files.writeString(temp, GSON.toJson(config) + System.lineSeparator(), StandardCharsets.UTF_8);
        try {
            Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public PrototypeConfig copy() {
        PrototypeConfig copy = GSON.fromJson(GSON.toJson(this), PrototypeConfig.class);
        if (copy == null) {
            copy = new PrototypeConfig();
        }
        copy.normalize();
        return copy;
    }

    public void normalize() {
        if (provider == null || provider.isBlank()) {
            provider = PROVIDER_DEEPSEEK;
        } else {
            provider = provider.trim().toLowerCase(Locale.ROOT);
        }
        if (edgeTargetLanguage == null || edgeTargetLanguage.isBlank()) {
            edgeTargetLanguage = DEFAULT_EDGE_TARGET_LANGUAGE;
        } else {
            edgeTargetLanguage = edgeTargetLanguage.trim();
        }
        boolean validEdgeTarget = false;
        for (String language : EDGE_TARGET_LANGUAGES) {
            if (language.equals(edgeTargetLanguage)) {
                validEdgeTarget = true;
                break;
            }
        }
        if (!validEdgeTarget) {
            edgeTargetLanguage = DEFAULT_EDGE_TARGET_LANGUAGE;
        }
        if (maxSourceLength < 16) {
            maxSourceLength = 16;
        }
        if (maxConcurrentRequests < MIN_CONCURRENT_REQUESTS) {
            maxConcurrentRequests = MIN_CONCURRENT_REQUESTS;
        } else if (maxConcurrentRequests > MAX_CONCURRENT_REQUESTS) {
            maxConcurrentRequests = MAX_CONCURRENT_REQUESTS;
        }
        if (deepseek == null) {
            deepseek = new DeepSeekSettings();
        }
        deepseek.normalize();
        if (ignore == null) {
            ignore = new IgnoreSettings();
        }
        LinkedHashSet<String> normalizedDisabledMods = new LinkedHashSet<>();
        if (disabledMods != null) {
            for (String modId : disabledMods) {
                if (modId != null && !modId.isBlank()) {
                    normalizedDisabledMods.add(modId.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        disabledMods = normalizedDisabledMods;
    }

    /**
     * User-configurable ignore switches. The field defaults are also the
     * defaults for older config files that do not contain this section.
     */
    public static final class IgnoreSettings {
        /** 1: command input, autocomplete candidates and usage hints. */
        public boolean commandText = true;
        /** 2: player names, including names inside ordinary sentences. */
        public boolean playerNames = true;
        /** 3: sign editing, sign reading and in-world sign text. */
        public boolean signText = true;
        /** 4: book and quill editing, written books and hover previews. */
        public boolean bookText = true;
        /** 5: chat messages sent by players. */
        public boolean playerChat = false;
        /** 6: all ordinary EditBox contents. */
        public boolean textInputs = true;
        /** 7: player-customised item names and lore. */
        public boolean customItemText = true;
        /** 8: command feedback and natural-language command errors. */
        public boolean commandFeedback = false;
        /** 12: all item tooltip text. */
        public boolean itemTooltips = false;
        /** 13: chat lines other than player messages. */
        public boolean otherChat = false;
    }

    public static final class DeepSeekSettings {
        public String endpoint = "https://api.deepseek.com/chat/completions";
        public String apiKey = "";
        public String model = "deepseek-chat";
        public int timeoutSeconds = 30;

        public void normalize() {
            if (endpoint == null || endpoint.isBlank()) {
                endpoint = "https://api.deepseek.com/chat/completions";
            } else {
                endpoint = endpoint.trim();
            }
            if (model == null || model.isBlank()) {
                model = "deepseek-chat";
            } else {
                model = model.trim();
            }
            if (apiKey == null) {
                apiKey = "";
            } else {
                apiKey = apiKey.trim();
            }
            if (timeoutSeconds < 5) {
                timeoutSeconds = 5;
            } else if (timeoutSeconds > 120) {
                timeoutSeconds = 120;
            }
        }
    }
}
