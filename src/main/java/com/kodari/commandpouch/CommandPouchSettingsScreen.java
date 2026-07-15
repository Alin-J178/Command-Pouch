package com.kodari.commandpouch;

import java.lang.reflect.Field;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_357;
import net.minecraft.class_4185;
import net.minecraft.class_437;

public final class CommandPouchSettingsScreen extends class_437 {
   private static final int PANEL_WIDTH = 440;
   private static final int PANEL_HEIGHT = 300;
   private final class_437 parent;
   private int panelWidth;
   private int panelHeight;
   private int buttonWidth;
   private int buttonHeight;
   private int spacing;
   private int buttonsPerRow;

   public CommandPouchSettingsScreen(class_437 var1) {
      super(class_2561.method_43470("Command Pouch Settings"));
      this.parent = var1;
      this.loadValues();
   }

   private void loadValues() {
      CommandPouchConfig.UiSettings var1 = CommandPouchConfig.get().ui;
      this.panelWidth = var1.panelWidth;
      this.panelHeight = var1.panelHeight;
      this.buttonWidth = var1.buttonWidth;
      this.buttonHeight = var1.buttonHeight;
      this.spacing = var1.spacing;
      this.buttonsPerRow = var1.buttonsPerRow;
   }

   protected void method_25426() {
      this.method_37067();
      int var1 = this.getPanelLeft();
      int var2 = this.getPanelTop();
      int var3 = var2 + 44;
      byte var4 = 30;
      int var5 = var1 + 90;
      short var6 = 220;
      this.addIntegerSlider("Panel Width", var3, 180, 800, () -> this.panelWidth, (var1x) -> this.panelWidth = var1x, var5, var6);
      this.addIntegerSlider("Panel Height", var3 + var4, 140, 600, () -> this.panelHeight, (var1x) -> this.panelHeight = var1x, var5, var6);
      this.addIntegerSlider("Button Width", var3 + var4 * 2, 20, 400, () -> this.buttonWidth, (var1x) -> this.buttonWidth = var1x, var5, var6);
      this.addIntegerSlider("Button Height", var3 + var4 * 3, 12, 40, () -> this.buttonHeight, (var1x) -> this.buttonHeight = var1x, var5, var6);
      this.addIntegerSlider("Spacing", var3 + var4 * 4, 1, 30, () -> this.spacing, (var1x) -> this.spacing = var1x, var5, var6);
      this.addIntegerSlider("Buttons Per Row", var3 + var4 * 5, 1, 8, () -> this.buttonsPerRow, (var1x) -> this.buttonsPerRow = var1x, var5, var6);
      int var7 = var2 + 270 - 30;
      this.method_37063(class_4185.method_46430(class_2561.method_43470("Reset"), (var1x) -> {
         CommandPouchConfig.UiSettings var2 = CommandPouchConfig.defaultUiSettings();
         this.panelWidth = var2.panelWidth;
         this.panelHeight = var2.panelHeight;
         this.buttonWidth = var2.buttonWidth;
         this.buttonHeight = var2.buttonHeight;
         this.spacing = var2.spacing;
         this.buttonsPerRow = var2.buttonsPerRow;
         this.method_25426();
      }).method_46434(var1 + 12, var7, 95, 20).method_46431());
      this.method_37063(class_4185.method_46430(class_2561.method_43470("Cancel"), (var1x) -> this.field_22787.method_1507(this.parent)).method_46434(var1 + 215, var7, 82, 20).method_46431());
      this.method_37063(class_4185.method_46430(class_2561.method_43470("Save"), (var1x) -> this.saveAndClose()).method_46434(var1 + 305, var7, 82, 20).method_46431());
   }

   private void addIntegerSlider(String var1, int var2, int var3, int var4, IntSupplier var5, IntConsumer var6, int var7, int var8) {
      this.method_37063(new IntegerSliderWidget(var7, var2, var8, 20, var1, var3, var4, var5.getAsInt(), var6));
   }

   private void saveAndClose() {
      CommandPouchConfig.UiSettings var1 = new CommandPouchConfig.UiSettings();
      var1.panelWidth = this.panelWidth;
      var1.panelHeight = this.panelHeight;
      var1.buttonWidth = this.buttonWidth;
      var1.buttonHeight = this.buttonHeight;
      var1.spacing = this.spacing;
      var1.buttonsPerRow = this.buttonsPerRow;
      CommandPouchConfig.saveUiSettings(var1);
      this.field_22787.method_1507(this.parent);
   }

   private int getPanelLeft() {
      return (this.field_22789 - 400) / 2;
   }

   private int getPanelTop() {
      return (this.field_22790 - 270) / 2;
   }

   public void method_25394(class_332 var1, int var2, int var3, float var4) {
      int var5 = this.getPanelLeft();
      int var6 = this.getPanelTop();
      var1.method_25294(var5 - 2, var6 - 2, var5 + 400 + 2, var6 + 270 + 2, -10331307);
      var1.method_25294(var5, var6, var5 + 400, var6 + 270, -3750202);
      var1.method_25294(var5 + 4, var6 + 4, var5 + 400 - 4, var6 + 270 - 4, -13158601);
      var1.method_27534(this.field_22793, class_2561.method_43470("Command Pouch Settings"), this.field_22789 / 2, var6 + 12, 16777215);
      int var7 = var5 + 16;
      var1.method_27535(this.field_22793, class_2561.method_43470("Panel Width"), var7, var6 + 50, 16777215);
      var1.method_27535(this.field_22793, class_2561.method_43470("Panel Height"), var7, var6 + 80, 16777215);
      var1.method_27535(this.field_22793, class_2561.method_43470("Button Width"), var7, var6 + 110, 16777215);
      var1.method_27535(this.field_22793, class_2561.method_43470("Button Height"), var7, var6 + 140, 16777215);
      var1.method_27535(this.field_22793, class_2561.method_43470("Spacing"), var7, var6 + 170, 16777215);
      var1.method_27535(this.field_22793, class_2561.method_43470("Buttons Per Row"), var7, var6 + 200, 16777215);
      super.method_25394(var1, var2, var3, var4);
   }

   public boolean method_25421() {
      return false;
   }

   private static final class IntegerSliderWidget extends class_357 {
      private final String label;
      private final int minimum;
      private final int maximum;
      private final IntConsumer setter;

      private IntegerSliderWidget(int var1, int var2, int var3, int var4, String var5, int var6, int var7, int var8, IntConsumer var9) {
         super(var1, var2, var3, var4, class_2561.method_43470(var5), (double)(Math.max(var6, Math.min(var7, var8)) - var6) / (double)(var7 - var6));
         this.label = var5;
         this.minimum = var6;
         this.maximum = var7;
         this.setter = var9;
         this.method_25346();
      }

      protected void method_25346() {
         String var10001 = this.label;
         this.method_25355(class_2561.method_43470(var10001 + ": " + this.getIntegerValue()));
      }

      protected void method_25344() {
         this.setter.accept(this.getIntegerValue());
      }

      private int getIntegerValue() {
         return this.minimum + (int)Math.round(this.getSliderValue() * (double)(this.maximum - this.minimum));
      }

      private double getSliderValue() {
         for(Class var1 = this.getClass(); var1 != null; var1 = var1.getSuperclass()) {
            try {
               Field[] var2 = var1.getDeclaredFields();

               for(Field var6 : var2) {
                  if (var6.getType() == Double.TYPE) {
                     var6.setAccessible(true);
                     return var6.getDouble(this);
                  }
               }
            } catch (Throwable var7) {
            }
         }

         return (double)0.0F;
      }
   }
}
