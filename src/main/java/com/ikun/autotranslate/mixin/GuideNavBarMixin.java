package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.GuideTranslation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "guideme.internal.screen.GuideNavBar", remap = false)
public abstract class GuideNavBarMixin {
    @Shadow(remap = false)
    private void updateLayout() {
        throw new AssertionError();
    }

    // GuideScreen sets the sidebar mode on each layout, but the rows have separate cached lines.
    @Inject(method = "setPinned", at = @At("RETURN"), remap = false)
    private void autotranslate$refreshRows(CallbackInfo ci) {
        if (GuideTranslation.current() != null) {
            updateLayout();
        }
    }
}
