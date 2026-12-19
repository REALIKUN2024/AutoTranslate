package com.ikun.autotranslate.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** 26.2 moved screen management into Minecraft.gui. */
public final class ScreenCompat {
    private ScreenCompat() {
    }

    public static Screen currentScreen(Minecraft minecraft) {
        return minecraft.gui.screen();
    }

    public static void setScreen(Minecraft minecraft, Screen screen) {
        minecraft.gui.setScreen(screen);
    }
}
