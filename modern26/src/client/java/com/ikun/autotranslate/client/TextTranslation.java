package com.ikun.autotranslate.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.util.FormattedCharSequence;

import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Converts Minecraft's text representations to/from translated text.
 *
 * <p>This first prototype flattens a styled text into one string, translates
 * that string as a unit, then assigns the dominant visual style to the whole
 * translation. That keeps colors/weight readable for common UI labels, but is
 * an explicit limitation for mixed-style chat lines and click/hover data.</p>
 */
public final class TextTranslation {
    private static final Set<FormattedCharSequence> IGNORED_SIGN_SEQUENCES =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private TextTranslation() {
    }

    public static void rememberIgnoredSignSequence(FormattedCharSequence source) {
        if (source != null) {
            synchronized (IGNORED_SIGN_SEQUENCES) {
                IGNORED_SIGN_SEQUENCES.add(source);
            }
        }
    }

    public static void clearIgnoredSignSequences() {
        synchronized (IGNORED_SIGN_SEQUENCES) {
            IGNORED_SIGN_SEQUENCES.clear();
        }
    }

    private static boolean isIgnoredSignSequence(FormattedCharSequence source) {
        synchronized (IGNORED_SIGN_SEQUENCES) {
            return IGNORED_SIGN_SEQUENCES.contains(source);
        }
    }

    public static String plain(String source) {
        if (ClientTranslationRuntime.isSensitiveText(source)) {
            return ClientTranslationRuntime.protectSensitive(source);
        }
        return ClientTranslationRuntime.translate(source);
    }

    public static String plainText(FormattedCharSequence source) {
        if (source == null) {
            return "";
        }
        Collector collector = new Collector();
        source.accept((position, style, codePoint) -> {
            collector.append(style, codePoint);
            return true;
        });
        return collector.text();
    }

    public static FormattedCharSequence sequence(FormattedCharSequence source) {
        if (source == null) {
            return null;
        }
        if (isIgnoredSignSequence(source)) {
            return source;
        }

        Collector collector = new Collector();
        source.accept((position, style, codePoint) -> {
            collector.append(style, codePoint);
            return true;
        });

        String original = collector.text();
        if (ClientTranslationRuntime.isSensitiveText(original)) {
            String protectedText = ClientTranslationRuntime.protectSensitive(original);
            if (protectedText.equals(original)) {
                return source;
            }
            return FormattedCharSequence.forward(protectedText, visualStyleOnly(collector.dominantStyle()));
        }
        String translated = ClientTranslationRuntime.translate(original);
        if (translated == null || translated.equals(original)) {
            return source;
        }
        return FormattedCharSequence.forward(translated, visualStyleOnly(collector.dominantStyle()));
    }

    public static FormattedText formatted(FormattedText source) {
        if (source == null) {
            return null;
        }

        Collector collector = new Collector();
        TextCompat.visit(source, (style, text) -> collector.append(style, text));

        String original = collector.text();
        if (source instanceof Component component) {
            ClientTranslationRuntime.rememberModSource(component, original);
        }
        if (ClientTranslationRuntime.isSensitiveText(original)) {
            String protectedText = ClientTranslationRuntime.protectSensitive(original);
            if (protectedText.equals(original)) {
                return source;
            }
            return Component.literal(protectedText).withStyle(visualStyleOnly(collector.dominantStyle()));
        }
        String translated = ClientTranslationRuntime.translate(original);
        if (translated == null || translated.equals(original)) {
            return source;
        }
        return Component.literal(translated).withStyle(visualStyleOnly(collector.dominantStyle()));
    }

    /**
     * Copies only visual properties. Click, hover and insertion metadata are
     * deliberately not spread over a translated sentence.
     */
    private static Style visualStyleOnly(Style source) {
        if (source == null) {
            return Style.EMPTY;
        }
        Style result = Style.EMPTY;
        if (source.getColor() != null) {
            result = result.withColor(source.getColor());
        }
        if (source.isBold()) {
            result = result.withBold(true);
        }
        if (source.isItalic()) {
            result = result.withItalic(true);
        }
        if (source.isUnderlined()) {
            result = result.withUnderlined(true);
        }
        if (source.isStrikethrough()) {
            result = result.withStrikethrough(true);
        }
        if (source.isObfuscated()) {
            result = result.withObfuscated(true);
        }
        FontDescription font = source.getFont();
        if (font != null && !FontDescription.DEFAULT.equals(font)) {
            result = result.withFont(font);
        }
        return result;
    }

    private static final class Collector {
        private final StringBuilder text = new StringBuilder();
        private final Map<Style, Integer> weights = new LinkedHashMap<>();

        void append(Style style, int codePoint) {
            text.appendCodePoint(codePoint);
            if (!Character.isWhitespace(codePoint)) {
                weights.merge(style, 1, Integer::sum);
            }
        }

        void append(Style style, String part) {
            text.append(part);
            int weight = 0;
            for (int i = 0; i < part.length(); ) {
                int codePoint = part.codePointAt(i);
                i += Character.charCount(codePoint);
                if (!Character.isWhitespace(codePoint)) {
                    weight++;
                }
            }
            if (weight > 0) {
                weights.merge(style, weight, Integer::sum);
            }
        }

        String text() {
            return text.toString();
        }

        Style dominantStyle() {
            Style selected = Style.EMPTY;
            int bestWeight = -1;
            for (Map.Entry<Style, Integer> entry : weights.entrySet()) {
                if (entry.getValue() > bestWeight) {
                    selected = entry.getKey();
                    bestWeight = entry.getValue();
                }
            }
            return selected;
        }
    }
}
