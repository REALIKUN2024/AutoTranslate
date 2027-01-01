package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.GuideTranslation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "guideme.document.block.LytDocument", remap = false)
public abstract class GuideDocumentMixin {
    @Unique private Object autotranslate$layoutToken;

    @Shadow(remap = false)
    private void invalidateLayout() {
        throw new AssertionError();
    }

    @Inject(method = "updateLayout", at = @At("HEAD"), remap = false)
    private void autotranslate$invalidateTranslatedLines(CallbackInfo ci) {
        // GuideME otherwise reuses its old lines when the screen width hasn't changed.
        GuideTranslation page = GuideTranslation.current();
        if (page != null && page.layoutToken() != autotranslate$layoutToken) {
            autotranslate$layoutToken = page.layoutToken();
            invalidateLayout();
        }
    }
}
