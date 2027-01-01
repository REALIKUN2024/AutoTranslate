package com.ikun.autotranslate.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** 26.1.2 still exposes the active screen directly on Minecraft. */
public final class ScreenCompat {
    public static final String HUD_CLASS = "net.minecraft.client.gui.Gui";

    private ScreenCompat() {
    }

    public static Screen currentScreen(Minecraft minecraft) {
        return minecraft.screen;
    }

    public static void setScreen(Minecraft minecraft, Screen screen) {
        minecraft.setScreen(screen);
    }
}
