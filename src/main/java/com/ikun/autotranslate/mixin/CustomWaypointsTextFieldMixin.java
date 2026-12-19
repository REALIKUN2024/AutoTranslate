package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optional compatibility for the dev test mod Custom Waypoints. Its editor uses
 * a custom text field instead of vanilla EditBox; this guard keeps the value,
 * placeholder and suggestions inside that field verbatim. With the test mod
 * absent this mixin simply never applies.
 */
@Mixin(targets = "com.cotii.custom_waypoints.client.gui.WaypointEditor$TextField", remap = false)
public abstract class CustomWaypointsTextFieldMixin {
    @Inject(method = "render", at = @At("HEAD"), remap = false)
    private void autotranslate$suppressBeforeRender(CallbackInfo ci) {
        TranslationGuard.enter();
    }

    @Inject(method = "render", at = @At("RETURN"), remap = false)
    private void autotranslate$suppressAfterRender(CallbackInfo ci) {
        TranslationGuard.exit();
    }
}
