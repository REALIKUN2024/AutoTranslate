package com.ikun.autotranslate.translation;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Deterministic provider used by the smoke test and as an offline fallback.
 * The bundled dictionary is a tiny demo seed, not a real translator.
 */
public final class OfflineDictionaryProvider implements TranslationProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static final Gson GSON = new Gson();
    private static final Type STRING_MAP = new TypeToken<Map<String, String>>() {
    }.getType();
    private static final String SEED_RESOURCE = "/assets/autotranslate/seed_demo_zh_cn.json";

    private final Map<String, String> dictionary;

    public OfflineDictionaryProvider(Map<String, String> dictionary) {
        this.dictionary = Map.copyOf(dictionary);
    }

    public static OfflineDictionaryProvider load(Path overlayFile) {
        Map<String, String> merged = new LinkedHashMap<>();
        readSeed(merged);
        if (overlayFile != null && Files.isRegularFile(overlayFile)) {
            try (Reader reader = Files.newBufferedReader(overlayFile, StandardCharsets.UTF_8)) {
                Map<String, String> overlay = GSON.fromJson(reader, STRING_MAP);
                if (overlay != null) {
                    overlay.forEach((source, translated) -> {
                        if (source != null && translated != null && !source.isBlank() && !translated.isBlank()) {
                            merged.put(source, translated);
                        }
                    });
                }
            } catch (Exception exception) {
                LOGGER.warn("Could not read offline dictionary {}: {}", overlayFile, exception.toString());
            }
        }
        return new OfflineDictionaryProvider(merged);
    }

    private static void readSeed(Map<String, String> target) {
        try (InputStream input = OfflineDictionaryProvider.class.getResourceAsStream(SEED_RESOURCE)) {
            if (input == null) {
                LOGGER.warn("Bundled demo dictionary {} is missing", SEED_RESOURCE);
                return;
            }
            Map<String, String> seed = GSON.fromJson(new String(input.readAllBytes(), StandardCharsets.UTF_8), STRING_MAP);
            if (seed != null) {
                seed.forEach((source, translated) -> {
                    if (source != null && translated != null) {
                        target.put(source, translated);
                    }
                });
            }
        } catch (Exception exception) {
            LOGGER.warn("Could not read bundled demo dictionary: {}", exception.toString());
        }
    }

    @Override
    public String translate(String source) {
        return dictionary.get(source);
    }

    public int size() {
        return dictionary.size();
    }
}
