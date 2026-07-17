package com.kodari.commandpouch;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CommandPouchClient implements ClientModInitializer {
    public static final String MOD_ID = "commandpouch";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "main")
    );
    private static final KeyMapping OPEN_KEY = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.commandpouch.open", 82, CATEGORY)
    );

    private static boolean screenToggleArmed;

    @Override
    public void onInitializeClient() {
        CommandPouchConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(CommandPouchClient::handleKeybind);
    }

    private static void handleKeybind(Minecraft client) {
        while (OPEN_KEY.consumeClick()) {
            if (client.gui.screen() == null) {
                client.gui.setScreen(new CommandPouchScreen());
            }
        }
    }

    static void prepareScreenToggle() {
        screenToggleArmed = !OPEN_KEY.isDown();
    }

    static boolean handleScreenToggle(KeyEvent event, Minecraft client) {
        if (!OPEN_KEY.matches(event)) {
            return false;
        }

        if (screenToggleArmed) {
            screenToggleArmed = false;
            client.gui.setScreen(null);
        }
        return true;
    }

    static void handleScreenToggleRelease(KeyEvent event) {
        if (OPEN_KEY.matches(event)) {
            screenToggleArmed = true;
        }
    }
}
