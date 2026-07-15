package com.kodari.commandpouch;

import java.lang.reflect.Method;
import java.util.ArrayList;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_437;

public final class CommandPouchQuickAddScreen extends class_437 {
   private static final int PANEL_WIDTH = 430;
   private static final int PANEL_HEIGHT = 210;
   private final class_437 parent;
   private int categoryIndex;
   private class_342 categoryField;
   private class_342 labelField;
   private class_342 commandField;

   public CommandPouchQuickAddScreen(class_437 var1, int var2) {
      super(class_2561.method_43470("Add Command"));
      this.parent = var1;
      int var3 = CommandPouchConfig.get().categories.size();
      if (var3 <= 0) {
         this.categoryIndex = 0;
      } else {
         this.categoryIndex = Math.max(0, Math.min(var2, var3 - 1));
      }

   }

   protected void method_25426() {
      this.method_37067();
      int var1 = this.getPanelLeft();
      int var2 = this.getPanelTop();
      int var3 = var1 + 60;
      short var4 = 260;
      this.categoryField = new class_342(this.field_22793, var3, var2 + 48, var4, 18, class_2561.method_43470("Category"));
      this.categoryField.method_1880(80);
      this.categoryField.method_1852(this.getCurrentCategoryName());
      this.labelField = new class_342(this.field_22793, var3, var2 + 78, var4, 18, class_2561.method_43470("Button Label"));
      this.labelField.method_1880(80);
      this.labelField.method_1852("New Command");
      this.commandField = new class_342(this.field_22793, var3, var2 + 108, var4, 18, class_2561.method_43470("Command"));
      this.commandField.method_1880(256);
      this.commandField.method_1852("/say Hello");
      this.method_37063(this.categoryField);
      this.method_37063(this.labelField);
      this.method_37063(this.commandField);
      int var5 = var2 + 138;
      this.method_37063(class_4185.method_46430(class_2561.method_43470("< Category"), (var1x) -> this.previousCategory()).method_46434(var3, var5, 95, 20).method_46431());
      this.method_37063(class_4185.method_46430(class_2561.method_43470("Category >"), (var1x) -> this.nextCategory()).method_46434(var3 + var4 - 95, var5, 95, 20).method_46431());
      int var6 = var2 + 190 - 30;
      this.method_37063(class_4185.method_46430(class_2561.method_43470("Cancel"), (var1x) -> this.field_22787.method_1507(this.parent)).method_46434(var1 + 380 - 192, var6, 82, 20).method_46431());
      this.method_37063(class_4185.method_46430(class_2561.method_43470("Save"), (var1x) -> this.saveCommand()).method_46434(var1 + 380 - 102, var6, 82, 20).method_46431());
   }

   private String getCurrentCategoryName() {
      if (CommandPouchConfig.get().categories.isEmpty()) {
         return "Custom";
      } else {
         if (this.categoryIndex < 0 || this.categoryIndex >= CommandPouchConfig.get().categories.size()) {
            this.categoryIndex = 0;
         }

         String var1 = ((CommandPouchConfig.Category)CommandPouchConfig.get().categories.get(this.categoryIndex)).name;
         return var1 == null ? "Custom" : var1;
      }
   }

   private void previousCategory() {
      int var1 = CommandPouchConfig.get().categories.size();
      if (var1 > 0) {
         this.categoryIndex = (this.categoryIndex - 1 + var1) % var1;
         this.method_25426();
      }
   }

   private void nextCategory() {
      int var1 = CommandPouchConfig.get().categories.size();
      if (var1 > 0) {
         this.categoryIndex = (this.categoryIndex + 1) % var1;
         this.method_25426();
      }
   }

   private void saveCommand() {
      String var1 = clean(this.categoryField.method_1882());
      String var2 = clean(this.labelField.method_1882());
      String var3 = clean(this.commandField.method_1882());
      if (var1.isEmpty()) {
         var1 = "Custom";
      }

      if (var2.isEmpty()) {
         var2 = "New Command";
      }

      if (!var3.isEmpty()) {
         CommandPouchConfig.Config var4 = CommandPouchConfig.get();
         CommandPouchConfig.Category var5 = null;

         for(CommandPouchConfig.Category var7 : var4.categories) {
            if (var7 != null && var7.name != null && var7.name.equalsIgnoreCase(var1)) {
               var5 = var7;
               break;
            }
         }

         if (var5 == null) {
            var5 = new CommandPouchConfig.Category(var1);
            var4.categories.add(var5);
         }

         if (var5.commands == null) {
            var5.commands = new ArrayList();
         }

         var5.commands.add(new CommandPouchConfig.CommandButton(var2, var3));
         saveConfigReflectively();
         this.field_22787.method_1507(new CommandPouchScreen());
      }
   }

   private static String clean(String var0) {
      return var0 == null ? "" : var0.trim();
   }

   private static void saveConfigReflectively() {
      try {
         Method var0 = CommandPouchConfig.class.getDeclaredMethod("save");
         var0.setAccessible(true);
         var0.invoke((Object)null);
      } catch (Throwable var1) {
      }

   }

   private int getPanelLeft() {
      return (this.field_22789 - 380) / 2;
   }

   private int getPanelTop() {
      return (this.field_22790 - 190) / 2;
   }

   public void method_25394(class_332 var1, int var2, int var3, float var4) {
      int var5 = this.getPanelLeft();
      int var6 = this.getPanelTop();
      var1.method_25294(var5 - 2, var6 - 2, var5 + 380 + 2, var6 + 190 + 2, -10331307);
      var1.method_25294(var5, var6, var5 + 380, var6 + 190, -3750202);
      var1.method_25294(var5 + 4, var6 + 4, var5 + 380 - 4, var6 + 190 - 4, -13158601);
      var1.method_27534(this.field_22793, class_2561.method_43470("Add Command"), this.field_22789 / 2, var6 + 14, 16777215);
      var1.method_27535(this.field_22793, class_2561.method_43470("Category"), var5 + 22, var6 + 53, 16777215);
      var1.method_27535(this.field_22793, class_2561.method_43470("Label"), var5 + 22, var6 + 83, 16777215);
      var1.method_27535(this.field_22793, class_2561.method_43470("Command"), var5 + 22, var6 + 113, 16777215);
      var1.method_27534(this.field_22793, class_2561.method_43470("Type a new category name to create one"), this.field_22789 / 2, var6 + 164, 11184810);
      super.method_25394(var1, var2, var3, var4);
   }

   public boolean method_25421() {
      return false;
   }
}
