package com.ikun.autotranslate.legacy;

import com.ikun.autotranslate.translation.TranslationPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared bootstrap for the legacy (1.20.1 / 1.21.1) Fabric and NeoForge
 * adapters. This milestone validates the shared build and core linkage; the
 * real client features are ported next.
 */
public final class LegacyBootstrap {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static boolean initialized;

    private LegacyBootstrap() {
    }

    public static synchronized void initializeClient() {
        if (initialized) {
            return;
        }
        initialized = true;
        LOGGER.info("Auto Translate legacy adapter bootstrap loaded (shared core: {})",
                TranslationPolicy.class.getName());
    }
}
