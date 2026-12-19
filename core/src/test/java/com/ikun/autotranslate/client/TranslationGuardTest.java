package com.ikun.autotranslate.client;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslationGuardTest {
    @AfterEach
    void resetDepth() {
        while (TranslationGuard.isSuppressed()) {
            TranslationGuard.exit();
        }
    }

    @Test
    void nestedGuardsKeepSuppressionUntilTheOuterScopeEnds() {
        assertFalse(TranslationGuard.isSuppressed());

        TranslationGuard.enter();
        assertTrue(TranslationGuard.isSuppressed());
        TranslationGuard.enter();
        assertTrue(TranslationGuard.isSuppressed());
        TranslationGuard.exit();
        assertTrue(TranslationGuard.isSuppressed());
        TranslationGuard.exit();
        assertFalse(TranslationGuard.isSuppressed());
    }
}
