package com.ikun.autotranslate.translation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileTranslationCacheTest {
    @TempDir
    Path tempDir;

    @Test
    void persistsAndReloadsTranslations() {
        Path file = tempDir.resolve("nested/cache_zh-CN.json");
        FileTranslationCache cache = new FileTranslationCache(file, "zh-CN");
        cache.put("Singleplayer", "单人游戏");
        cache.put("Options...", "选项...");
        cache.put("Same", "Same");
        cache.save();

        assertTrue(Files.isRegularFile(file));
        FileTranslationCache reloaded = new FileTranslationCache(file, "zh-CN");
        assertEquals("单人游戏", reloaded.get("Singleplayer"));
        assertEquals("选项...", reloaded.get("Options..."));
        assertEquals("Same", reloaded.get("Same"));
        assertEquals(3, reloaded.size());
        assertTrue(reloaded.isKnownTranslation("Same"));
    }

    @Test
    void ignoresCacheForAnotherTargetLanguage() {
        Path file = tempDir.resolve("cache_zh-CN.json");
        FileTranslationCache cache = new FileTranslationCache(file, "zh-CN");
        cache.put("Singleplayer", "单人游戏");
        cache.save();

        FileTranslationCache otherLanguage = new FileTranslationCache(file, "ja-JP");
        assertEquals(0, otherLanguage.size());
        assertNull(otherLanguage.get("Singleplayer"));
    }

    @Test
    void malformedCacheDoesNotPreventStartup() throws Exception {
        Path file = tempDir.resolve("cache_zh-CN.json");
        Files.writeString(file, "{ this is not valid json");

        FileTranslationCache cache = new FileTranslationCache(file, "zh-CN");
        assertEquals(0, cache.size());
    }

    @Test
    void clearEmptiesMemoryAndDisk() {
        Path file = tempDir.resolve("cache_zh-CN.json");
        FileTranslationCache cache = new FileTranslationCache(file, "zh-CN");
        cache.put("Singleplayer", "单人游戏");
        cache.put("Minecraft Realms", "Minecraft Realms");
        cache.save();

        cache.clear();
        cache.save();

        assertEquals(0, cache.size());
        assertNull(cache.get("Singleplayer"));
        assertEquals(0, new FileTranslationCache(file, "zh-CN").size());
    }

    @Test
    void scrubSensitiveRemovesKeyFromSourcesAndValuesAndInvalidatesOldWrites() {
        Path file = tempDir.resolve("cache_zh-CN.json");
        FileTranslationCache cache = new FileTranslationCache(file, "zh-CN");
        String key = "sk-example-secret-value";
        cache.put("deepseek-chat", "深度求索聊天");
        cache.put(key, key);
        cache.put("Key was " + key, "旧译文");
        cache.save();
        long oldGeneration = cache.generation();

        assertEquals(2, cache.scrubSensitive(key));
        assertNull(cache.get(key));
        assertNull(cache.get("Key was " + key));
        assertEquals("深度求索聊天", cache.get("deepseek-chat"));
        assertTrue(cache.generation() != oldGeneration);
        assertTrue(!cache.putIfGeneration(key, key, oldGeneration),
                "an old in-flight response must not write the key back");
        cache.save();

        FileTranslationCache reloaded = new FileTranslationCache(file, "zh-CN");
        assertEquals(1, reloaded.size());
        assertNull(reloaded.get(key));
    }

    @Test
    void disabledStateIsPersistedWithoutDeletingTheTranslation() {
        Path file = tempDir.resolve("cache_zh-CN.json");
        FileTranslationCache cache = new FileTranslationCache(file, "zh-CN");
        cache.put("Options...", "选项...");
        assertTrue(cache.isEnabled("Options..."));
        assertTrue(cache.setEnabled("Options...", false));
        cache.save();

        FileTranslationCache reloaded = new FileTranslationCache(file, "zh-CN");
        assertEquals("选项...", reloaded.get("Options..."));
        assertFalse(reloaded.isEnabled("Options..."));
        assertEquals(1, reloaded.size());
        assertEquals(1, reloaded.snapshot().size());
        assertFalse(reloaded.snapshot().get(0).enabled());
        assertTrue(reloaded.setEnabled("Options...", true));
        assertTrue(reloaded.isEnabled("Options..."));
    }
}
