package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.AutoTranslateConfigScreen;
import com.ikun.autotranslate.client.ScreenCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a small icon button immediately right of Minecraft Realms. */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    private static final Identifier AUTOTRANSLATE_ICON = Identifier.fromNamespaceAndPath("autotranslate", "config_icon");

    protected TitleScreenMixin() {
        super(Component.empty());
    }

    @Inject(method = "init()V", at = @At("RETURN"))
    private void autotranslate$addConfigButton(CallbackInfo ci) {
        // Realms is the third 200x20 button at height/4 + 96; place the small
        // icon in the same row, right of it (language/accessibility stay below).
        ImageButton button = new ImageButton(this.width / 2 + 104, this.height / 4 + 96, 20, 20,
                new WidgetSprites(AUTOTRANSLATE_ICON),
                pressed -> ScreenCompat.setScreen(Minecraft.getInstance(), new AutoTranslateConfigScreen(this)));
        button.setTooltip(Tooltip.create(Component.translatable("button.autotranslate.config")));
        this.addRenderableWidget(button);
    }
}
