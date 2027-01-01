package com.ikun.autotranslate.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

final class KeyCompat {
    static KeyMapping create() {
        return new KeyMapping("key.autotranslate.config", GLFW.GLFW_KEY_K,
                KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("autotranslate", "controls")));
    }
}
