package com.ikun.autotranslate.client;

import net.minecraft.resources.ResourceLocation;

final class IconCompat {
    private IconCompat() {
    }

    static ResourceLocation texture() {
        return new ResourceLocation("autotranslate", "textures/gui/config_icon.png");
    }
}
