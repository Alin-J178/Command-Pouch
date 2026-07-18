package com.kodari.commandpouch;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CommandPouchClient implements ClientModInitializer {
    public static final String MOD_ID = "commandpouch";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final KeyBinding OPEN_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.commandpouch.open",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.commandpouch.main"
    ));

    private static boolean waitingForRelease;
    private static boolean rawKeyWasDown;

    @Override
    public void onInitializeClient() {
        CommandPouchConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(CommandPouchClient::handleKeybind);
    }

    private static void handleKeybind(MinecraftClient client) {
        while (OPEN_KEY.wasPressed()) {
            if (client.currentScreen == null) {
                client.setScreen(new CommandPouchScreen());
                waitingForRelease = true;
                rawKeyWasDown = true;
            }
        }

        if (client.currentScreen instanceof CommandPouchScreen) {
            if (shouldCloseFromRawToggle()) {
                client.setScreen(null);
            }
        } else {
            waitingForRelease = false;
            rawKeyWasDown = false;
        }
    }

    private static boolean shouldCloseFromRawToggle() {
        boolean openKeyDown = OPEN_KEY.isPressed();
        if (waitingForRelease) {
            if (!openKeyDown) {
                waitingForRelease = false;
                rawKeyWasDown = false;
            }
            return false;
        }

        boolean newlyPressed = openKeyDown && !rawKeyWasDown;
        rawKeyWasDown = openKeyDown;
        return newlyPressed;
    }

    public static boolean matchesOpenKey(int keyCode, int scanCode, int modifiers) {
        return OPEN_KEY.matchesKey(keyCode, scanCode);
    }
}
