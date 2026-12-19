package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.AutoTranslateConfigScreen;
import com.ikun.autotranslate.client.ConfigIconButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a small icon button immediately right of Minecraft Realms. */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin() {
        super(Component.empty());
    }

    @Inject(method = "init()V", at = @At("RETURN"))
    private void autotranslate$addConfigButton(CallbackInfo ci) {
        // Realms is the third 200x20 button at height/4 + 96; place the small
        // icon in the same row, right of it (accessibility stays below).
        ConfigIconButton button = new ConfigIconButton(this.width / 2 + 104, this.height / 4 + 96,
                pressed -> Minecraft.getInstance().setScreen(new AutoTranslateConfigScreen(this)));
        this.addRenderableWidget(button);
    }
}
