package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TranslationGuard;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineEditBox;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Book-and-quill pages use a MultiLineEditBox. Its wrapping, cursor placement
 * and editing calculations must use the original player text when book text is
 * ignored, otherwise translated-width estimates make line breaks drift apart.
 */
@Mixin(MultiLineEditBox.class)
public abstract class MultiLineContentsMixin {
    @WrapMethod(method = "extractContents")
    private void autotranslate$suppressContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                float partialTick, Operation<Void> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(graphics, mouseX, mouseY, partialTick);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }
}
