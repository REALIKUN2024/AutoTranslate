package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.GuideTranslation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "guideme.layout.flow.LineBuilder", remap = false)
public abstract class GuideLineBuilderMixin {
    // Replace only the layout input. GuideME keeps the original link, style and searchable text.
    @ModifyVariable(method = "appendText", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private String autotranslate$beforeLineBreaks(String text) {
        GuideTranslation page = GuideTranslation.current();
        return page == null ? text : page.text(text);
    }
}
