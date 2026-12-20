package com.ikun.autotranslate.translation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Maps rendered text back to the mod that declared its translation key. The
 * registry is intentionally client-side metadata only; it never holds config
 * credentials or sends anything to a translation provider.
 */
public final class ModSourceRegistry {
    private static final Object LOCK = new Object();
    private static final int OWNER_CACHE_CAPACITY = 20000;
    private static final Map<String, Set<String>> SOURCE_OWNERS = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Set<String>> eldest) {
            return size() > OWNER_CACHE_CAPACITY;
        }
    };
    private static volatile List<ModEntry> loadedMods = List.of();
    private static volatile Set<String> loadedModIds = Set.of();

    private ModSourceRegistry() {
    }

    public static void setLoadedMods(Collection<ModEntry> entries) {
        List<ModEntry> normalized = new ArrayList<>();
        Set<String> ids = new LinkedHashSet<>();
        if (entries != null) {
            for (ModEntry entry : entries) {
                if (entry == null || entry.id() == null) {
                    continue;
                }
                String id = entry.id().trim().toLowerCase(Locale.ROOT);
                if (id.isEmpty() || !ids.add(id)) {
                    continue;
                }
                String name = entry.name() == null || entry.name().isBlank() ? id : entry.name().trim();
                String version = entry.version() == null ? "" : entry.version().trim();
                normalized.add(new ModEntry(id, name, version));
            }
        }
        normalized.sort((a, b) -> {
            int nameOrder = a.name().compareToIgnoreCase(b.name());
            return nameOrder != 0 ? nameOrder : a.id().compareTo(b.id());
        });
        synchronized (LOCK) {
            loadedMods = List.copyOf(normalized);
            loadedModIds = Set.copyOf(ids);
            SOURCE_OWNERS.clear();
        }
    }

    public static List<ModEntry> loadedMods() {
        return loadedMods;
    }

    public static Set<String> loadedModIds() {
        return loadedModIds;
    }

    /**
     * Remembers which mod declared the translation keys used to build a piece
     * of rendered text. Called before flattening the component into a string.
     */
    public static void rememberSourceOwners(String source, Collection<String> translationKeys) {
        if (source == null || source.isBlank() || translationKeys == null || translationKeys.isEmpty()) {
            return;
        }
        Set<String> owners = new LinkedHashSet<>();
        for (String key : translationKeys) {
            String owner = resolveModId(key);
            if (owner != null) {
                owners.add(owner);
            }
        }
        if (owners.isEmpty()) {
            return;
        }
        String normalizedSource = source.strip();
        synchronized (LOCK) {
            Set<String> existing = SOURCE_OWNERS.get(normalizedSource);
            if (existing == null) {
                existing = new LinkedHashSet<>();
                SOURCE_OWNERS.put(normalizedSource, existing);
            }
            existing.addAll(owners);
        }
    }

    public static void rememberSourceOwner(String source, String modId) {
        if (modId == null || modId.isBlank()) {
            return;
        }
        rememberSourceOwners(source, List.of(modId));
    }

    /**
     * Resolves a translation key such as {@code item.create.mechanical_press}
     * or {@code gui.examplemod.title} to a loaded mod id. Vanilla keys usually
     * have no namespace segment, so an otherwise-unmatched key belongs to
     * Minecraft when the vanilla entry is present.
     */
    public static String resolveModId(String translationKey) {
        if (translationKey == null || translationKey.isBlank()) {
            return null;
        }
        Set<String> ids = loadedModIds;
        if (ids.isEmpty()) {
            return null;
        }
        String lower = translationKey.toLowerCase(Locale.ROOT);
        String best = null;
        for (String part : lower.split("\\.")) {
            if (!part.isEmpty() && ids.contains(part)
                    && (best == null || part.length() > best.length())) {
                best = part;
            }
        }
        if (best != null) {
            return best;
        }
        return ids.contains("minecraft") ? "minecraft" : null;
    }

    /**
     * A source is hidden only when every mod known to have authored the same
     * rendered string has been disabled. Shared strings used by another enabled
     * mod therefore remain translatable.
     */
    public static boolean isBlockedByDisabledMod(String source, Collection<String> disabledMods) {
        if (source == null || disabledMods == null || disabledMods.isEmpty()) {
            return false;
        }
        Set<String> owners;
        synchronized (LOCK) {
            owners = SOURCE_OWNERS.get(source.strip());
            if (owners == null || owners.isEmpty()) {
                return false;
            }
            owners = Set.copyOf(owners);
        }
        for (String owner : owners) {
            if (!isDisabled(owner, disabledMods)) {
                return false;
            }
        }
        return true;
    }

    /** Used by the "全部禁用" action even for strings with no attributed key. */
    public static boolean areAllLoadedModsDisabled(Collection<String> disabledMods) {
        if (disabledMods == null || loadedModIds.isEmpty()) {
            return false;
        }
        for (String id : loadedModIds) {
            if (!isDisabled(id, disabledMods)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isDisabled(String modId, Collection<String> disabledMods) {
        if (disabledMods instanceof Set<?> set && set.contains(modId)) {
            return true;
        }
        for (String disabled : disabledMods) {
            if (disabled != null && disabled.trim().equalsIgnoreCase(modId)) {
                return true;
            }
        }
        return false;
    }

    public static void clearSourceOwners() {
        synchronized (LOCK) {
            SOURCE_OWNERS.clear();
        }
    }

    /** Immutable metadata shown by the per-mod filter screen. */
    public record ModEntry(String id, String name, String version) {
    }
}
