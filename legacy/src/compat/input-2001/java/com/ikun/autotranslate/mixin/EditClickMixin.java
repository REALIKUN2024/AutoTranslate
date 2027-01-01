package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EditBox.class)
public abstract class EditClickMixin {
    @WrapMethod(method = "onClick(DD)V")
    private void autotranslate$suppressDuringClickLayout(double mouseX, double mouseY, Operation<Void> original) {
        TranslationGuard.enter();
        try {
            original.call(mouseX, mouseY);
        } finally {
            TranslationGuard.exit();
        }
    }
}
