package com.ikun.autotranslate.translation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** In-memory set of known player names for placeholder-based name protection. */
public final class PlayerNameRegistry {
    private static final int MAX_NAMES = 512;
    private static final Set<String> NAMES = new LinkedHashSet<>();
    private static final Object LOCK = new Object();

    private PlayerNameRegistry() {
    }

    public static void remember(String name) {
        if (name == null) {
            return;
        }
        String trimmed = name.strip();
        if (trimmed.length() < 3 || trimmed.length() > 32) {
            return;
        }
        synchronized (LOCK) {
            NAMES.add(trimmed);
            if (NAMES.size() > MAX_NAMES) {
                java.util.Iterator<String> iterator = NAMES.iterator();
                if (iterator.hasNext()) {
                    iterator.next();
                    iterator.remove();
                }
            }
        }
    }

    /** Longest names first, so a short name cannot break up a longer one. */
    public static List<String> snapshot() {
        synchronized (LOCK) {
            List<String> result = new ArrayList<>(NAMES);
            result.sort(Comparator.comparingInt(String::length).reversed());
            return result;
        }
    }

    public static void clear() {
        synchronized (LOCK) {
            NAMES.clear();
        }
    }

    /** Player names found in a player chat line, e.g. {@code <Alice> hello}. */
    public static void rememberFromChatLine(String plainText) {
        if (plainText == null) {
            return;
        }
        int start = plainText.indexOf('<');
        int end = start >= 0 ? plainText.indexOf('>', start + 1) : -1;
        if (start >= 0 && end > start + 1 && end - start <= 33) {
            remember(plainText.substring(start + 1, end));
        }
    }
}
