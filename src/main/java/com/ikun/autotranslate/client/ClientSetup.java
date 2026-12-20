package com.ikun.autotranslate.client;

import com.ikun.autotranslate.AutoTranslateMod;
import com.ikun.autotranslate.translation.ModSourceRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client bootstrap: starts the translation runtime and exposes the screen in
 * Forge's Mods list (Mods -> Auto Translate -> Config).
 */
@OnlyIn(Dist.CLIENT)
public final class ClientSetup {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");

    private ClientSetup() {
    }

    public static void initialize() {
        ClientTranslationRuntime.initialize();
        ClientTranslationRuntime.setAvailableMods(ModList.get().getMods().stream()
                .map(info -> new ModSourceRegistry.ModEntry(
                        info.getModId(), info.getDisplayName(), info.getVersion().toString()))
                .toList());
        ModList.get().getModContainerById(AutoTranslateMod.MOD_ID)
                .orElseThrow(() -> new IllegalStateException("Auto Translate mod container is missing"))
                .registerExtensionPoint(
                        ConfigScreenHandler.ConfigScreenFactory.class,
                        () -> new ConfigScreenHandler.ConfigScreenFactory(
                                (minecraft, parent) -> new AutoTranslateConfigScreen(parent)));
        LOGGER.info("Registered config screen (Mods > Auto Translate > Config)");
    }
}
