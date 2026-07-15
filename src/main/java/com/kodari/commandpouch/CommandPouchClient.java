package com.kodari.commandpouch;

import java.lang.reflect.Method;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.class_2960;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_304.class_11900;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CommandPouchClient implements ClientModInitializer {
   public static final String MOD_ID = "commandpouch";
   public static final Logger LOGGER = LoggerFactory.getLogger("commandpouch");
   private static final class_304.class_11900 CATEGORY = class_11900.method_74698(class_2960.method_60655("commandpouch", "main"));
   private static final class_304 OPEN_KEY;
   private static boolean waitingForRelease;
   private static boolean rawKeyWasDown;

   public void onInitializeClient() {
      CommandPouchConfig.load();
      ClientTickEvents.END_CLIENT_TICK.register(CommandPouchClient::handleKeybind);
   }

   private static void handleKeybind(class_310 var0) {
      while(OPEN_KEY.method_1436()) {
         if (var0.field_1755 == null) {
            var0.method_1507(new CommandPouchScreen());
            waitingForRelease = true;
            rawKeyWasDown = true;
         }
      }

      if (var0.field_1755 instanceof CommandPouchScreen) {
         if (shouldCloseFromRawToggle()) {
            var0.method_1507((class_437)null);
         }
      } else {
         waitingForRelease = false;
         rawKeyWasDown = false;
      }

   }

   private static boolean shouldCloseFromRawToggle() {
      boolean var0 = isRawOpenKeyDown();
      if (waitingForRelease) {
         if (!var0) {
            waitingForRelease = false;
            rawKeyWasDown = false;
         }

         return false;
      } else {
         boolean var1 = var0 && !rawKeyWasDown;
         rawKeyWasDown = var0;
         return var1;
      }
   }

   private static boolean isRawOpenKeyDown() {
      try {
         Method var0 = OPEN_KEY.getClass().getMethod("method_1434");
         Object var1 = var0.invoke(OPEN_KEY);
         if (Boolean.TRUE.equals(var1)) {
            return true;
         }
      } catch (Throwable var6) {
      }

      try {
         Object var8 = Class.forName("net.minecraft.class_310").getMethod("method_1551").invoke((Object)null);
         Object var9 = var8.getClass().getMethod("method_22683").invoke(var8);
         long var2 = ((Number)var9.getClass().getMethod("method_4490").invoke(var9)).longValue();
         Class var4 = Class.forName("org.lwjgl.glfw.GLFW");
         int var5 = ((Number)var4.getMethod("glfwGetKey", Long.TYPE, Integer.TYPE).invoke((Object)null, var2, 82)).intValue();
         return var5 == 1 || var5 == 2;
      } catch (Throwable var7) {
         return false;
      }
   }

   public static boolean matchesOpenKey(int var0, int var1, int var2) {
      if (var0 == 82) {
         return true;
      } else {
         try {
            Class var3 = Class.forName("net.minecraft.class_11908");
            Object var4 = var3.getConstructor(Integer.TYPE, Integer.TYPE, Integer.TYPE).newInstance(var0, var1, var2);
            Object var5 = OPEN_KEY.getClass().getMethod("method_1417", var3).invoke(OPEN_KEY, var4);
            return Boolean.TRUE.equals(var5);
         } catch (Throwable var6) {
            return false;
         }
      }
   }

   static {
      OPEN_KEY = KeyBindingHelper.registerKeyBinding(new class_304("key.commandpouch.open", 82, CATEGORY));
      waitingForRelease = false;
      rawKeyWasDown = false;
   }
}
