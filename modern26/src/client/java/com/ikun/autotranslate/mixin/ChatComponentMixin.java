package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TextTranslation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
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
 * Classifies chat lines as player chat, other chat, or the always-ignored
 * command-context line. The actual ignore decision is made by the runtime from
 * the user's ignore settings. Wrapped lines inherit their message's class.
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
    abstract int getWidth();

    @Shadow
    public abstract double getScale();

    @Unique
    private Set<GuiMessage.Line> autotranslate$linesBeforeAdd;
    @Unique
    private boolean autotranslate$pendingPlayer;
    @Unique
    private boolean autotranslate$pendingCommand;
    @Unique
    private boolean autotranslate$pendingOther;

    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("HEAD"))
    private void autotranslate$beforeAdd(Component content, MessageSignature signature, GuiMessageSource source,
                                         GuiMessageTag tag, CallbackInfo ci) {
        String plainText = content.getString();
        boolean playerAuthored = ClientTranslationRuntime.isPlayerAuthored(plainText);
        boolean commandRelated = !playerAuthored && ClientTranslationRuntime.isCommandContextMessage(content);
        boolean other = !playerAuthored && !commandRelated;
        this.autotranslate$pendingPlayer = playerAuthored;
        this.autotranslate$pendingCommand = commandRelated;
        this.autotranslate$pendingOther = other;
        this.autotranslate$linesBeforeAdd = null;

        if (playerAuthored) {
            ClientTranslationRuntime.rememberPlayerMessage(plainText);
        } else if (commandRelated) {
            // Register before addMessage() wraps/splits the component, so the
            // first wrap does not translate command syntax either.
            ClientTranslationRuntime.rememberCommandMessage(plainText);
        } else {
            ClientTranslationRuntime.rememberOtherChatMessage(plainText);
        }
        Set<GuiMessage.Line> previous = Collections.newSetFromMap(new IdentityHashMap<>());
        previous.addAll(this.trimmedMessages);
        this.autotranslate$linesBeforeAdd = previous;
    }

    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("RETURN"))
    private void autotranslate$afterAdd(Component content, MessageSignature signature, GuiMessageSource source,
                                        GuiMessageTag tag, CallbackInfo ci) {
        Set<GuiMessage.Line> previous = this.autotranslate$linesBeforeAdd;
        this.autotranslate$linesBeforeAdd = null;
        boolean player = this.autotranslate$pendingPlayer;
        boolean command = this.autotranslate$pendingCommand;
        boolean other = this.autotranslate$pendingOther;
        this.autotranslate$pendingPlayer = false;
        this.autotranslate$pendingCommand = false;
        this.autotranslate$pendingOther = false;
        if (previous == null) {
            return;
        }
        for (GuiMessage.Line line : this.trimmedMessages) {
            if (previous.contains(line)) {
                continue;
            }
            String lineText = TextTranslation.plainText(line.content());
            if (command) {
                ClientTranslationRuntime.rememberCommandLine(lineText);
            } else if (player) {
                ClientTranslationRuntime.rememberPlayerLine(lineText);
            } else if (other) {
                ClientTranslationRuntime.rememberOtherChatLine(lineText);
            }
        }
    }

    @Inject(method = "refreshTrimmedMessages", at = @At("RETURN"))
    private void autotranslate$rememberRefreshedLines(CallbackInfo ci) {
        if (this.allMessages.isEmpty()) {
            return;
        }
        int maxWidth = Mth.floor(this.getWidth() / this.getScale());
        for (GuiMessage message : this.allMessages) {
            String plainText = message.content().getString();
            boolean player = ClientTranslationRuntime.isPlayerAuthored(plainText);
            boolean command = !player && ClientTranslationRuntime.isCommandContextMessage(message.content());
            if (player) {
                ClientTranslationRuntime.rememberPlayerMessage(plainText);
            } else if (!command) {
                ClientTranslationRuntime.rememberOtherChatMessage(plainText);
            }
            List<FormattedCharSequence> lines = message.splitLines(this.minecraft.font, maxWidth);
            for (FormattedCharSequence line : lines) {
                String lineText = TextTranslation.plainText(line);
                if (command) {
                    ClientTranslationRuntime.rememberCommandLine(lineText);
                } else if (player) {
                    ClientTranslationRuntime.rememberPlayerLine(lineText);
                } else {
                    ClientTranslationRuntime.rememberOtherChatLine(lineText);
                }
            }
        }
    }
}
