package com.ikun.autotranslate.translation;

/**
 * Identifies only the command-context line (for example
 * "waypoint move 10<--[HERE]"), not the natural-language error header that the
 * server sends right before it. The header stays translatable.
 */
public final class CommandContextPolicy {
    public static final String HERE_MARKER = "<--[HERE]";
    public static final String HERE_TRANSLATION_KEY = "command.context.here";

    private CommandContextPolicy() {
    }

    public static boolean isCommandContext(String plainText, Iterable<String> translationKeys) {
        if (plainText != null && plainText.contains(HERE_MARKER)) {
            return true;
        }
        if (translationKeys != null) {
            for (String key : translationKeys) {
                if (HERE_TRANSLATION_KEY.equals(key)) {
                    return true;
                }
            }
        }
        return false;
    }
}
