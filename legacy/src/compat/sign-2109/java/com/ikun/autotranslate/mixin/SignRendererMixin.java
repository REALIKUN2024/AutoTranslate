package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TextTranslation;
import com.ikun.autotranslate.client.TranslationGuard;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
public abstract class SignRendererMixin {
    @Inject(method = "submitSignText", at = @At("HEAD"))
    private void autotranslate$beforeSign(CallbackInfo ci) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreSigns());
    }

    // Font.prepareText runs after submission. Mark only the submitted line,
    // leaving the cached SignText and matching text elsewhere untouched.
    @ModifyArg(method = "submitSignText", index = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitText(Lcom/mojang/blaze3d/vertex/PoseStack;FFLnet/minecraft/util/FormattedCharSequence;ZLnet/minecraft/client/gui/Font$DisplayMode;IIII)V"))
    private FormattedCharSequence autotranslate$protectDeferredLine(FormattedCharSequence line) {
        return ClientTranslationRuntime.shouldIgnoreSigns() ? (TextTranslation.SignLine) line::accept : line;
    }

    @Inject(method = "submitSignText", at = @At("RETURN"))
    private void autotranslate$afterSign(CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreSigns());
    }
}
