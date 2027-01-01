package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TranslationGuard;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import org.joml.Vector2f;
import org.spongepowered.asm.mixin.Mixin;

/** Uses the same sign-ignore context for the edit-screen sign preview and cursor metrics. */
@Mixin(AbstractSignEditScreen.class)
public abstract class SignEditScreenMixin {
    @WrapMethod(method = "extractSignText(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lorg/joml/Vector2f;)V")
    private void autotranslate$guardSignEditText(GuiGraphicsExtractor graphics, Vector2f offset,
                                                  Operation<Void> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreSigns();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(graphics, offset);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }
}
