package com.ikun.autotranslate;

import com.ikun.autotranslate.client.ClientSetup;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(AutoTranslateMod.MOD_ID)
public final class AutoTranslateMod {
    public static final String MOD_ID = "autotranslate";

    public AutoTranslateMod() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientSetup.initialize();
        }
    }
}
