package com.ikun.autotranslate.translation;

@FunctionalInterface
public interface TranslationProvider {
    /**
     * Called only on the service's worker thread.
     *
     * @return the translated text, or {@code null} when this provider has no
     * translation for the source text
     */
    String translate(String source) throws Exception;
}
