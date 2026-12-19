package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TextTranslation;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Remembers every wrapped line of player-authored chat messages so that the
 * Font layer keeps those lines verbatim. System/server messages are untouched.
 */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Shadow
    @Final
    private List<GuiMessage> allMessages;

    @Shadow
    @Final
    private List<GuiMessage.Line> trimmedMessages;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    public abstract int getWidth();

    @Shadow
    public abstract double getScale();

    @Unique
    private Set<GuiMessage.Line> autotranslate$linesBeforeAdd;

    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("HEAD"))
    private void autotranslate$beforeAdd(Component content, MessageSignature signature, GuiMessageTag tag,
                                         CallbackInfo ci) {
        this.autotranslate$linesBeforeAdd = null;
        String plainText = content.getString();
        boolean playerAuthored = ClientTranslationRuntime.isPlayerAuthored(plainText);
        boolean commandRelated = !playerAuthored && ClientTranslationRuntime.isCommandContextMessage(content);
        if (!playerAuthored && !commandRelated) {
            return;
        }
        if (commandRelated) {
            // Register before addMessage() wraps/splits the component, so the
            // first wrap does not translate command syntax either.
            ClientTranslationRuntime.rememberCommandMessage(plainText);
        }
        Set<GuiMessage.Line> previous = Collections.newSetFromMap(new IdentityHashMap<>());
        previous.addAll(this.trimmedMessages);
        this.autotranslate$linesBeforeAdd = previous;
    }

    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("RETURN"))
    private void autotranslate$afterAdd(Component content, MessageSignature signature, GuiMessageTag tag,
                                        CallbackInfo ci) {
        Set<GuiMessage.Line> previous = this.autotranslate$linesBeforeAdd;
        this.autotranslate$linesBeforeAdd = null;
        if (previous == null) {
            return;
        }
        for (GuiMessage.Line line : this.trimmedMessages) {
            if (!previous.contains(line)) {
                ClientTranslationRuntime.rememberPlayerLine(TextTranslation.plainText(line.content()));
            }
        }
    }

    @Inject(method = "refreshTrimmedMessages", at = @At("RETURN"))
    private void autotranslate$rememberRefreshedPlayerLines(CallbackInfo ci) {
        if (this.allMessages.isEmpty()) {
            return;
        }
        int maxWidth = Mth.floor((double) this.getWidth() / this.getScale());
        for (GuiMessage message : this.allMessages) {
            if (!ClientTranslationRuntime.isPlayerAuthored(message.content().getString())) {
                continue;
            }
            int width = maxWidth;
            GuiMessageTag tag = message.tag();
            if (tag != null && tag.icon() != null) {
                width -= tag.icon().width + 4 + 2;
            }
            List<FormattedCharSequence> lines = ComponentRenderUtils.wrapComponents(
                    message.content(), width, this.minecraft.font);
            for (FormattedCharSequence line : lines) {
                ClientTranslationRuntime.rememberPlayerLine(TextTranslation.plainText(line));
            }
        }
    }
}
