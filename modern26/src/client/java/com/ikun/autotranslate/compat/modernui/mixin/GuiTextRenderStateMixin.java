package com.ikun.autotranslate.compat.modernui.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TextTranslation;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.gui.Font;

import java.lang.reflect.Field;

/**
 * ModernUI keeps a prepared text layout per GuiTextRenderState. When a
 * translation arrives asynchronously (or the cache is cleared) that layout is
 * stale, so ensurePrepared would keep returning the old original text forever.
 * Drop the cached preparation only when the current display string changes.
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
    private static Field autotranslate$field(String name) {
        try {
            Field field = GuiTextRenderState.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @Inject(method = "ensurePrepared", at = @At("HEAD"))
    private void autotranslate$refreshWhenTranslationChanges(CallbackInfoReturnable<Font.PreparedText> callback) {
        try {
            if (!this.autotranslate$initialized) {
                Object source = AUTOTRANSLATE$TEXT.get(this);
                if (source == null) {
                    return;
                }
                this.autotranslate$originalText = TextTranslation.plainText(
                        (net.minecraft.util.FormattedCharSequence) source);
                this.autotranslate$lastDisplay = ClientTranslationRuntime.translate(this.autotranslate$originalText);
                this.autotranslate$initialized = true;
                return;
            }
            String currentDisplay = ClientTranslationRuntime.translate(this.autotranslate$originalText);
            if (currentDisplay == null) {
                currentDisplay = this.autotranslate$originalText;
            }
            if (!currentDisplay.equals(this.autotranslate$lastDisplay)) {
                AUTOTRANSLATE$PREPARED.set(this, null);
                AUTOTRANSLATE$BOUNDS.set(this, null);
                this.autotranslate$lastDisplay = currentDisplay;
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
