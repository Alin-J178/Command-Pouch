package com.kodari.commandpouch;

import java.lang.reflect.Method;
import java.util.ArrayList;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class CommandPouchQuickAddScreen extends Screen {
   private static final int PANEL_WIDTH = 430;
   private static final int PANEL_HEIGHT = 210;
   private final Screen parent;
   private int categoryIndex;
   private TextFieldWidget categoryField;
   private TextFieldWidget labelField;
   private TextFieldWidget commandField;

   public CommandPouchQuickAddScreen(Screen var1, int var2) {
      super(Text.literal("Add Command"));
      this.parent = var1;
      int var3 = CommandPouchConfig.get().categories.size();
      if (var3 <= 0) {
         this.categoryIndex = 0;
      } else {
         this.categoryIndex = Math.max(0, Math.min(var2, var3 - 1));
      }

   }

   @Override
   protected void init() {
      this.clearChildren();
      int var1 = this.getPanelLeft();
      int var2 = this.getPanelTop();
      int var3 = var1 + 60;
      short var4 = 260;
      this.categoryField = new TextFieldWidget(this.textRenderer, var3, var2 + 48, var4, 18, Text.literal("Category"));
      this.categoryField.setMaxLength(80);
      this.categoryField.setText(this.getCurrentCategoryName());
      this.labelField = new TextFieldWidget(this.textRenderer, var3, var2 + 78, var4, 18, Text.literal("Button Label"));
      this.labelField.setMaxLength(80);
      this.labelField.setText("New Command");
      this.commandField = new TextFieldWidget(this.textRenderer, var3, var2 + 108, var4, 18, Text.literal("Command"));
      this.commandField.setMaxLength(256);
      this.commandField.setText("/say Hello");
      this.addDrawableChild(this.categoryField);
      this.addDrawableChild(this.labelField);
      this.addDrawableChild(this.commandField);
      int var5 = var2 + 138;
      this.addDrawableChild(ButtonWidget.builder(Text.literal("< Category"), (var1x) -> this.previousCategory()).dimensions(var3, var5, 95, 20).build());
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Category >"), (var1x) -> this.nextCategory()).dimensions(var3 + var4 - 95, var5, 95, 20).build());
      int var6 = var2 + 190 - 30;
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), (var1x) -> this.client.setScreen(this.parent)).dimensions(var1 + 380 - 192, var6, 82, 20).build());
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Save"), (var1x) -> this.saveCommand()).dimensions(var1 + 380 - 102, var6, 82, 20).build());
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
         this.init();
      }
   }

   private void nextCategory() {
      int var1 = CommandPouchConfig.get().categories.size();
      if (var1 > 0) {
         this.categoryIndex = (this.categoryIndex + 1) % var1;
         this.init();
      }
   }

   private void saveCommand() {
      String var1 = clean(this.categoryField.getText());
      String var2 = clean(this.labelField.getText());
      String var3 = clean(this.commandField.getText());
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
            var5.commands = new ArrayList<>();
         }

         var5.commands.add(new CommandPouchConfig.CommandButton(var2, var3));
         saveConfigReflectively();
         this.client.setScreen(new CommandPouchScreen());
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
      return (this.width - 380) / 2;
   }

   private int getPanelTop() {
      return (this.height - 190) / 2;
   }

   @Override
   public void render(DrawContext var1, int var2, int var3, float var4) {
      this.renderBackground(var1, var2, var3, var4);
      int var5 = this.getPanelLeft();
      int var6 = this.getPanelTop();
      var1.fill(var5 - 2, var6 - 2, var5 + 380 + 2, var6 + 190 + 2, -10331307);
      var1.fill(var5, var6, var5 + 380, var6 + 190, -3750202);
      var1.fill(var5 + 4, var6 + 4, var5 + 380 - 4, var6 + 190 - 4, -13158601);

      for (var child : this.children()) {
         if (child instanceof Drawable drawable) {
            drawable.render(var1, var2, var3, var4);
         }
      }

      var1.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Add Command"), this.width / 2, var6 + 14, 16777215);
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Category"), var5 + 22, var6 + 53, 16777215);
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Label"), var5 + 22, var6 + 83, 16777215);
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Command"), var5 + 22, var6 + 113, 16777215);
      var1.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Type a new category name to create one"), this.width / 2, var6 + 164, 11184810);
   }

   @Override
   public boolean shouldPause() {
      return false;
   }
}
