package com.ikun.autotranslate.translation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslationPolicyTest {
    @Test
    void acceptsCommonNonChineseLanguages() {
        assertTrue(TranslationPolicy.shouldTranslate("Singleplayer", 1000));
        assertTrue(TranslationPolicy.shouldTranslate("Options...", 1000));
        assertTrue(TranslationPolicy.shouldTranslate("Привет, мир", 1000));
        assertTrue(TranslationPolicy.shouldTranslate("こんにちは", 1000));
        assertTrue(TranslationPolicy.shouldTranslate("안녕하세요", 1000));
        assertTrue(TranslationPolicy.shouldTranslate("Bonjour le monde", 1000));
    }

    @Test
    void skipsChineseAndNonLinguisticContent() {
        assertFalse(TranslationPolicy.shouldTranslate("你好，世界", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("按 E 打开背包", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("12345", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("+---+-+", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("FPS", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("GPU", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("minecraft:stone", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("/give @s stone", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("https://example.com/hello", 1000));
        assertFalse(TranslationPolicy.shouldTranslate("   ", 1000));
    }

    @Test
    void enforcesMaxSourceLength() {
        assertFalse(TranslationPolicy.shouldTranslate("Hello world", 5));
        assertTrue(TranslationPolicy.shouldTranslate("Hello", 5));
    }

    @Test
    void allowsChineseSourceWhenEdgeTargetIsNotSimplifiedChinese() {
        assertFalse(TranslationPolicy.shouldTranslate("你好，世界", 1000, "zh-Hans"));
        assertFalse(TranslationPolicy.shouldTranslate("你好，世界", 1000, "zh-CN"));
        assertTrue(TranslationPolicy.shouldTranslate("你好，世界", 1000, "zh-Hant"));
        assertTrue(TranslationPolicy.shouldTranslate("你好，世界", 1000, "en"));
        assertTrue(TranslationPolicy.shouldTranslate("你好，世界", 1000, "ja"));
        assertTrue(TranslationPolicy.shouldTranslate("按 E 打开背包", 1000, "en"));
        assertTrue(TranslationPolicy.shouldTranslate("你好 GPU", 1000, "en"));
        assertFalse(TranslationPolicy.shouldTranslate("12345", 1000, "en"));
        assertFalse(TranslationPolicy.shouldTranslate("GPU", 1000, "en"));
        assertFalse(TranslationPolicy.shouldTranslate("minecraft:stone", 1000, "en"));
        assertFalse(TranslationPolicy.shouldTranslate("/give @s stone", 1000, "en"));
        assertTrue(TranslationPolicy.shouldTranslate("Singleplayer", 1000, "zh-Hant"));
    }
}
