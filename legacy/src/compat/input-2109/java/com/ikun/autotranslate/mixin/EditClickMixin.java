package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EditBox.class)
public abstract class EditClickMixin {
    @WrapMethod(method = "onClick(Lnet/minecraft/client/input/MouseButtonEvent;Z)V")
    private void autotranslate$suppressDuringClickLayout(MouseButtonEvent event, boolean doubleClick, Operation<Void> original) {
        TranslationGuard.enter();
        try {
            original.call(event, doubleClick);
        } finally {
            TranslationGuard.exit();
        }
    }
}
