package com.ikun.autotranslate.translation;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerNameProtectionTest {
    @AfterEach
    void clearNames() {
        PlayerNameRegistry.clear();
    }

    @Test
    void masksNamesWithBoundariesAndRestoresThemInTheResult() {
        PlayerNameProtection.Masked masked = PlayerNameProtection.mask(
                "Alice joined the game; Malice stayed.", List.of("Alice"));
        assertEquals("[[AT_PN_0]] joined the game; Malice stayed.", masked.text());
        assertEquals("Alice 加入了游戏；Malice 留下了。", masked.restore("[[AT_PN_0]] 加入了游戏；Malice 留下了。"));
    }

    @Test
    void missingPlaceholderIsRejectedRatherThanCachingALostName() {
        PlayerNameProtection.Masked masked = PlayerNameProtection.mask("Alice joined the game", List.of("Alice"));
        assertNull(masked.restore("爱丽丝加入了游戏"));
    }

    @Test
    void nameOnlyLinesHaveNoTranslatableTextLeft() {
        assertFalse(PlayerNameProtection.hasOtherTranslatableText("Alice", List.of("Alice"), 1000));
        assertTrue(PlayerNameProtection.hasOtherTranslatableText("Alice joined the game", List.of("Alice"), 1000));
    }

    @Test
    void chatLineNamesAreRememberedAndSnapshotIsLongestFirst() {
        PlayerNameRegistry.rememberFromChatLine("<Alice> hello <Bob>");
        PlayerNameRegistry.remember("AliceLonger");
        assertEquals(List.of("AliceLonger", "Alice"), PlayerNameRegistry.snapshot());
        assertTrue(PlayerNameRegistry.snapshot().size() >= 1);
        assertNotNull(PlayerNameProtection.mask("AliceLonger", PlayerNameRegistry.snapshot()));
    }

    @Test
    void pureChineseTextIsAllowedForNonSimplifiedTargetsEvenWhenNamesAreProtected() {
        assertFalse(PlayerNameProtection.hasOtherTranslatableText("单人游戏", List.of(), 1000, "zh-Hans"));
        assertTrue(PlayerNameProtection.hasOtherTranslatableText("单人游戏", List.of(), 1000, "zh-Hant"));
        assertTrue(PlayerNameProtection.hasOtherTranslatableText("单人游戏", List.of("Alice"), 1000, "zh-Hant"));
        assertTrue(PlayerNameProtection.hasOtherTranslatableText("Alice 加入了游戏", List.of("Alice"), 1000, "zh-Hant"));
    }
}
