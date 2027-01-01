package com.ikun.autotranslate.fabric;

import com.ikun.autotranslate.client.FabricClientSetup;
import net.fabricmc.api.ClientModInitializer;

public final class AutoTranslateFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricClientSetup.initialize();
    }
}
