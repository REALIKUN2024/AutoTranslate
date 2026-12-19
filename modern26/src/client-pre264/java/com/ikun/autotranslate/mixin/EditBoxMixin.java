package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Every vanilla text input field renders verbatim. This covers the chat input,
 * world name, search boxes, anvil renaming, sign editing, and our own config UI.
 * WrapMethod is used instead of HEAD/RETURN injections because ModernUI cancels
 * extractWidgetRenderState early; a RETURN-only exit would never run and would
 * leave TranslationGuard suppressed for the rest of the session.
 */
@Mixin(EditBox.class)
public abstract class EditBoxMixin {
    @WrapMethod(method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V")
    private void autotranslate$suppressDuringRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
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

    @WrapMethod(method = "onClick(Lnet/minecraft/client/input/MouseButtonEvent;Z)V")
    private void autotranslate$suppressDuringClickLayout(MouseButtonEvent event, boolean doubleClick,
                                                         Operation<Void> original) {
        TranslationGuard.enter();
        try {
            original.call(event, doubleClick);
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
