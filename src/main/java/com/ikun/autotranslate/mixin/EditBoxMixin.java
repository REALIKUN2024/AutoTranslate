package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every vanilla text input field renders verbatim. This covers the chat input,
 * world name, search boxes, anvil renaming, sign editing, and our own config UI.
 */
@Mixin(EditBox.class)
public abstract class EditBoxMixin {
    @Inject(method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"))
    private void autotranslate$suppressBeforeRender(GuiGraphics graphics, int mouseX, int mouseY,
                                                    float partialTick, CallbackInfo ci) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreTextInputs());
    }

    @Inject(method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("RETURN"))
    private void autotranslate$suppressAfterRender(GuiGraphics graphics, int mouseX, int mouseY,
                                                   float partialTick, CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreTextInputs());
    }

    /**
     * setValue() -> moveCursorToEnd() -> setHighlightPos() computes displayPos
     * from font widths before the first frame is drawn. It must use the same
     * untranslated widths as renderWidget, otherwise a prefilled "New World"
     * can be scrolled so only "ld" remains visible.
     */
    @Inject(method = "setHighlightPos(I)V", at = @At("HEAD"))
    private void autotranslate$suppressBeforeHighlightLayout(int position, CallbackInfo ci) {
        TranslationGuard.enter();
    }

    @Inject(method = "setHighlightPos(I)V", at = @At("RETURN"))
    private void autotranslate$suppressAfterHighlightLayout(int position, CallbackInfo ci) {
        TranslationGuard.exit();
    }

    @Inject(method = "setCursorPosition(I)V", at = @At("HEAD"))
    private void autotranslate$suppressBeforeCursorLayout(int position, CallbackInfo ci) {
        TranslationGuard.enter();
    }

    @Inject(method = "setCursorPosition(I)V", at = @At("RETURN"))
    private void autotranslate$suppressAfterCursorLayout(int position, CallbackInfo ci) {
        TranslationGuard.exit();
    }

    @Inject(method = "onClick(DD)V", at = @At("HEAD"))
    private void autotranslate$suppressBeforeClickLayout(double mouseX, double mouseY, CallbackInfo ci) {
        TranslationGuard.enter();
    }

    @Inject(method = "onClick(DD)V", at = @At("RETURN"))
    private void autotranslate$suppressAfterClickLayout(double mouseX, double mouseY, CallbackInfo ci) {
        TranslationGuard.exit();
    }

    @Inject(method = "getScreenX(I)I", at = @At("HEAD"))
    private void autotranslate$suppressBeforeScreenX(int position, CallbackInfoReturnable<Integer> cir) {
        TranslationGuard.enter();
    }

    @Inject(method = "getScreenX(I)I", at = @At("RETURN"))
    private void autotranslate$suppressAfterScreenX(int position, CallbackInfoReturnable<Integer> cir) {
        TranslationGuard.exit();
    }
}
