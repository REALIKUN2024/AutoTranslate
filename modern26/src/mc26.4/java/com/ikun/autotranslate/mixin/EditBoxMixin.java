package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ScreenCompat;
import com.ikun.autotranslate.client.TranslationGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Every vanilla text input field renders verbatim. WrapMethod makes the
 * suppression scope exception-safe, including when ModernUI cancels the
 * vanilla EditBox render early.
 */
@Mixin(EditBox.class)
public abstract class EditBoxMixin {
    @WrapMethod(method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
    private void autotranslate$suppressDuringRender(GuiGraphicsExtractor graphics, Operation<Void> original) {
        // 26.4 renders the four sign lines as individual EditBox widgets.
        boolean suppress = ScreenCompat.currentScreen(Minecraft.getInstance()) instanceof AbstractSignEditScreen
                ? ClientTranslationRuntime.shouldIgnoreSigns() : ClientTranslationRuntime.shouldIgnoreTextInputs();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(graphics);
        } finally {
            TranslationGuard.exitIf(suppress);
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
