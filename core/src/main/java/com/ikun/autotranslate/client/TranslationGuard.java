package com.ikun.autotranslate.client;

/**
 * Render-thread scoped switch used by screens whose text must never be passed
 * through the translation layer (most importantly API key input fields).
 */
public final class TranslationGuard {
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private TranslationGuard() {
    }

    public static void enter() {
        DEPTH.set(DEPTH.get() + 1);
    }

    public static void enterIf(boolean condition) {
        if (condition) {
            enter();
        }
    }

    public static void exit() {
        int depth = DEPTH.get() - 1;
        if (depth <= 0) {
            DEPTH.remove();
        } else {
            DEPTH.set(depth);
        }
    }

    public static void exitIf(boolean condition) {
        if (condition) {
            exit();
        }
    }

    public static boolean isSuppressed() {
        return DEPTH.get() > 0;
    }
}
