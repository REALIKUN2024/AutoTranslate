package com.ikun.autotranslate.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Small 20x20 main-menu button with the Auto Translate icon. */
public final class ConfigIconButton extends Button {
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath("autotranslate", "textures/gui/config_icon.png");
    private static final int ICON_SIZE = 32;

    public ConfigIconButton(int x, int y, OnPress onPress) {
        super(x, y, 20, 20, Component.empty(), onPress, DEFAULT_NARRATION);
        this.setTooltip(Tooltip.create(Component.translatable("button.autotranslate.config")));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ICON, this.getX() + 2, this.getY() + 2,
                0.0F, 0.0F, 16, 16, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
    }
}
