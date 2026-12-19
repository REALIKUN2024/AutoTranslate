package com.ikun.autotranslate.neoforge;

import com.ikun.autotranslate.modern.client.NeoForgeModernClientSetup;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = "autotranslate", dist = Dist.CLIENT)
public final class AutoTranslateNeoForge {
    public AutoTranslateNeoForge(IEventBus modBus) {
        NeoForgeModernClientSetup.initialize(modBus);
    }
}
