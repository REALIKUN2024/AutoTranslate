package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TranslationGuard;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Book-and-quill pages use a MultiLineEditBox. Its wrapping, cursor placement
 * and editing calculations must use the original player text when book text is
 * ignored, otherwise translated-width estimates make line breaks drift apart.
 */
@Mixin(MultiLineEditBox.class)
public abstract class MultiLineEditBoxMixin {
    @WrapMethod(method = "setValue(Ljava/lang/String;)V")
    private void autotranslate$suppressSetValue(String value, Operation<Void> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(value);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

    @WrapMethod(method = "setValue(Ljava/lang/String;Z)V")
    private void autotranslate$suppressSetValueFlagged(String value, boolean flag, Operation<Void> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(value, flag);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

    @WrapMethod(method = "setFocused(Z)V")
    private void autotranslate$suppressFocus(boolean focused, Operation<Void> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(focused);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

    @WrapMethod(method = "onClick")
    private void autotranslate$suppressClick(MouseButtonEvent event, boolean doubleClick, Operation<Void> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(event, doubleClick);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

    @WrapMethod(method = "onDrag")
    private void autotranslate$suppressDrag(MouseButtonEvent event, double mouseX, double mouseY,
                                           Operation<Void> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(event, mouseX, mouseY);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

    @WrapMethod(method = "keyPressed")
    private boolean autotranslate$suppressKeyPressed(KeyEvent event, Operation<Boolean> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            return original.call(event);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

    @WrapMethod(method = "charTyped")
    private boolean autotranslate$suppressCharTyped(CharacterEvent event, Operation<Boolean> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            return original.call(event);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

    @WrapMethod(method = "preeditUpdated")
    private boolean autotranslate$suppressPreedit(PreeditEvent event, Operation<Boolean> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            return original.call(event);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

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

    @WrapMethod(method = "extractDecorations")
    private void autotranslate$suppressDecorations(GuiGraphicsExtractor graphics, Operation<Void> original) {
        boolean suppress = ClientTranslationRuntime.shouldIgnoreBooks();
        TranslationGuard.enterIf(suppress);
        try {
            original.call(graphics);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }
}
