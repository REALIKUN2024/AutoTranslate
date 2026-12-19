package com.ikun.autotranslate.translation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Non-blocking lookup + one background worker.
 *
 * The render thread calls {@link #translate(String)}. A miss returns the source
 * text immediately and queues the source for translation. A later frame sees
 * the cached Chinese text from {@link ConcurrentHashMap}.
 */
public final class TranslationService implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static final int QUEUE_CAPACITY = 512;
    private static final long FAILURE_COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(30);

    private final TranslationProvider provider;
    private final FileTranslationCache cache;
    private final int maxSourceLength;
    private final boolean debugLogMisses;
    private final BlockingQueue<QueuedText> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
    /**
     * Maps a source text to the cache generation of its currently pending
     * attempt. Clearing the cache starts a new generation, so a request from
     * the old generation must never block the same text from being queued in
     * the new generation.
     */
    private final ConcurrentHashMap<String, Long> inFlight = new ConcurrentHashMap<>();
    private final Set<String> debugLogged = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<String, RetryState> retryAfterNanos = new ConcurrentHashMap<>();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicLong providerCalls = new AtomicLong();
    private final List<Thread> workers = new ArrayList<>();
    private final int maxConcurrentRequests;
    private final boolean preservePlayerNames;
    private final int maxBatchSize;
    private final int maxBatchChars;
    private final String targetLanguage;

    public TranslationService(TranslationProvider provider, FileTranslationCache cache, int maxSourceLength) {
        this(provider, cache, maxSourceLength, false, 1, false);
    }

    public TranslationService(TranslationProvider provider, FileTranslationCache cache, int maxSourceLength,
                              boolean debugLogMisses) {
        this(provider, cache, maxSourceLength, debugLogMisses, 1, false);
    }

    public TranslationService(TranslationProvider provider, FileTranslationCache cache, int maxSourceLength,
                              boolean debugLogMisses, int maxConcurrentRequests) {
        this(provider, cache, maxSourceLength, debugLogMisses, maxConcurrentRequests, false);
    }

    public TranslationService(TranslationProvider provider, FileTranslationCache cache, int maxSourceLength,
                              boolean debugLogMisses, int maxConcurrentRequests, boolean preservePlayerNames) {
        this(provider, cache, maxSourceLength, debugLogMisses, maxConcurrentRequests, preservePlayerNames, "zh-CN");
    }

    public TranslationService(TranslationProvider provider, FileTranslationCache cache, int maxSourceLength,
                              boolean debugLogMisses, int maxConcurrentRequests, boolean preservePlayerNames,
                              String targetLanguage) {
        this.provider = provider;
        this.cache = cache;
        this.maxSourceLength = maxSourceLength;
        this.debugLogMisses = debugLogMisses;
        this.maxConcurrentRequests = Math.max(1, Math.min(24, maxConcurrentRequests));
        this.preservePlayerNames = preservePlayerNames;
        this.targetLanguage = targetLanguage == null || targetLanguage.isBlank() ? "zh-CN" : targetLanguage;
        this.maxBatchSize = Math.max(1, Math.min(64, provider.maxBatchSize()));
        int providerBatchChars = provider.maxBatchChars();
        this.maxBatchChars = providerBatchChars <= 0 ? Integer.MAX_VALUE : providerBatchChars;
        for (int i = 1; i <= this.maxConcurrentRequests; i++) {
            Thread worker = new Thread(this::runWorker, "autotranslate-worker-" + i);
            worker.setDaemon(true);
            workers.add(worker);
            worker.start();
        }
    }

    /**
     * Render-thread safe. Never performs network or disk I/O.
     */
    public String translate(String source) {
        if (source == null || !running.get()) {
            return source;
        }
        if (!TranslationPolicy.shouldTranslate(source, maxSourceLength, targetLanguage)) {
            return source;
        }
        if (preservePlayerNames && !PlayerNameProtection.hasOtherTranslatableText(
                source, PlayerNameRegistry.snapshot(), maxSourceLength, targetLanguage)) {
            return source;
        }

        KeyRange range = KeyRange.of(source);
        String key = range.core();
        if (key.isEmpty()) {
            return source;
        }

        String cached = cache.get(key);
        if (cached != null) {
            return cache.isEnabled(key) ? range.wrap(source, cached) : source;
        }
        if (cache.isKnownTranslation(key)) {
            // Never feed our own translation back into the provider when the
            // Chinese result still contains Latin player names, acronyms, etc.
            return source;
        }

        long generation = cache.generation();
        long now = System.nanoTime();
        RetryState retry = retryAfterNanos.get(key);
        if (retry != null && retry.generation == generation && now < retry.retryAfterNanos) {
            return source;
        }
        if (debugLogMisses && debugLogged.add(key)) {
            LOGGER.info("[debug] candidate text: {}", key);
        }
        Long pendingGeneration = inFlight.putIfAbsent(key, generation);
        if (pendingGeneration == null || pendingGeneration != generation) {
            if (pendingGeneration != null) {
                // The cache was cleared while an older attempt was still
                // pending. Prefer the new generation; the old worker outcome
                // is discarded and cannot remove this new in-flight marker.
                inFlight.replace(key, pendingGeneration, generation);
            }
            if (!queue.offer(new QueuedText(key, generation))) {
                // Queue is full. Drop this attempt; a later frame will try again.
                inFlight.remove(key, generation);
            }
        }
        return source;
    }

    private void runWorker() {
        while (running.get() || !queue.isEmpty()) {
            QueuedText first;
            try {
                first = queue.poll(200, TimeUnit.MILLISECONDS);
            } catch (InterruptedException exception) {
                if (!running.get()) {
                    break;
                }
                continue;
            }
            if (first == null) {
                continue;
            }

            if (first.generation != cache.generation()) {
                inFlight.remove(first.key, first.generation);
                continue;
            }
            List<QueuedText> batch = new ArrayList<>();
            batch.add(first);
            int batchChars = first.key.length();
            while (batch.size() < maxBatchSize) {
                QueuedText next = queue.poll();
                if (next == null) {
                    break;
                }
                if (next.generation != first.generation) {
                    // A cache clear happened while collecting this request; let
                    // another worker handle the newer generation.
                    queue.offer(next);
                    break;
                }
                if (batchChars + next.key.length() > maxBatchChars) {
                    queue.offer(next);
                    break;
                }
                batch.add(next);
                batchChars += next.key.length();
            }
            if (!processBatch(batch)) {
                break;
            }
        }
    }

    /**
     * Translates one provider call worth of queued texts. Returns false when
     * the worker was interrupted while the service is stopping.
     */
    private boolean processBatch(List<QueuedText> batch) {
        long generation = batch.get(0).generation;
        List<BatchItem> items = new ArrayList<>();
        for (QueuedText queued : batch) {
            String key = queued.key;
            if (cache.generation() != generation) {
                continue;
            }
            RetryState retry = retryAfterNanos.get(key);
            if (retry != null && retry.generation == generation && System.nanoTime() < retry.retryAfterNanos) {
                continue;
            }
            PlayerNameProtection.Masked masked = preservePlayerNames
                    ? PlayerNameProtection.mask(key, PlayerNameRegistry.snapshot())
                    : null;
            if (masked != null && masked.tokens().isEmpty()) {
                masked = null;
            }
            items.add(new BatchItem(key, masked, masked == null ? key : masked.text()));
        }
        if (items.isEmpty()) {
            for (QueuedText queued : batch) {
                inFlight.remove(queued.key, queued.generation);
            }
            return true;
        }
        boolean interruptedStop = false;
        try {
            providerCalls.incrementAndGet();
            List<String> translatedList;
            if (items.size() == 1) {
                String translated = provider.translate(items.get(0).payload);
                translatedList = translated == null ? null : List.of(translated);
            } else {
                List<String> payloads = new ArrayList<>(items.size());
                for (BatchItem item : items) {
                    payloads.add(item.payload);
                }
                translatedList = provider.translateBatch(payloads);
            }
            if (translatedList == null || translatedList.size() != items.size()) {
                throw new java.io.IOException("Translation provider returned an unexpected batch result");
            }
            boolean dirty = false;
            for (int i = 0; i < items.size(); i++) {
                BatchItem item = items.get(i);
                String translated = translatedList.get(i);
                if (cache.generation() != generation) {
                    continue;
                }
                if (translated == null || translated.isBlank()) {
                    retryAfterNanos.put(item.key, new RetryState(generation, System.nanoTime() + FAILURE_COOLDOWN_NANOS));
                    continue;
                }
                String cleaned = translated.strip();
                if (item.masked != null) {
                    String restored = item.masked.restore(cleaned);
                    if (restored == null) {
                        // Never cache a response that lost a player name placeholder.
                        retryAfterNanos.put(item.key, new RetryState(generation, System.nanoTime() + FAILURE_COOLDOWN_NANOS));
                        continue;
                    }
                    cleaned = restored.strip();
                }
                // Also remember an unchanged answer (common for proper names):
                // otherwise the same text would be queued again on every frame.
                if (cache.putIfGeneration(item.key, cleaned, generation)) {
                    retryAfterNanos.remove(item.key);
                    dirty = true;
                }
            }
            if (dirty) {
                cache.save();
            }
        } catch (InterruptedException exception) {
            if (!running.get()) {
                interruptedStop = true;
            } else if (cache.generation() == generation) {
                for (BatchItem item : items) {
                    retryAfterNanos.put(item.key, new RetryState(generation, System.nanoTime() + FAILURE_COOLDOWN_NANOS));
                }
            }
        } catch (Exception exception) {
            if (cache.generation() == generation) {
                for (BatchItem item : items) {
                    retryAfterNanos.put(item.key, new RetryState(generation, System.nanoTime() + FAILURE_COOLDOWN_NANOS));
                }
            }
            LOGGER.warn("Translation failed via {}: {}", provider.getClass().getSimpleName(), exception.toString());
        } finally {
            for (QueuedText queued : batch) {
                inFlight.remove(queued.key, queued.generation);
            }
        }
        return !interruptedStop;
    }

    private record BatchItem(String key, PlayerNameProtection.Masked masked, String payload) {
    }

    /**
     * Test/diagnostic helper. Returns the translated value (with outer
     * whitespace restored) or {@code null} when it has not been produced yet.
     */
    String peekTranslation(String source) {
        if (source == null || !TranslationPolicy.shouldTranslate(source, maxSourceLength, targetLanguage)) {
            return source;
        }
        KeyRange range = KeyRange.of(source);
        String cached = cache.get(range.core());
        return cached == null ? null : range.wrap(source, cached);
    }

    long providerCalls() {
        return providerCalls.get();
    }

    @Override
    public void close() {
        running.set(false);
        for (Thread worker : workers) {
            worker.interrupt();
        }
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        try {
            for (Thread worker : workers) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    break;
                }
                worker.join(Math.max(1, TimeUnit.NANOSECONDS.toMillis(remaining)));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        cache.save();
    }

    private record KeyRange(int start, int end, String core) {
        static KeyRange of(String source) {
            int start = 0;
            int end = source.length();
            while (start < end && Character.isWhitespace(source.charAt(start))) {
                start++;
            }
            while (end > start && Character.isWhitespace(source.charAt(end - 1))) {
                end--;
            }
            return new KeyRange(start, end, source.substring(start, end));
        }

        String wrap(String source, String translated) {
            return source.substring(0, start) + translated + source.substring(end);
        }
    }

    private record QueuedText(String key, long generation) {
    }

    private record RetryState(long generation, long retryAfterNanos) {
    }
}
