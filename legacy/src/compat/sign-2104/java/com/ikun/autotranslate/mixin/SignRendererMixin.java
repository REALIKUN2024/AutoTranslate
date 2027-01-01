package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TranslationGuard;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
public abstract class SignRendererMixin {
    @Inject(method = "renderSignText", at = @At("HEAD"))
    private void autotranslate$beforeSign(CallbackInfo ci) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreSigns());
    }

    @Inject(method = "renderSignText", at = @At("RETURN"))
    private void autotranslate$afterSign(CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreSigns());
    }
}
