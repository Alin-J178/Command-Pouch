package com.kodari.commandpouch;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CommandPouchClient implements ClientModInitializer {
   public static final String MOD_ID = "commandpouch";
   public static final Logger LOGGER = LoggerFactory.getLogger("commandpouch");
   private static final KeyBinding.Category CATEGORY =
      KeyBinding.Category.create(Identifier.of("commandpouch", "main"));
   private static final KeyBinding OPEN_KEY;
   private static boolean waitingForRelease;
   private static boolean rawKeyWasDown;

   @Override
   public void onInitializeClient() {
      CommandPouchConfig.load();
      ClientTickEvents.END_CLIENT_TICK.register(CommandPouchClient::handleKeybind);
   }

   private static void handleKeybind(MinecraftClient client) {
      CommandPouchTemplateSuggestions.refreshCache(client);
      CommandPouchTemplateValueSuggestions.refreshCache(client);

      while (OPEN_KEY.wasPressed()) {
         if (client.currentScreen == null) {
            client.setScreen(new CommandPouchScreen());
            waitingForRelease = true;
            rawKeyWasDown = true;
         }
      }

      if (client.currentScreen instanceof CommandPouchScreen screen) {
         if (screen.isEditingTemplate()) {
            // The open-menu key is ordinary text while a template value is being edited.
            // Track its physical state without treating it as a close toggle.
            boolean rawDown = isRawOpenKeyDown();
            waitingForRelease = rawDown;
            rawKeyWasDown = rawDown;
         } else if (shouldCloseFromRawToggle()) {
            client.setScreen((Screen)null);
         }
      } else {
         waitingForRelease = false;
         rawKeyWasDown = false;
      }
   }

   private static boolean shouldCloseFromRawToggle() {
      boolean rawDown = isRawOpenKeyDown();
      if (waitingForRelease) {
         if (!rawDown) {
            waitingForRelease = false;
            rawKeyWasDown = false;
         }
         return false;
      }

      boolean pressedThisTick = rawDown && !rawKeyWasDown;
      rawKeyWasDown = rawDown;
      return pressedThisTick;
   }

   private static boolean isRawOpenKeyDown() {
      if (OPEN_KEY.isPressed()) {
         return true;
      }

      try {
         int code = getOpenKey().getCode();
         if (code < 0) {
            return false;
         }
         long window = MinecraftClient.getInstance().getWindow().getHandle();
         int state = GLFW.glfwGetKey(window, code);
         return state == GLFW.GLFW_PRESS || state == GLFW.GLFW_REPEAT;
      } catch (Throwable ignored) {
         return false;
      }
   }

   public static boolean matchesOpenKey(int keyCode, int scanCode, int modifiers) {
      return OPEN_KEY.matchesKey(new KeyInput(keyCode, scanCode, modifiers));
   }

   public static InputUtil.Key getOpenKey() {
      return InputUtil.fromTranslationKey(OPEN_KEY.getBoundKeyTranslationKey());
   }

   public static InputUtil.Key getDefaultOpenKey() {
      return OPEN_KEY.getDefaultKey();
   }

   public static void setOpenKey(InputUtil.Key key) {
      OPEN_KEY.setBoundKey(key);
      KeyBinding.updateKeysByCode();
      waitingForRelease = false;
      rawKeyWasDown = false;
   }

   static {
      OPEN_KEY = KeyBindingHelper.registerKeyBinding(
         new KeyBinding("key.commandpouch.open", GLFW.GLFW_KEY_R, CATEGORY)
      );
      waitingForRelease = false;
      rawKeyWasDown = false;
   }
}
