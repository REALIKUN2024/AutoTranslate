package com.ikun.autotranslate.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Small Minecraft-version differences kept out of the shared legacy client. */
public final class ClientCompat {
    private ClientCompat() {
    }

    public static void renderBackground(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        screen.renderBackground(graphics, mouseX, mouseY, partialTick);
    }
}
