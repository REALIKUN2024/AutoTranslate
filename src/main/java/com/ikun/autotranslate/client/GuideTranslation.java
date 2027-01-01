package com.ikun.autotranslate.client;

import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** One GuideME page, including its title and visible navigation rows. Render thread only. */
public final class GuideTranslation {
    public interface Host {
        GuideTranslation autotranslate$page();
    }

    public static GuideTranslation current() {
        Minecraft client = Minecraft.getInstance();
        return client != null && client.isSameThread() && client.screen instanceof Host host
                ? host.autotranslate$page() : null;
    }

    private final String namespace;
    private final Map<String, String> displayed = new HashMap<>();
    private int cacheSize = ClientTranslationRuntime.cacheSize();
    private long nextCheck = System.nanoTime();
    private long nextRetry = nextCheck + TimeUnit.SECONDS.toNanos(5);
    private Object layoutToken = new Object();

    public GuideTranslation(String namespace) {
        this.namespace = namespace;
    }

    public String text(String source) {
        if (source.isBlank() || TranslationGuard.isSuppressed()) {
            return source;
        }
        if (ClientTranslationRuntime.isSensitiveText(source)) {
            return ClientTranslationRuntime.protectSensitive(source);
        }
        // Keep repeated occurrences consistent even if a worker finishes mid-layout.
        return displayed.computeIfAbsent(source, this::translate);
    }

    private String translate(String source) {
        return ClientTranslationRuntime.translateGuideText(namespace, source);
    }

    public Object layoutToken() {
        return layoutToken;
    }

    public boolean needsLayout() {
        long now = System.nanoTime();
        if (displayed.isEmpty() || now - nextCheck < 0 || TranslationGuard.isSuppressed()) {
            return false;
        }
        nextCheck = now + TimeUnit.MILLISECONDS.toNanos(350);
        int size = ClientTranslationRuntime.cacheSize();
        // A slow fallback also catches same-size cache edits and retries after provider failures.
        if (size == cacheSize && now - nextRetry < 0) {
            return false;
        }
        cacheSize = size;
        nextRetry = now + TimeUnit.SECONDS.toNanos(5);
        for (var entry : displayed.entrySet()) {
            if (!entry.getValue().equals(translate(entry.getKey()))) {
                layoutToken = new Object();
                displayed.clear();
                return true;
            }
        }
        return false;
    }
}
