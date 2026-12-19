package com.ikun.autotranslate.translation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Set;

/**
 * Bounded, in-memory sets of player/server-authored text. The sets classify
 * strings so the runtime can apply the individually configurable ignore
 * switches without sending ignored text to the provider or storing it in the
 * translation cache.
 */
public final class PlayerContentRegistry {
    /**
     * Zero-width formatting-code marker added only to tooltip lines authored
     * through an anvil. It is stripped by TextTranslation; even on a path that
     * measures the raw string first, §r does not add visible width.
     */
    public static final String CUSTOM_ITEM_MARKER = "§r";
    private static final Object LOCK = new Object();
    private static final Set<String> PLAYER_TEXTS = boundedLru(4000);
    private static final Set<String> OUTGOING_TEXTS = boundedLru(256);
    private static final Set<String> OTHER_CHAT_TEXTS = boundedLru(4000);
    private static final Set<String> COMMAND_TEXTS = boundedLru(1000);
    private static final Set<String> COMMAND_FEEDBACK_TEXTS = boundedLru(4000);
    private static final Set<String> CUSTOM_ITEM_TEXTS = boundedLru(2000);
    private static final Set<String> TOOLTIP_TEXTS = boundedLru(8000);
    private static final Set<String> SIGN_TEXTS = boundedLru(2000);

    private PlayerContentRegistry() {
    }

    public static void rememberPlayerMessage(String plainText) {
        add(PLAYER_TEXTS, plainText);
    }

    public static void rememberPlayerLine(String plainText) {
        add(PLAYER_TEXTS, plainText);
    }

    public static void rememberOutgoingMessage(String plainText) {
        add(OUTGOING_TEXTS, plainText);
    }

    public static void rememberOtherChatMessage(String plainText) {
        add(OTHER_CHAT_TEXTS, plainText);
    }

    public static void rememberOtherChatLine(String plainText) {
        add(OTHER_CHAT_TEXTS, plainText);
    }

    public static void rememberCommandMessage(String plainText) {
        add(COMMAND_TEXTS, plainText);
    }

    public static void rememberCommandLine(String plainText) {
        add(COMMAND_TEXTS, plainText);
    }

    public static void rememberCommandFeedback(String plainText) {
        add(COMMAND_FEEDBACK_TEXTS, plainText);
    }

    public static void rememberCustomItemText(String plainText) {
        add(CUSTOM_ITEM_TEXTS, plainText);
    }

    public static void rememberTooltipText(String plainText) {
        add(TOOLTIP_TEXTS, plainText);
    }

    public static void rememberSignLine(String plainText) {
        add(SIGN_TEXTS, plainText);
    }

    /** True when the text was classified as a message sent by a player. */
    public static boolean isPlayerChat(String source) {
        String key = normalize(source);
        if (key.isEmpty()) {
            return false;
        }
        synchronized (LOCK) {
            if (PLAYER_TEXTS.contains(key)) {
                return true;
            }
            for (String outgoing : OUTGOING_TEXTS) {
                if (key.length() >= outgoing.length()
                        && key.length() <= outgoing.length() + 96
                        && key.endsWith(outgoing)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static boolean isOtherChat(String source) {
        return contains(OTHER_CHAT_TEXTS, source);
    }

    public static boolean isCommandContext(String source) {
        return contains(COMMAND_TEXTS, source);
    }

    public static boolean isCommandFeedback(String source) {
        return contains(COMMAND_FEEDBACK_TEXTS, source);
    }

    public static boolean isCustomItemText(String source) {
        return contains(CUSTOM_ITEM_TEXTS, source);
    }

    public static boolean isTooltipText(String source) {
        return contains(TOOLTIP_TEXTS, source);
    }

    public static boolean isSignText(String source) {
        return contains(SIGN_TEXTS, source);
    }

    /**
     * Legacy aggregate used by older tests and code: true when the text
     * belongs to any player/server content category.
     */
    public static boolean isUntranslatable(String source) {
        String key = normalize(source);
        if (key.isEmpty()) {
            return false;
        }
        return isPlayerChat(key) || isOtherChat(key) || isCommandContext(key)
                || isCommandFeedback(key) || isCustomItemText(key) || isTooltipText(key) || isSignText(key);
    }

    public static void clear() {
        synchronized (LOCK) {
            PLAYER_TEXTS.clear();
            OUTGOING_TEXTS.clear();
            OTHER_CHAT_TEXTS.clear();
            COMMAND_TEXTS.clear();
            COMMAND_FEEDBACK_TEXTS.clear();
            CUSTOM_ITEM_TEXTS.clear();
            TOOLTIP_TEXTS.clear();
            SIGN_TEXTS.clear();
        }
    }

    private static void add(Set<String> set, String plainText) {
        String key = normalize(plainText);
        if (key.isEmpty()) {
            return;
        }
        synchronized (LOCK) {
            set.add(key);
        }
    }

    private static boolean contains(Set<String> set, String source) {
        String key = normalize(source);
        if (key.isEmpty()) {
            return false;
        }
        synchronized (LOCK) {
            return set.contains(key);
        }
    }

    private static String normalize(String text) {
        return text == null ? "" : text.strip();
    }

    private static Set<String> boundedLru(int capacity) {
        return Collections.newSetFromMap(new LinkedHashMap<String, Boolean>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(java.util.Map.Entry<String, Boolean> eldest) {
                return size() > capacity;
            }
        });
    }
}
