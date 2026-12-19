package com.ikun.autotranslate.translation;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Player names are replaced by opaque ASCII placeholders before the provider
 * call and restored in the returned translation. This keeps names verbatim
 * while translating the rest of a sentence.
 */
public final class PlayerNameProtection {
    private PlayerNameProtection() {
    }

    public record Masked(String text, List<String> names, List<String> tokens) {
        /** Returns null when the provider lost or altered any placeholder. */
        public String restore(String translated) {
            if (translated == null) {
                return null;
            }
            String result = translated;
            for (int i = 0; i < tokens.size(); i++) {
                String token = tokens.get(i);
                if (!result.contains(token)) {
                    return null;
                }
                result = result.replace(token, names.get(i));
            }
            return result;
        }
    }

    public static Masked mask(String source, List<String> names) {
        String masked = source;
        List<String> usedNames = new ArrayList<>();
        List<String> usedTokens = new ArrayList<>();
        if (names != null) {
            for (String name : names) {
                if (name == null || name.length() < 3) {
                    continue;
                }
                Pattern pattern = Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(name)
                        + "(?![A-Za-z0-9_])");
                Matcher matcher = pattern.matcher(masked);
                StringBuffer buffer = new StringBuffer();
                int[] count = {0};
                while (matcher.find()) {
                    int index = usedNames.size();
                    String token = "[[AT_PN_" + index + "]]";
                    usedNames.add(name);
                    usedTokens.add(token);
                    matcher.appendReplacement(buffer, Matcher.quoteReplacement(token));
                    count[0]++;
                }
                if (count[0] > 0) {
                    matcher.appendTail(buffer);
                    masked = buffer.toString();
                }
            }
        }
        return new Masked(masked, usedNames, usedTokens);
    }

    /** Used before queueing: a line that is only player names needs no request. */
    public static boolean hasOtherTranslatableText(String source, List<String> names, int maxSourceLength) {
        return hasOtherTranslatableText(source, names, maxSourceLength, "zh-CN");
    }

    public static boolean hasOtherTranslatableText(String source, List<String> names, int maxSourceLength,
                                                   String targetLanguage) {
        if (names == null || names.isEmpty()) {
            return TranslationPolicy.shouldTranslate(source, maxSourceLength, targetLanguage);
        }
        Masked masked = mask(source, names);
        String withoutTokens = masked.text();
        for (String token : masked.tokens()) {
            withoutTokens = withoutTokens.replace(token, " ");
        }
        return TranslationPolicy.shouldTranslate(withoutTokens, maxSourceLength, targetLanguage);
    }
}
