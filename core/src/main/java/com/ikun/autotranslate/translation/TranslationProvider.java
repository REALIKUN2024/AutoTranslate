package com.ikun.autotranslate.translation;

import java.util.ArrayList;
import java.util.List;

@FunctionalInterface
public interface TranslationProvider {
    /**
     * Called only on the service's worker thread.
     *
     * @return the translated text, or {@code null} when this provider has no
     * translation for the source text
     */
    String translate(String source) throws Exception;

    /** Maximum number of source texts one provider request can carry. */
    default int maxBatchSize() {
        return 1;
    }

    /** Maximum total number of source characters one provider request can carry. */
    default int maxBatchChars() {
        return 0;
    }

    /**
     * Translates several independent sources in order. The default keeps the
     * original one-request-per-source behaviour for providers without a
     * native batch API.
     */
    default List<String> translateBatch(List<String> sources) throws Exception {
        List<String> result = new ArrayList<>(sources.size());
        for (String source : sources) {
            result.add(translate(source));
        }
        return result;
    }
}
