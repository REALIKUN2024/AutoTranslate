package com.ikun.autotranslate.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Small Minecraft-version differences kept out of the shared legacy client. */
public final class ClientCompat {
    private ClientCompat() {
    }

    public static void renderBackground(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Screen draws its own background from 1.20.2 on. A second blur in the same frame crashes 1.21.6+.
    }
}
