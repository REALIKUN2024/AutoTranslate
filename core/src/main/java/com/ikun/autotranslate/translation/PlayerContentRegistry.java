package com.ikun.autotranslate.translation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Set;

/**
 * Bounded, in-memory set of text authored by players. These strings are kept
 * verbatim: they are never sent to the translation provider and never stored
 * in the translation cache.
 *
 * <p>Two shapes are remembered:</p>
 * <ul>
 *   <li>Complete player chat messages and their wrapped chat lines (exact match).</li>
 *   <li>Messages typed by the local player. A decorated line such as
 *       {@code <Dev> hello world} ends with the typed text and is skipped too.</li>
 * </ul>
 */
public final class PlayerContentRegistry {
    private static final int MAX_EXACT_TEXTS = 4000;
    private static final int MAX_OUTGOING_TEXTS = 256;
    private static final Object LOCK = new Object();
    private static final Set<String> EXACT_TEXTS = boundedLru(MAX_EXACT_TEXTS);
    private static final Set<String> OUTGOING_TEXTS = boundedLru(MAX_OUTGOING_TEXTS);

    private PlayerContentRegistry() {
    }

    public static void rememberPlayerMessage(String plainText) {
        String key = normalize(plainText);
        if (key.isEmpty()) {
            return;
        }
        synchronized (LOCK) {
            EXACT_TEXTS.add(key);
        }
    }

    public static void rememberPlayerLine(String plainText) {
        rememberPlayerMessage(plainText);
    }

    public static void rememberOutgoingMessage(String plainText) {
        String key = normalize(plainText);
        if (key.isEmpty()) {
            return;
        }
        synchronized (LOCK) {
            OUTGOING_TEXTS.add(key);
        }
    }

    public static boolean isUntranslatable(String source) {
        String key = normalize(source);
        if (key.isEmpty()) {
            return false;
        }
        synchronized (LOCK) {
            if (EXACT_TEXTS.contains(key)) {
                return true;
            }
            for (String outgoing : OUTGOING_TEXTS) {
                // Player chat decoration adds a bounded prefix such as "<Name> ".
                if (key.length() >= outgoing.length()
                        && key.length() <= outgoing.length() + 96
                        && key.endsWith(outgoing)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static void clear() {
        synchronized (LOCK) {
            EXACT_TEXTS.clear();
            OUTGOING_TEXTS.clear();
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
