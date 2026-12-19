package com.ikun.autotranslate.modern;

import com.ikun.autotranslate.translation.TranslationPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared 26.x bootstrap. This first milestone only proves that the common core
 * and both loaders compile from one source tree; text-rendering, config UI and
 * chat hooks are ported into this module next.
 */
public final class ModernBootstrap {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static boolean initialized;

    private ModernBootstrap() {
    }

    public static synchronized void initializeClient() {
        if (initialized) {
            return;
        }
        initialized = true;
        LOGGER.info("Auto Translate 26.x adapter bootstrap loaded (shared core: {})",
                TranslationPolicy.class.getName());
    }
}
