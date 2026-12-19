package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Written and writable book pages are player-authored content.
 */
@Mixin(BookViewScreen.class)
public abstract class BookViewScreenMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"))
    private void autotranslate$suppressBeforeRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                    float partialTick, CallbackInfo ci) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreBooks());
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("RETURN"))
    private void autotranslate$suppressAfterRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                   float partialTick, CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreBooks());
    }
}
