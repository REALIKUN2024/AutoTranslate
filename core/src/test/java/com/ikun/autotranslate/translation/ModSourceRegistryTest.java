package com.ikun.autotranslate.translation;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModSourceRegistryTest {
    @AfterEach
    void reset() {
        ModSourceRegistry.setLoadedMods(List.of());
    }

    @Test
    void resolvesLoadedModFromAnyKeySegment() {
        ModSourceRegistry.setLoadedMods(List.of(
                new ModSourceRegistry.ModEntry("minecraft", "Minecraft", "1.20.1"),
                new ModSourceRegistry.ModEntry("create", "Create", "0.5.1"),
                new ModSourceRegistry.ModEntry("jei", "Just Enough Items", "15.2")));

        assertEquals("create", ModSourceRegistry.resolveModId("block.create.mechanical_press"));
        assertEquals("jei", ModSourceRegistry.resolveModId("jei.category"));
        assertEquals("minecraft", ModSourceRegistry.resolveModId("gui.done"));
    }

    @Test
    void disablingModBlocksOnlyTextAttributedToIt() {
        ModSourceRegistry.setLoadedMods(List.of(
                new ModSourceRegistry.ModEntry("minecraft", "Minecraft", "1.20.1"),
                new ModSourceRegistry.ModEntry("create", "Create", "0.5.1")));
        ModSourceRegistry.rememberSourceOwners("Mechanical Press", List.of("block.create.mechanical_press"));

        assertTrue(ModSourceRegistry.isBlockedByDisabledMod("Mechanical Press", List.of("create")));
        assertFalse(ModSourceRegistry.isBlockedByDisabledMod("Mechanical Press", List.of("minecraft")));
        assertFalse(ModSourceRegistry.isBlockedByDisabledMod("Mechanical Press", List.of("minecraft", "jei")));
        assertFalse(ModSourceRegistry.isBlockedByDisabledMod("Mechanical Press", List.of()));
    }

    @Test
    void sharedStringStaysVisibleWhenAnyOwnerIsEnabled() {
        ModSourceRegistry.setLoadedMods(List.of(
                new ModSourceRegistry.ModEntry("mod_a", "Mod A", "1"),
                new ModSourceRegistry.ModEntry("mod_b", "Mod B", "1")));
        ModSourceRegistry.rememberSourceOwners("Shared label", List.of("gui.mod_a.shared"));
        ModSourceRegistry.rememberSourceOwners("Shared label", List.of("gui.mod_b.shared"));

        assertFalse(ModSourceRegistry.isBlockedByDisabledMod("Shared label", List.of("mod_a")));
        assertTrue(ModSourceRegistry.isBlockedByDisabledMod("Shared label", List.of("mod_a", "mod_b")));
    }

    @Test
    void allDisabledCoversTextWithoutAttribution() {
        ModSourceRegistry.setLoadedMods(List.of(
                new ModSourceRegistry.ModEntry("mod_a", "Mod A", "1"),
                new ModSourceRegistry.ModEntry("mod_b", "Mod B", "1")));
        assertFalse(ModSourceRegistry.areAllLoadedModsDisabled(List.of("mod_a")));
        assertTrue(ModSourceRegistry.areAllLoadedModsDisabled(List.of("mod_a", "mod_b")));
        assertFalse(ModSourceRegistry.areAllLoadedModsDisabled(List.of()));
    }
}
