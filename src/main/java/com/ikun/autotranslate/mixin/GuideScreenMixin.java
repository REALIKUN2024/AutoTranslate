package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.GuideTranslation;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "guideme.internal.screen.GuideScreen", remap = false)
public abstract class GuideScreenMixin implements GuideTranslation.Host {
    @Unique private GuideTranslation autotranslate$page;

    @Shadow(remap = false)
    private void updateScreenLayout() {
        throw new AssertionError();
    }

    @Override
    public GuideTranslation autotranslate$page() {
        return autotranslate$page;
    }

    @Inject(method = "loadPage", at = @At("HEAD"), remap = false)
    private void autotranslate$startPage(ResourceLocation page, CallbackInfo ci) {
        autotranslate$page = new GuideTranslation(page.getNamespace());
    }

    @Inject(method = "scaledRender", at = @At("HEAD"), remap = false)
    private void autotranslate$refreshPage(CallbackInfo ci) {
        if (autotranslate$page != null && autotranslate$page.needsLayout()) {
            updateScreenLayout();
        }
    }
}
