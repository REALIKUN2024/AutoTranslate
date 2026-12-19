package com.ikun.autotranslate.translation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandContextPolicyTest {
    @Test
    void protectsCommandContextLinesByMarkerOrTranslationKey() {
        assertTrue(CommandContextPolicy.isCommandContext("waypoint<--[HERE]", List.of()));
        assertTrue(CommandContextPolicy.isCommandContext("waypoint move 10<--[HERE]", List.of()));
        assertTrue(CommandContextPolicy.isCommandContext(
                "路径点移动 10（本地化标记）", List.of("command.context.here")));
    }

    @Test
    void leavesNaturalLanguageCommandErrorsTranslatable() {
        assertFalse(CommandContextPolicy.isCommandContext(
                "Unknown or incomplete command, see below for error", List.of()));
        assertFalse(CommandContextPolicy.isCommandContext(
                "Unknown or incomplete command, see below for error", List.of("command.unknown.command")));
        assertFalse(CommandContextPolicy.isCommandContext(
                "Incorrect argument for command at position 12", List.of()));
    }

    @Test
    void doesNotProtectNormalUiOrCommandFeedback() {
        assertFalse(CommandContextPolicy.isCommandContext("Options...", List.of("menu.options")));
        assertFalse(CommandContextPolicy.isCommandContext(
                "Summoned new Iron Golem", List.of("commands.gamemode.success.self")));
        assertFalse(CommandContextPolicy.isCommandContext(null, null));
    }
}
