package com.kodari.commandpouch;

import java.lang.reflect.Field;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

/** Settings for the radial Command Pouch interface. */
public final class CommandPouchSettingsScreen extends Screen {
   private static final int PANEL_WIDTH = 330;
   private static final int PANEL_HEIGHT = 180;
   private static final int MIN_MENU_SCALE = 60;
   private static final int MAX_MENU_SCALE = 150;

   private final Screen parent;
   private int menuScale;
   private InputUtil.Key openKey;
   private ButtonWidget keybindButton;
   private boolean waitingForKey;

   public CommandPouchSettingsScreen(Screen parent) {
      super(Text.literal("Command Pouch Settings"));
      this.parent = parent;
      this.menuScale = CommandPouchConfig.get().ui.menuScale;
      this.openKey = CommandPouchClient.getOpenKey();
   }

   @Override
   protected void init() {
      clearChildren();
      int left = getPanelLeft();
      int top = getPanelTop();

      addDrawableChild(new IntegerSliderWidget(
         left + 24,
         top + 52,
         PANEL_WIDTH - 48,
         20,
         "Menu Size",
         MIN_MENU_SCALE,
         MAX_MENU_SCALE,
         this.menuScale,
         value -> this.menuScale = value
      ));

      this.keybindButton = addDrawableChild(ButtonWidget.builder(
         keybindMessage(),
         button -> {
            this.waitingForKey = true;
            updateKeybindButton();
         }
      ).dimensions(left + 24, top + 82, PANEL_WIDTH - 48, 20).build());

      int buttonY = top + PANEL_HEIGHT - 34;
      addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), button -> {
         this.menuScale = CommandPouchConfig.defaultUiSettings().menuScale;
         this.openKey = CommandPouchClient.getDefaultOpenKey();
         this.waitingForKey = false;
         init();
      }).dimensions(left + 16, buttonY, 82, 20).build());

      addDrawableChild(ButtonWidget.builder(
         Text.literal("Cancel"),
         button -> this.client.setScreen(this.parent)
      ).dimensions(left + PANEL_WIDTH - 188, buttonY, 82, 20).build());

      addDrawableChild(ButtonWidget.builder(
         Text.literal("Save"),
         button -> saveAndClose()
      ).dimensions(left + PANEL_WIDTH - 98, buttonY, 82, 20).build());
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      if (this.waitingForKey) {
         if (input.key() == 256) {
            this.waitingForKey = false;
         } else {
            this.openKey = InputUtil.fromKeyCode(input);
            this.waitingForKey = false;
         }
         updateKeybindButton();
         return true;
      }
      return super.keyPressed(input);
   }

   private Text keybindMessage() {
      if (this.waitingForKey) {
         return Text.literal("Open Menu Key: Press a key...");
      }
      return Text.literal("Open Menu Key: ").append(this.openKey.getLocalizedText());
   }

   private void updateKeybindButton() {
      if (this.keybindButton != null) {
         this.keybindButton.setMessage(keybindMessage());
      }
   }

   private void saveAndClose() {
      CommandPouchConfig.UiSettings settings = new CommandPouchConfig.UiSettings();
      settings.menuScale = this.menuScale;
      CommandPouchConfig.saveUiSettings(settings);

      CommandPouchClient.setOpenKey(this.openKey);
      this.client.options.write();
      this.client.setScreen(this.parent);
   }

   private int getPanelLeft() {
      return (this.width - PANEL_WIDTH) / 2;
   }

   private int getPanelTop() {
      return (this.height - PANEL_HEIGHT) / 2;
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      int left = getPanelLeft();
      int top = getPanelTop();
      context.fill(left - 2, top - 2, left + PANEL_WIDTH + 2, top + PANEL_HEIGHT + 2, 0xFF62666E);
      context.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF0F1115);
      context.fill(left + 4, top + 4, left + PANEL_WIDTH - 4, top + PANEL_HEIGHT - 4, 0xFF1B1E23);
      context.drawCenteredTextWithShadow(
         this.textRenderer,
         Text.literal("Command Pouch Settings"),
         this.width / 2,
         top + 14,
         0xFFFFFFFF
      );
      context.drawCenteredTextWithShadow(
         this.textRenderer,
         Text.literal("Resize the radial menu and choose its shortcut"),
         this.width / 2,
         top + 31,
         0xFF9FA5AD
      );
      super.render(context, mouseX, mouseY, delta);
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   private static final class IntegerSliderWidget extends SliderWidget {
      private final String label;
      private final int minimum;
      private final int maximum;
      private final IntConsumer setter;

      private IntegerSliderWidget(
         int x,
         int y,
         int width,
         int height,
         String label,
         int minimum,
         int maximum,
         int value,
         IntConsumer setter
      ) {
         super(
            x,
            y,
            width,
            height,
            Text.literal(label),
            (double)(Math.max(minimum, Math.min(maximum, value)) - minimum)
               / (double)(maximum - minimum)
         );
         this.label = label;
         this.minimum = minimum;
         this.maximum = maximum;
         this.setter = setter;
         updateMessage();
      }

      @Override
      protected void updateMessage() {
         setMessage(Text.literal(this.label + ": " + getIntegerValue() + "%"));
      }

      @Override
      protected void applyValue() {
         this.setter.accept(getIntegerValue());
      }

      private int getIntegerValue() {
         int raw = this.minimum
            + (int)Math.round(getSliderValue() * (double)(this.maximum - this.minimum));
         return Math.max(
            this.minimum,
            Math.min(this.maximum, Math.round(raw / 5.0f) * 5)
         );
      }

      private double getSliderValue() {
         for (Class<?> type = this.getClass(); type != null; type = type.getSuperclass()) {
            try {
               for (Field field : type.getDeclaredFields()) {
                  if (field.getType() == Double.TYPE) {
                     field.setAccessible(true);
                     return field.getDouble(this);
                  }
               }
            } catch (Throwable ignored) {
            }
         }
         return 0.0;
      }
   }
}
