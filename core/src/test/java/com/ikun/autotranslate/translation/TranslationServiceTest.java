package com.ikun.autotranslate.translation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslationServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void missReturnsSourceThenNextFrameGetsCachedTranslation() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        TranslationProvider provider = source -> {
            calls.incrementAndGet();
            return "Singleplayer".equals(source) ? "单人游戏" : null;
        };
        FileTranslationCache cache = cache();

        try (TranslationService service = new TranslationService(provider, cache, 1000)) {
            assertNull(service.peekTranslation("Singleplayer"));
            assertEquals("Singleplayer", service.translate("Singleplayer"));

            await(() -> service.peekTranslation("Singleplayer") != null);
            assertEquals("单人游戏", service.translate("Singleplayer"));
            for (int i = 0; i < 5000; i++) {
                assertEquals("单人游戏", service.translate("Singleplayer"));
            }
            Thread.sleep(80);
            assertEquals(1, calls.get(), "cache hits must not call the provider again");
        }
    }

    @Test
    void duplicateFramesOnlyEnqueueOnce() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        TranslationProvider provider = source -> {
            calls.incrementAndGet();
            started.countDown();
            release.await(2, TimeUnit.SECONDS);
            return "选项...";
        };

        try (TranslationService service = new TranslationService(provider, cache(), 1000)) {
            assertEquals("Options...", service.translate("Options..."));
            assertTrue(started.await(2, TimeUnit.SECONDS));
            for (int i = 0; i < 200; i++) {
                assertEquals("Options...", service.translate("Options..."));
            }
            release.countDown();
            await(() -> service.peekTranslation("Options...") != null);
            assertEquals(1, calls.get());
        }
    }

    @Test
    void persistentCacheSurvivesRestart() throws Exception {
        AtomicInteger firstCalls = new AtomicInteger();
        FileTranslationCache firstCache = cache();
        try (TranslationService first = new TranslationService(source -> {
            firstCalls.incrementAndGet();
            return "多人游戏";
        }, firstCache, 1000)) {
            first.translate("Multiplayer");
            await(() -> first.peekTranslation("Multiplayer") != null);
        }
        assertEquals(1, firstCalls.get());

        AtomicInteger secondCalls = new AtomicInteger();
        FileTranslationCache secondCache = cache();
        try (TranslationService second = new TranslationService(source -> {
            secondCalls.incrementAndGet();
            return "不应被调用";
        }, secondCache, 1000)) {
            assertEquals("多人游戏", second.translate("Multiplayer"));
            Thread.sleep(80);
            assertEquals(0, secondCalls.get());
        }
    }

    @Test
    void keepsOuterWhitespaceAroundCachedTranslation() throws Exception {
        try (TranslationService service = new TranslationService(source -> "单人游戏", cache(), 1000)) {
            service.translate("  \nSingleplayer\t ");
            await(() -> service.peekTranslation("  \nSingleplayer\t ") != null);
            assertEquals("  \n单人游戏\t ", service.translate("  \nSingleplayer\t "));
        }
    }

    @Test
    void chineseAndTechnicalTokensNeverReachProvider() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        try (TranslationService service = new TranslationService(source -> {
            calls.incrementAndGet();
            return "translated";
        }, cache(), 1000)) {
            assertEquals("你好，世界", service.translate("你好，世界"));
            assertEquals("FPS", service.translate("FPS"));
            assertEquals("minecraft:stone", service.translate("minecraft:stone"));
            Thread.sleep(100);
            assertEquals(0, calls.get());
        }
    }

    @Test
    void failedLookupIsCooledDownInsteadOfRetriedEveryFrame() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        TranslationProvider provider = source -> {
            calls.incrementAndGet();
            throw new IOException("simulated outage");
        };
        try (TranslationService service = new TranslationService(provider, cache(), 1000)) {
            assertEquals("Broken text", service.translate("Broken text"));
            await(() -> calls.get() == 1);
            Thread.sleep(50);
            for (int i = 0; i < 100; i++) {
                assertEquals("Broken text", service.translate("Broken text"));
            }
            Thread.sleep(80);
            assertEquals(1, calls.get());
        }
    }

    @Test
    void doesNotRetranslateOwnOutputThatStillContainsLatinNames() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        TranslationProvider provider = source -> {
            calls.incrementAndGet();
            return "玩家 Alice 加入了游戏";
        };
        try (TranslationService service = new TranslationService(provider, cache(), 1000)) {
            service.translate("Alice joined the game");
            await(() -> service.peekTranslation("Alice joined the game") != null);
            String translated = service.translate("Alice joined the game");
            assertEquals("玩家 Alice 加入了游戏", translated);

            for (int i = 0; i < 100; i++) {
                assertEquals("玩家 Alice 加入了游戏", service.translate(translated));
            }
            Thread.sleep(80);
            assertEquals(1, calls.get(), "a translation that keeps a player name must not be translated again");
        }
    }

    @Test
    void remembersAnUnchangedReplySoProperNamesAreNotRequestedEveryFrame() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        TranslationProvider provider = source -> {
            calls.incrementAndGet();
            return "Minecraft Realms";
        };
        try (TranslationService service = new TranslationService(provider, cache(), 1000)) {
            service.translate("Minecraft Realms");
            await(() -> service.peekTranslation("Minecraft Realms") != null);
            for (int i = 0; i < 100; i++) {
                assertEquals("Minecraft Realms", service.translate("Minecraft Realms"));
            }
            Thread.sleep(80);
            assertEquals(1, calls.get(), "an unchanged answer must still be remembered");
        }

        AtomicInteger secondCalls = new AtomicInteger();
        try (TranslationService restarted = new TranslationService(source -> {
            secondCalls.incrementAndGet();
            return "不应该再次请求";
        }, cache(), 1000)) {
            assertEquals("Minecraft Realms", restarted.translate("Minecraft Realms"));
            Thread.sleep(80);
            assertEquals(0, secondCalls.get());
        }
    }

    @Test
    void clearingCacheDropsInFlightResultAndAllowsFreshTranslation() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        TranslationProvider provider = source -> {
            if (calls.incrementAndGet() == 1) {
                started.countDown();
                release.await(2, TimeUnit.SECONDS);
                return "旧译文 玩家 Alice";
            }
            return "新译文 玩家 Alice";
        };
        FileTranslationCache cache = cache();
        try (TranslationService service = new TranslationService(provider, cache, 1000)) {
            service.translate("Alice joined the game");
            assertTrue(started.await(2, TimeUnit.SECONDS));

            cache.clear();
            cache.save();
            assertEquals(0, cache.size());
            release.countDown();
            Thread.sleep(150);

            assertNull(service.peekTranslation("Alice joined the game"));
            assertEquals(0, cache.size(), "the old in-flight response must not refill the cleared cache");

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (calls.get() < 2 && System.nanoTime() < deadline) {
                service.translate("Alice joined the game");
                Thread.sleep(10);
            }
            assertEquals(2, calls.get());
            await(() -> service.peekTranslation("Alice joined the game") != null);
            assertEquals("新译文 玩家 Alice", service.translate("Alice joined the game"));
            assertEquals(2, calls.get());
        }
    }

    @Test
    void clearingCacheWhileOldAttemptIsPendingQueuesFreshTranslationImmediately() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        TranslationProvider provider = source -> {
            if (calls.incrementAndGet() == 1) {
                started.countDown();
                release.await(2, TimeUnit.SECONDS);
                return "旧译文";
            }
            return "新译文";
        };
        FileTranslationCache cache = cache();
        try (TranslationService service = new TranslationService(provider, cache, 1000)) {
            service.translate("Options...");
            assertTrue(started.await(2, TimeUnit.SECONDS));

            cache.clear();
            cache.save();

            // A single render lookup right after clearing must already queue a
            // request in the new cache generation; the old pending attempt
            // must not swallow it.
            assertEquals("Options...", service.translate("Options..."));
            release.countDown();
            await(() -> service.peekTranslation("Options...") != null);

            assertEquals("新译文", service.translate("Options..."));
            assertEquals(2, calls.get());
        }
    }

    @Test
    void configuredConcurrencyRunsMultipleProviderCallsInParallel() throws Exception {
        CountDownLatch started = new CountDownLatch(3);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger active = new AtomicInteger();
        AtomicInteger maxActive = new AtomicInteger();
        TranslationProvider provider = source -> {
            int now = active.incrementAndGet();
            maxActive.accumulateAndGet(now, Math::max);
            started.countDown();
            try {
                release.await(2, TimeUnit.SECONDS);
            } finally {
                active.decrementAndGet();
            }
            return "译文 " + source;
        };
        try (TranslationService service = new TranslationService(provider, cache(), 1000, false, 3, false)) {
            service.translate("Task one");
            service.translate("Task two");
            service.translate("Task three");
            assertTrue(started.await(2, TimeUnit.SECONDS), "three workers should start three calls in parallel");
            assertEquals(3, maxActive.get());
            release.countDown();
            await(() -> service.peekTranslation("Task one") != null
                    && service.peekTranslation("Task two") != null
                    && service.peekTranslation("Task three") != null);
        }
    }

    @Test
    void disabledCacheEntryReturnsSourceWithoutCallingProvider() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        FileTranslationCache cache = cache();
        cache.put("Options...", "选项...");
        cache.setEnabled("Options...", false);
        try (TranslationService service = new TranslationService(source -> {
            calls.incrementAndGet();
            return "不应调用";
        }, cache, 1000)) {
            for (int i = 0; i < 30; i++) {
                assertEquals("Options...", service.translate("Options..."));
            }
            Thread.sleep(80);
            assertEquals(0, calls.get());
            assertEquals("选项...", cache.get("Options..."));
            cache.setEnabled("Options...", true);
            assertEquals("选项...", service.translate("Options..."));
        }
    }

    @Test
    void batchCapableProviderReceivesQueuedTextsInOneMappedRequest() throws Exception {
        List<List<String>> batches = Collections.synchronizedList(new ArrayList<>());
        TranslationProvider provider = new TranslationProvider() {
            @Override
            public String translate(String source) {
                return "译 " + source;
            }

            @Override
            public int maxBatchSize() {
                return 4;
            }

            @Override
            public int maxBatchChars() {
                return 100;
            }

            @Override
            public List<String> translateBatch(List<String> sources) {
                batches.add(new ArrayList<>(sources));
                List<String> result = new ArrayList<>();
                for (String source : sources) {
                    result.add("译 " + source);
                }
                return result;
            }
        };
        FileTranslationCache cache = cache();
        try (TranslationService service = new TranslationService(provider, cache, 1000, false, 1, false)) {
            service.translate("Apple");
            service.translate("Banana");
            service.translate("Cherry");
            await(() -> service.peekTranslation("Apple") != null
                    && service.peekTranslation("Banana") != null
                    && service.peekTranslation("Cherry") != null);
            assertEquals("译 Apple", service.translate("Apple"));
            assertEquals("译 Banana", service.translate("Banana"));
            assertEquals("译 Cherry", service.translate("Cherry"));
        }
        assertTrue(batches.stream().anyMatch(batch -> batch.size() >= 2), "queued texts should share a batch");
        assertTrue(batches.stream().allMatch(batch -> batch.size() <= 4));
        assertEquals("译 Apple", cache.get("Apple"));
        assertEquals("译 Banana", cache.get("Banana"));
        assertEquals("译 Cherry", cache.get("Cherry"));
    }

    @Test
    void pureChineseSourceIsQueuedForTraditionalChineseWhenNameProtectionIsOn() throws Exception {
        FileTranslationCache cache = cache();
        try (TranslationService service = new TranslationService(
                source -> "單人遊戲", cache, 1000, false, 1, true, "zh-Hant")) {
            assertEquals("单人游戏", service.translate("单人游戏"));
            await(() -> service.peekTranslation("单人游戏") != null);
            assertEquals("單人遊戲", service.translate("单人游戏"));
        }
    }

    @Test
    void clearingCacheAlsoClearsFailureCooldown() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        TranslationProvider provider = source -> {
            if (calls.incrementAndGet() == 1) {
                throw new IOException("first failure");
            }
            return "成功译文";
        };
        FileTranslationCache cache = cache();
        try (TranslationService service = new TranslationService(provider, cache, 1000)) {
            service.translate("Retry me");
            await(() -> calls.get() == 1);
            Thread.sleep(80);
            service.translate("Retry me");
            Thread.sleep(60);
            assertEquals(1, calls.get(), "the failed text is in cooldown before clear");

            cache.clear();
            cache.save();
            service.translate("Retry me");
            await(() -> calls.get() == 2);
            await(() -> service.peekTranslation("Retry me") != null);
            assertEquals("成功译文", service.translate("Retry me"));
        }
    }

    private FileTranslationCache cache() {
        return new FileTranslationCache(tempDir.resolve("cache_zh-CN.json"), "zh-CN");
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        assertTrue(condition.getAsBoolean(), "condition was not met before timeout");
    }
}
