package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Command-specific UI stays verbatim: autocomplete suggestions, command usage
 * and parse-error pointers all contain literal command syntax. Width
 * calculation (updateCommandInfo/showSuggestions) is guarded too so the box
 * around untranslated suggestions is measured with the same text that is drawn.
 */
@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
    @Inject(method = "updateCommandInfo", at = @At("HEAD"))
    private void autotranslate$suppressBeforeUpdate(CallbackInfo ci) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreCommandText());
    }

    @Inject(method = "updateCommandInfo", at = @At("RETURN"))
    private void autotranslate$suppressAfterUpdate(CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreCommandText());
    }

    @Inject(method = "showSuggestions(Z)V", at = @At("HEAD"))
    private void autotranslate$suppressBeforeShow(boolean regenerate, CallbackInfo ci) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreCommandText());
    }

    @Inject(method = "showSuggestions(Z)V", at = @At("RETURN"))
    private void autotranslate$suppressAfterShow(boolean regenerate, CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreCommandText());
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V", at = @At("HEAD"))
    private void autotranslate$suppressBeforeRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreCommandText());
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V", at = @At("RETURN"))
    private void autotranslate$suppressAfterRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreCommandText());
    }
}
