package com.ikun.autotranslate.fabric;

import com.ikun.autotranslate.legacy.LegacyBootstrap;
import net.fabricmc.api.ClientModInitializer;

public final class AutoTranslateFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // The per-Minecraft-era adapter lives in mc<compat>/java. Until a given
        // era is ported it falls back to the bootstrap-only log message.
        try {
            Class.forName("com.ikun.autotranslate.client.FabricClientSetup")
                    .getMethod("initialize")
                    .invoke(null);
        } catch (ReflectiveOperationException exception) {
            LegacyBootstrap.initializeClient();
        }
    }
}
