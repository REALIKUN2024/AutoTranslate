package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.GuideTranslation;
import com.ikun.autotranslate.client.TranslationGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "guideme.layout.flow.LineTextRun", remap = false)
public abstract class GuideLineTextRunMixin {
    // The font would otherwise translate already measured fragments a second time.
    @Inject(method = "renderBatch", at = @At("HEAD"), remap = false)
    private void autotranslate$beginRun(CallbackInfo ci) {
        TranslationGuard.enterIf(GuideTranslation.current() != null);
    }

    @Inject(method = "renderBatch", at = @At("RETURN"), remap = false)
    private void autotranslate$endRun(CallbackInfo ci) {
        TranslationGuard.exitIf(GuideTranslation.current() != null);
    }
}
