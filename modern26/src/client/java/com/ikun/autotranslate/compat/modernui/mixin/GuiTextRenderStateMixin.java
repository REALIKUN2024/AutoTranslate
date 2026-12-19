package com.ikun.autotranslate.compat.modernui.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TextTranslation;
import com.ikun.autotranslate.client.TranslationGuard;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * Bridges the deferred 26.x GUI text pipeline to Auto Translate.
 *
 * ModernUI keeps a prepared layout per GuiTextRenderState. That layout becomes
 * stale when an async translation arrives or the cache is cleared, so drop the
 * cached preparation when the current display string changes.
 *
 * States created inside a suppressed scope (EditBox input, this mod's config
 * screen) are marked at construction time and remain suppressed for their whole
 * ensurePrepared call, even though deferred preparation happens after the
 * extraction guard has already been exited.
 */
@Mixin(GuiTextRenderState.class)
public abstract class GuiTextRenderStateMixin {
    @Unique
    private static final Field AUTOTRANSLATE$TEXT = autotranslate$field("text");
    @Unique
    private static final Field AUTOTRANSLATE$PREPARED = autotranslate$field("preparedText");
    @Unique
    private static final Field AUTOTRANSLATE$BOUNDS = autotranslate$field("bounds");

    @Unique
    private String autotranslate$originalText;
    @Unique
    private String autotranslate$lastDisplay;
    @Unique
    private boolean autotranslate$initialized;
    @Unique
    private boolean autotranslate$excluded;

    @Unique
    private static Field autotranslate$field(String name) {
        try {
            Field field = GuiTextRenderState.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void autotranslate$rememberSuppression(CallbackInfo callback) {
        this.autotranslate$excluded = TranslationGuard.isSuppressed();
    }

    @WrapMethod(method = "ensurePrepared")
    private Font.PreparedText autotranslate$aroundEnsurePrepared(Operation<Font.PreparedText> original) {
        if (this.autotranslate$excluded) {
            TranslationGuard.enter();
            try {
                return original.call();
            } finally {
                TranslationGuard.exit();
            }
        }

        try {
            if (!this.autotranslate$initialized) {
                Object source = AUTOTRANSLATE$TEXT.get(this);
                if (source != null) {
                    this.autotranslate$originalText = TextTranslation.plainText(
                            (net.minecraft.util.FormattedCharSequence) source);
                    this.autotranslate$lastDisplay = ClientTranslationRuntime.translate(this.autotranslate$originalText);
                    this.autotranslate$initialized = true;
                }
            } else {
                String currentDisplay = ClientTranslationRuntime.translate(this.autotranslate$originalText);
                if (currentDisplay == null) {
                    currentDisplay = this.autotranslate$originalText;
                }
                if (!currentDisplay.equals(this.autotranslate$lastDisplay)) {
                    AUTOTRANSLATE$PREPARED.set(this, null);
                    AUTOTRANSLATE$BOUNDS.set(this, null);
                    this.autotranslate$lastDisplay = currentDisplay;
                }
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return original.call();
    }
}
