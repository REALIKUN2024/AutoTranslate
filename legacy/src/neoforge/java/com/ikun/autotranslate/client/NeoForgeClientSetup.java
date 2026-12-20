package com.ikun.autotranslate.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.ikun.autotranslate.translation.ModSourceRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * NeoForge 1.21.1 client wiring. Chat markers are read from the same NeoForge
 * event bus, and the config screen opens with a rebindable key (default K).
 */
public final class NeoForgeClientSetup {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static KeyMapping configKey;

    private NeoForgeClientSetup() {
    }

    public static synchronized void initialize(IEventBus modBus) {
        ClientTranslationRuntime.setConfigDir(FMLPaths.CONFIGDIR.get().resolve("autotranslate"));
        ClientTranslationRuntime.initialize();
        ClientTranslationRuntime.setAvailableMods(ModList.get().getMods().stream()
                .map(info -> new ModSourceRegistry.ModEntry(
                        info.getModId(), info.getDisplayName(), info.getVersion().toString()))
                .toList());

        NeoForge.EVENT_BUS.addListener(NeoForgeClientSetup::onChatReceived);
        NeoForge.EVENT_BUS.addListener(NeoForgeClientSetup::onOutgoingChat);
        modBus.addListener(NeoForgeClientSetup::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (configKey == null) {
                return;
            }
            Minecraft client = Minecraft.getInstance();
            while (configKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new AutoTranslateConfigScreen(null));
                }
            }
            ClientTranslationRuntime.rememberOnlinePlayers(client);
        });
        LOGGER.info("NeoForge 1.21.1 client initialized; config key default=K");
    }

    private static void onChatReceived(ClientChatReceivedEvent event) {
        if (event instanceof ClientChatReceivedEvent.Player || !event.isSystem()) {
            ClientTranslationRuntime.rememberPlayerMessage(event.getMessage().getString());
        } else {
            ClientTranslationRuntime.rememberOtherChatMessage(event.getMessage().getString());
        }
    }

    private static void onOutgoingChat(ClientChatEvent event) {
        if (event.getMessage().strip().startsWith("/")) {
            ClientTranslationRuntime.rememberOutgoingCommand(event.getMessage());
        } else {
            ClientTranslationRuntime.rememberOutgoingMessage(event.getMessage());
        }
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        configKey = new KeyMapping(
                "key.autotranslate.config",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.categories.autotranslate");
        event.register(configKey);
        LOGGER.info("Registered NeoForge config key mapping; default=K");
    }
}
