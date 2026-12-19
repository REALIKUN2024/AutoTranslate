package com.ikun.autotranslate.fabric;

import com.ikun.autotranslate.modern.client.FabricModernClientSetup;
import net.fabricmc.api.ClientModInitializer;

public final class AutoTranslateFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricModernClientSetup.initialize();
    }
}
