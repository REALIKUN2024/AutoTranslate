package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TranslationGuard;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import org.spongepowered.asm.mixin.Mixin;

/** Uses the same sign-ignore context for the edit-screen sign preview and cursor metrics. */
@Mixin(AbstractSignEditScreen.class)
public abstract class SignEditScreenMixin {
    @WrapMethod(method = "getLineWidth(Ljava/lang/String;)I")
    private int autotranslate$measureSignLine(String value, Operation<Integer> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreSigns();
        TranslationGuard.enterIf(suppress);
        try {
            return original.call(value);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }
}
