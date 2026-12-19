package com.ikun.autotranslate.translation;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerContentRegistryTest {
    @BeforeEach
    @AfterEach
    void resetRegistry() {
        PlayerContentRegistry.clear();
    }

    @Test
    void remembersWholePlayerMessagesAndTheirWrappedLinesExactly() {
        PlayerContentRegistry.rememberPlayerMessage("Dev: hello world");
        PlayerContentRegistry.rememberPlayerLine("  this is a wrapped line  ");

        assertTrue(PlayerContentRegistry.isUntranslatable("Dev: hello world"));
        assertTrue(PlayerContentRegistry.isUntranslatable("  Dev: hello world  "));
        assertTrue(PlayerContentRegistry.isUntranslatable("this is a wrapped line"));
        assertFalse(PlayerContentRegistry.isUntranslatable("this is a wrapped"));
        assertFalse(PlayerContentRegistry.isUntranslatable("Options..."));
    }

    @Test
    void remembersLocallyTypedTextEvenWhenServerEchoAddsADecoratedPrefix() {
        PlayerContentRegistry.rememberOutgoingMessage("hello world");

        assertTrue(PlayerContentRegistry.isUntranslatable("hello world"));
        assertTrue(PlayerContentRegistry.isUntranslatable("<Dev> hello world"));
        assertTrue(PlayerContentRegistry.isUntranslatable("[VIP] Dev: hello world"));
        assertFalse(PlayerContentRegistry.isUntranslatable("say hello world again"));
        assertFalse(PlayerContentRegistry.isUntranslatable("Options..."));
    }

    @Test
    void clearForgetsRememberedPlayerText() {
        PlayerContentRegistry.rememberOutgoingMessage("hello world");
        PlayerContentRegistry.rememberPlayerMessage("Dev: hello world");
        PlayerContentRegistry.clear();

        assertFalse(PlayerContentRegistry.isUntranslatable("hello world"));
        assertFalse(PlayerContentRegistry.isUntranslatable("Dev: hello world"));
    }
}
