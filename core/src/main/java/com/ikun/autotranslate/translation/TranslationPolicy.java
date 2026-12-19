package com.ikun.autotranslate.translation;

import java.util.regex.Pattern;
import java.util.Locale;

/**
 * Cheap, deterministic filters applied on the render thread before any cache
 * lookup or network work. This is a heuristic, not a language detector.
 */
public final class TranslationPolicy {
    private static final Pattern URL_ONLY = Pattern.compile("^(?:https?://|www\\.)\\S+$");
    private static final Pattern RESOURCE_LOCATION = Pattern.compile("^[a-z0-9_.-]+:[a-z0-9_./-]+$");

    private TranslationPolicy() {
    }

    public static boolean shouldTranslate(String source, int maxLength) {
        return shouldTranslate(source, maxLength, "zh-CN");
    }

    /**
     * Target-aware filter. The old Chinese-only heuristics are applied only
     * when the destination language is Simplified Chinese. For any other
     * target, Chinese source text must be allowed through so Edge can convert
     * it to the configured language.
     */
    public static boolean shouldTranslate(String source, int maxLength, String targetLanguage) {
        if (source == null) {
            return false;
        }
        String text = source.strip();
        if (text.isEmpty() || text.length() > maxLength) {
            return false;
        }
        if (text.startsWith("/") || URL_ONLY.matcher(text).matches() || RESOURCE_LOCATION.matcher(text).matches()) {
            return false;
        }

        int han = 0;
        int nonHanLetters = 0;
        int upper = 0;
        int lower = 0;
        boolean hasKanaOrHangul = false;

        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            if (!Character.isLetter(codePoint)) {
                continue;
            }

            Character.UnicodeScript script = Character.UnicodeScript.of(codePoint);
            if (script == Character.UnicodeScript.HAN) {
                han++;
                continue;
            }

            nonHanLetters++;
            if (Character.isUpperCase(codePoint)) {
                upper++;
            } else if (Character.isLowerCase(codePoint)) {
                lower++;
            }
            if (script == Character.UnicodeScript.HIRAGANA
                    || script == Character.UnicodeScript.KATAKANA
                    || script == Character.UnicodeScript.HANGUL) {
                hasKanaOrHangul = true;
            }
        }

        boolean simplifiedChineseTarget = isSimplifiedChineseTarget(targetLanguage);
        if (simplifiedChineseTarget) {
            if (nonHanLetters == 0) {
                // Chinese-only text, numbers, punctuation and symbols.
                return false;
            }
            if (!hasKanaOrHangul && han > 0 && han >= nonHanLetters) {
                // Likely Chinese with an embedded Latin player name or product name.
                return false;
            }
            if (lower == 0 && upper > 0 && upper <= 5) {
                // Short all-caps tokens such as FPS, GPU, FOV.
                return false;
            }
            return true;
        }
        if (han == 0 && nonHanLetters == 0) {
            // No letters at all: numbers, punctuation and symbols.
            return false;
        }
        if (han == 0 && !hasKanaOrHangul && lower == 0 && upper > 0 && upper <= 5) {
            // A short all-caps Latin token is still an acronym when translating
            // away from Chinese, but Chinese text containing an acronym must
            // not be rejected.
            return false;
        }
        return true;
    }

    private static boolean isSimplifiedChineseTarget(String targetLanguage) {
        if (targetLanguage == null || targetLanguage.isBlank()) {
            return true;
        }
        String target = targetLanguage.trim().toLowerCase(Locale.ROOT);
        return target.equals("zh") || target.equals("zh-cn") || target.equals("zh-hans")
                || target.startsWith("zh-hans-") || target.equals("zh-sg") || target.equals("zh-sg-hans");
    }
}
