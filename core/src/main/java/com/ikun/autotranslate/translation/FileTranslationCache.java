package com.ikun.autotranslate.translation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Concurrent-read, worker-thread-written translation memory backed by JSON.
 */
public final class FileTranslationCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final int FORMAT_VERSION = 1;

    private final Path file;
    private final String targetLanguage;
    private final ConcurrentHashMap<String, String> entries = new ConcurrentHashMap<>();
    private final Set<String> disabledSources = ConcurrentHashMap.newKeySet();
    private final Set<String> translatedValues = ConcurrentHashMap.newKeySet();
    private final Object ioLock = new Object();
    private final Object stateLock = new Object();
    private volatile long generation;

    public FileTranslationCache(Path file, String targetLanguage) {
        this.file = Objects.requireNonNull(file, "file");
        this.targetLanguage = Objects.requireNonNull(targetLanguage, "targetLanguage");
        load();
    }

    public String get(String sourceText) {
        return entries.get(sourceText);
    }

    public boolean isEnabled(String sourceText) {
        return sourceText != null && entries.containsKey(sourceText) && !disabledSources.contains(sourceText);
    }

    /** Enables or disables one existing translation without deleting it. */
    public boolean setEnabled(String sourceText, boolean enabled) {
        if (sourceText == null) {
            return false;
        }
        synchronized (stateLock) {
            if (!entries.containsKey(sourceText)) {
                return false;
            }
            if (enabled) {
                disabledSources.remove(sourceText);
            } else {
                disabledSources.add(sourceText);
            }
            return true;
        }
    }

    public List<CacheEntry> snapshot() {
        List<CacheEntry> result = new ArrayList<>();
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            result.add(new CacheEntry(entry.getKey(), entry.getValue(),
                    !disabledSources.contains(entry.getKey())));
        }
        result.sort(Comparator.comparing(CacheEntry::source, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public record CacheEntry(String source, String translation, boolean enabled) {
    }

    /**
     * True when this text is a translation produced/stored earlier. The
     * renderer uses this to avoid translating its own output again when a
     * translation legitimately keeps some Latin names or acronyms.
     */
    public boolean isKnownTranslation(String text) {
        return text != null && translatedValues.contains(text.strip());
    }

    public void put(String sourceText, String translatedText) {
        if (sourceText == null || translatedText == null) {
            return;
        }
        synchronized (stateLock) {
            entries.put(sourceText, translatedText);
            translatedValues.add(translatedText);
        }
    }

    /**
     * Writes a translation only if the cache has not been cleared since the
     * lookup started. This prevents an in-flight HTTP response from
     * repopulating a cache the user just emptied.
     */
    public boolean putIfGeneration(String sourceText, String translatedText, long expectedGeneration) {
        if (sourceText == null || translatedText == null) {
            return false;
        }
        synchronized (stateLock) {
            if (generation != expectedGeneration) {
                return false;
            }
            entries.put(sourceText, translatedText);
            translatedValues.add(translatedText);
            return true;
        }
    }

    public void clear() {
        synchronized (stateLock) {
            generation++;
            entries.clear();
            disabledSources.clear();
            translatedValues.clear();
        }
    }

    /**
     * Removes any cached entry that accidentally contains the API key, either
     * as a source text or as a translated value. Bumping the generation also
     * prevents an older in-flight response from writing the key back.
     */
    public int scrubSensitive(String sensitive) {
        if (sensitive == null || sensitive.isEmpty()) {
            return 0;
        }
        synchronized (stateLock) {
            int before = entries.size();
            entries.entrySet().removeIf(entry ->
                    entry.getKey().contains(sensitive) || entry.getValue().contains(sensitive));
            disabledSources.removeIf(source -> !entries.containsKey(source));
            int removed = before - entries.size();
            if (removed > 0) {
                generation++;
                translatedValues.clear();
                translatedValues.addAll(entries.values());
            }
            return removed;
        }
    }

    public long generation() {
        return generation;
    }

    public int size() {
        return entries.size();
    }

    public Path file() {
        return file;
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }

        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            CacheFile data = GSON.fromJson(reader, CacheFile.class);
            if (data == null || data.entries == null) {
                return;
            }
            if (data.version != FORMAT_VERSION) {
                LOGGER.warn("Ignoring translation cache with unsupported version {} at {}", data.version, file);
                return;
            }
            if (data.targetLanguage != null && !targetLanguage.equals(data.targetLanguage)) {
                LOGGER.warn("Ignoring translation cache for target language {} at {}", data.targetLanguage, file);
                return;
            }
            data.entries.forEach((source, translated) -> {
                if (source != null && !source.isBlank() && translated != null && !translated.isBlank()) {
                    entries.put(source, translated);
                    translatedValues.add(translated);
                }
            });
            if (data.disabled != null) {
                for (String source : data.disabled) {
                    if (source != null && entries.containsKey(source)) {
                        disabledSources.add(source);
                    }
                }
            }
        } catch (Exception exception) {
            LOGGER.warn("Could not read translation cache {}: {}", file, exception.toString());
            try {
                Path backup = file.resolveSibling(file.getFileName() + ".corrupt");
                Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.warn("Moved unreadable translation cache to {}", backup);
            } catch (IOException ignored) {
                // Keep running with an empty cache; the next save may still succeed.
            }
        }
    }

    /**
     * Saves on the calling thread. The service calls this only from its worker.
     */
    public void save() {
        synchronized (ioLock) {
            Path absolute = file.toAbsolutePath();
            Path parent = absolute.getParent();
            Path temp = absolute.resolveSibling(absolute.getFileName() + ".tmp");
            try {
                if (parent != null) {
                    Files.createDirectories(parent);
                }

                CacheFile data = new CacheFile();
                data.version = FORMAT_VERSION;
                data.targetLanguage = targetLanguage;
                data.entries = new TreeMap<>(entries);
                List<String> disabled = new ArrayList<>(disabledSources);
                disabled.removeIf(source -> !entries.containsKey(source));
                java.util.Collections.sort(disabled);
                data.disabled = disabled;
                Files.writeString(temp, GSON.toJson(data) + System.lineSeparator(), StandardCharsets.UTF_8);

                try {
                    Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException exception) {
                LOGGER.warn("Could not save translation cache {}: {}", absolute, exception.toString());
            }
        }
    }

    private static final class CacheFile {
        int version = FORMAT_VERSION;
        String targetLanguage;
        Map<String, String> entries = new LinkedHashMap<>();
        List<String> disabled = new ArrayList<>();
    }
}
