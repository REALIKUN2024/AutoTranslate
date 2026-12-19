package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Every vanilla text input field renders verbatim. WrapMethod guarantees the
 * suppression scope is left even when ModernUI or another mod cancels the
 * vanilla widget render early.
 */
@Mixin(EditBox.class)
public abstract class EditBoxMixin {
    @WrapMethod(method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V")
    private void autotranslate$suppressDuringRender(GuiGraphics graphics, int mouseX, int mouseY,
                                                    float partialTick, Operation<Void> original) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreTextInputs());
        try {
            original.call(graphics, mouseX, mouseY, partialTick);
        } finally {
            TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreTextInputs());
        }
    }

    /**
     * setValue() -> moveCursorToEnd() -> setHighlightPos() computes displayPos
     * from font widths before the first frame is drawn. It must use the same
     * untranslated widths as renderWidget, otherwise a prefilled "New World"
     * can be scrolled so only "ld" remains visible.
     */
    @WrapMethod(method = "setHighlightPos(I)V")
    private void autotranslate$suppressDuringHighlightLayout(int position, Operation<Void> original) {
        TranslationGuard.enter();
        try {
            original.call(position);
        } finally {
            TranslationGuard.exit();
        }
    }

    @WrapMethod(method = "setCursorPosition(I)V")
    private void autotranslate$suppressDuringCursorLayout(int position, Operation<Void> original) {
        TranslationGuard.enter();
        try {
            original.call(position);
        } finally {
            TranslationGuard.exit();
        }
    }

    @WrapMethod(method = "onClick(DD)V")
    private void autotranslate$suppressDuringClickLayout(double mouseX, double mouseY, Operation<Void> original) {
        TranslationGuard.enter();
        try {
            original.call(mouseX, mouseY);
        } finally {
            TranslationGuard.exit();
        }
    }

    @WrapMethod(method = "getScreenX(I)I")
    private int autotranslate$suppressDuringScreenX(int position, Operation<Integer> original) {
        TranslationGuard.enter();
        try {
            return original.call(position);
        } finally {
            TranslationGuard.exit();
        }
    }
}
