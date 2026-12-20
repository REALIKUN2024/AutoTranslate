package com.ikun.autotranslate.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrototypeConfigTest {
    @TempDir
    Path tempDir;

    @Test
    void createsDeepSeekDefaultsOnFirstRun() throws Exception {
        Path file = tempDir.resolve("nested/config.json");
        PrototypeConfig config = PrototypeConfig.loadOrCreate(file);

        assertEquals(PrototypeConfig.PROVIDER_DEEPSEEK, config.provider);
        assertEquals("https://api.deepseek.com/chat/completions", config.deepseek.endpoint);
        assertEquals("deepseek-chat", config.deepseek.model);
        assertEquals("", config.deepseek.apiKey);
        assertTrue(Files.isRegularFile(file));
    }

    @Test
    void migratesLegacyOpenAiSectionWithoutLosingValues() throws Exception {
        Path file = tempDir.resolve("config.json");
        Files.writeString(file, """
                {
                  "enabled": true,
                  "provider": "openai",
                  "openai": {
                    "endpoint": "https://example.test/chat/completions",
                    "apiKey": "sk-legacy",
                    "model": "custom-model",
                    "timeoutSeconds": 45
                  }
                }
                """, StandardCharsets.UTF_8);

        PrototypeConfig config = PrototypeConfig.loadOrCreate(file);

        assertEquals("https://example.test/chat/completions", config.deepseek.endpoint);
        assertEquals("sk-legacy", config.deepseek.apiKey);
        assertEquals("custom-model", config.deepseek.model);
        assertEquals(45, config.deepseek.timeoutSeconds);
    }

    @Test
    void savesAndReloadsDeepSeekSettings() throws Exception {
        Path file = tempDir.resolve("config.json");
        PrototypeConfig config = new PrototypeConfig();
        config.enabled = false;
        config.deepseek.endpoint = " https://api.example.test/chat/completions ";
        config.deepseek.apiKey = " sk-test ";
        config.deepseek.model = " deepseek-chat ";
        PrototypeConfig.save(file, config);

        PrototypeConfig reloaded = PrototypeConfig.loadOrCreate(file);
        assertEquals(false, reloaded.enabled);
        assertEquals("https://api.example.test/chat/completions", reloaded.deepseek.endpoint);
        assertEquals("sk-test", reloaded.deepseek.apiKey);
        assertEquals("deepseek-chat", reloaded.deepseek.model);
    }

    @Test
    void copyIsIndependentFromTheOriginalDraft() {
        PrototypeConfig original = new PrototypeConfig();
        original.deepseek.apiKey = "sk-original";
        PrototypeConfig copy = original.copy();
        copy.deepseek.apiKey = "sk-changed";
        copy.enabled = false;

        assertNotSame(original, copy);
        assertNotSame(original.deepseek, copy.deepseek);
        assertEquals("sk-original", original.deepseek.apiKey);
        assertEquals(true, original.enabled);
    }

    @Test
    void concurrencyDefaultsToFiveAndIsClampedToTheConfiguredRange() {
        PrototypeConfig config = new PrototypeConfig();
        assertEquals(5, config.maxConcurrentRequests);
        config.maxConcurrentRequests = 0;
        config.normalize();
        assertEquals(1, config.maxConcurrentRequests);
        config.maxConcurrentRequests = 25;
        config.normalize();
        assertEquals(24, config.maxConcurrentRequests);
        config.maxConcurrentRequests = 12;
        config.normalize();
        assertEquals(12, config.maxConcurrentRequests);
    }

    @Test
    void ignoreDefaultsMatchTheConfirmedSelection() {
        PrototypeConfig.IgnoreSettings ignore = new PrototypeConfig().ignore;
        assertTrue(ignore.commandText);
        assertTrue(ignore.playerNames);
        assertTrue(ignore.signText);
        assertTrue(ignore.bookText);
        assertFalse(ignore.playerChat);
        assertTrue(ignore.textInputs);
        assertTrue(ignore.customItemText);
        assertFalse(ignore.commandFeedback);
        assertFalse(ignore.itemTooltips);
        assertFalse(ignore.otherChat);
    }

    @Test
    void edgeProviderFieldsDefaultAndNormalize() {
        PrototypeConfig config = new PrototypeConfig();
        assertEquals(PrototypeConfig.PROVIDER_DEEPSEEK, config.provider);
        assertEquals("zh-Hans", config.edgeTargetLanguage);
        config.provider = " EDGE ";
        config.edgeTargetLanguage = "en";
        config.normalize();
        assertEquals(PrototypeConfig.PROVIDER_EDGE, config.provider);
        assertEquals("en", config.edgeTargetLanguage);
        config.edgeTargetLanguage = "unsupported";
        config.normalize();
        assertEquals("zh-Hans", config.edgeTargetLanguage);
        PrototypeConfig copy = config.copy();
        assertEquals("edge", copy.provider);
        assertEquals("zh-Hans", copy.edgeTargetLanguage);
    }

    @Test
    void disabledModsDefaultEmptyAndNormalizeDuplicates() {
        PrototypeConfig config = new PrototypeConfig();
        assertTrue(config.disabledMods.isEmpty());
        config.disabledMods.add(" Create ");
        config.disabledMods.add("create");
        config.disabledMods.add("");
        config.disabledMods.add("JEI");
        config.normalize();
        assertEquals(new java.util.LinkedHashSet<>(java.util.List.of("create", "jei")), config.disabledMods);
        config.disabledMods = null;
        config.normalize();
        assertTrue(config.disabledMods.isEmpty());
    }
}
