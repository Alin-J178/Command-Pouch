package com.kodari.commandpouch;

import java.util.List;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class CommandPouchScreen extends Screen {
   private int selectedCategory;
   private double commandScroll;
   private double categoryScroll;

   public CommandPouchScreen() {
      super(Text.literal(CommandPouchConfig.get().title));
   }

   @Override
   protected void init() {
      this.clearChildren();
      CommandPouchConfig.Config var1 = CommandPouchConfig.get();
      List<CommandPouchConfig.Category> var2 = var1.categories;
      CommandPouchConfig.UiSettings var3 = var1.ui;
      if (this.selectedCategory >= var2.size()) {
         this.selectedCategory = Math.max(0, var2.size() - 1);
      }

      this.categoryScroll = Math.min(this.categoryScroll, this.getMaxCategoryScroll());
      this.commandScroll = Math.min(this.commandScroll, this.getMaxCommandScroll());
      int var4 = this.getPanelLeft();
      int var5 = this.getPanelTop();
      int var6 = this.getContentTop();
      int var7 = this.getContentBottom();
      int var8 = this.getCategoryButtonWidth();

      for(int var9 = 0; var9 < var2.size(); ++var9) {
         int var10 = (int)((double)(var6 + var9 * (var3.buttonHeight + var3.spacing)) - this.categoryScroll);
         if (var10 >= var6 && var10 + var3.buttonHeight <= var7) {
            CommandPouchConfig.Category var11 = var2.get(var9);
            int categoryIndex = var9;
            ButtonWidget var13 = ButtonWidget.builder(Text.literal(var11.name), (var2x) -> {
               this.selectedCategory = categoryIndex;
               this.commandScroll = (double)0.0F;
               this.init();
            }).dimensions(this.getCategoryButtonLeft(), var10, var8, var3.buttonHeight).build();
            var13.active = var9 != this.selectedCategory;
            this.addDrawableChild(var13);
         }
      }

      if (!var2.isEmpty()) {
         List<CommandPouchConfig.CommandButton> var19 = var2.get(this.selectedCategory).commands;
         int var21 = this.getCommandButtonWidth();
         int var23 = this.getCommandColumnCount();
         int var12 = var3.buttonHeight + var3.spacing;

         for(int var26 = 0; var26 < var19.size(); ++var26) {
            int var14 = var26 / var23;
            int var15 = var26 % var23;
            int var16 = this.getContentLeft() + var15 * (var21 + var3.spacing);
            int var17 = (int)((double)(this.getContentTop() + var14 * var12) - this.commandScroll);
            if (var17 >= this.getContentTop() && var17 + var3.buttonHeight <= this.getContentBottom()) {
               CommandPouchConfig.CommandButton var18 = var19.get(var26);
               this.addDrawableChild(ButtonWidget.builder(Text.literal(var18.label), (var2x) -> this.executeCommand(var18.command)).dimensions(var16, var17, var21, var3.buttonHeight).build());
            }
         }
      }

      int var20 = var5 + this.getPanelHeight() - 8 - var3.buttonHeight;
      int var22 = Math.max(1, this.getPanelWidth() - 24 - var3.spacing * 2);
      int var24 = Math.max(50, Math.min(var3.buttonWidth, var22 / 3));
      int var25 = var3.buttonHeight;
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Delete"), (var1x) -> MinecraftClient.getInstance().setScreen(new CommandPouchDeleteScreen(this))).dimensions(var4 + 8, var5 + 8, var24, var25).build());
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), (var1x) -> MinecraftClient.getInstance().setScreen(new CommandPouchSettingsScreen(this))).dimensions(var4 + 8, var20, var24, var25).build());
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Add Cmd"), (var1x) -> MinecraftClient.getInstance().setScreen(new CommandPouchQuickAddScreen(this, this.selectedCategory))).dimensions(var4 + 8 + var24 + var3.spacing, var20, var24, var25).build());
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), (var1x) -> this.close()).dimensions(var4 + this.getPanelWidth() - 8 - var24, var20, var24, var25).build());
   }

   private void executeCommand(String var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
      if (var2.player != null) {
         String var3 = var1.trim();
         if (var3.startsWith("/")) {
            var3 = var3.substring(1);
         }

         if (!var3.isEmpty()) {
            var2.player.networkHandler.sendChatCommand(var3);
         }
      }

      this.close();
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (CommandPouchClient.matchesOpenKey(keyCode, scanCode, modifiers)) {
         this.close();
         return true;
      }
      return super.keyPressed(keyCode, scanCode, modifiers);
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      if (!(var1 < (double)this.getPanelLeft()) && !(var1 > (double)(this.getPanelLeft() + this.getPanelWidth())) && !(var3 < (double)this.getContentTop()) && !(var3 > (double)this.getContentBottom())) {
         if (var1 < (double)this.getContentLeft()) {
            this.categoryScroll = this.clampScroll(this.categoryScroll - var7 * this.getScrollStep(), this.getMaxCategoryScroll());
         } else {
            this.commandScroll = this.clampScroll(this.commandScroll - var7 * this.getScrollStep(), this.getMaxCommandScroll());
         }

         this.init();
         return true;
      } else {
         return super.mouseScrolled(var1, var3, var5, var7);
      }
   }

   private double getScrollStep() {
      CommandPouchConfig.UiSettings var1 = CommandPouchConfig.get().ui;
      return (double)(var1.buttonHeight + var1.spacing);
   }

   private double clampScroll(double var1, double var3) {
      return Math.max((double)0.0F, Math.min(var3, var1));
   }

   private double getMaxCategoryScroll() {
      CommandPouchConfig.Config var1 = CommandPouchConfig.get();
      int var2 = var1.categories.size() * (var1.ui.buttonHeight + var1.ui.spacing);
      int var3 = this.getContentBottom() - this.getContentTop();
      return (double)Math.max(0, var2 - var3);
   }

   private double getMaxCommandScroll() {
      CommandPouchConfig.Config var1 = CommandPouchConfig.get();
      if (!var1.categories.isEmpty() && !var1.categories.get(this.selectedCategory).commands.isEmpty()) {
         int var2 = this.getCommandColumnCount();
         int var3 = (var1.categories.get(this.selectedCategory).commands.size() + var2 - 1) / var2;
         int var4 = var3 * (var1.ui.buttonHeight + var1.ui.spacing) - var1.ui.spacing;
         int var5 = this.getContentBottom() - this.getContentTop();
         return (double)Math.max(0, var4 - var5);
      } else {
         return (double)0.0F;
      }
   }

   private int getPanelWidth() {
      return Math.min(CommandPouchConfig.get().ui.panelWidth, Math.max(1, this.width - 20));
   }

   private int getPanelHeight() {
      return Math.min(CommandPouchConfig.get().ui.panelHeight, Math.max(1, this.height - 20));
   }

   private int getPanelLeft() {
      return (this.width - this.getPanelWidth()) / 2;
   }

   private int getPanelTop() {
      return (this.height - this.getPanelHeight()) / 2;
   }

   private int getCategoryWidth() {
      int preferredWidth = Math.min(120, Math.max(70, this.getPanelWidth() / 3));
      return Math.min(preferredWidth, Math.max(1, this.getPanelWidth() - 12));
   }

   private int getCategorySectionLeft() {
      return this.getPanelLeft() + 6;
   }

   private int getCategorySectionRight() {
      return this.getPanelLeft() + this.getCategoryWidth();
   }

   private int getCategoryButtonLeft() {
      return this.getCategorySectionLeft() + 2;
   }

   private int getCategoryButtonWidth() {
      return Math.max(1, this.getCategorySectionRight() - 4 - this.getCategoryButtonLeft());
   }

   private int getContentLeft() {
      return this.getCategorySectionRight() + 10;
   }

   private int getContentTop() {
      CommandPouchConfig.UiSettings var1 = CommandPouchConfig.get().ui;
      int belowDeleteButton = this.getPanelTop() + 8 + var1.buttonHeight + var1.spacing;
      return Math.min(belowDeleteButton, this.getContentBottom());
   }

   private int getContentBottom() {
      CommandPouchConfig.UiSettings var1 = CommandPouchConfig.get().ui;
      return this.getPanelTop() + this.getPanelHeight() - (var1.buttonHeight + 14);
   }

   private int getCommandButtonWidth() {
      CommandPouchConfig.UiSettings var1 = CommandPouchConfig.get().ui;
      return Math.min(var1.buttonWidth, Math.max(1, this.getCommandAreaWidth()));
   }

   private int getCommandColumnCount() {
      CommandPouchConfig.UiSettings var1 = CommandPouchConfig.get().ui;
      int var2 = this.getCommandButtonWidth();
      int var3 = this.getCommandAreaWidth();
      int var4 = (var3 + var1.spacing) / (var2 + var1.spacing);
      return Math.max(1, Math.min(var1.buttonsPerRow, var4));
   }

   private int getCommandAreaWidth() {
      return Math.max(1, this.getPanelWidth() - this.getCategoryWidth() - 28);
   }

   @Override
   public void render(DrawContext var1, int var2, int var3, float var4) {
      this.renderBackground(var1, var2, var3, var4);
      int var5 = this.getPanelLeft();
      int var6 = this.getPanelTop();
      int var7 = this.getPanelWidth();
      int var8 = this.getPanelHeight();
      var1.fill(var5 - 2, var6 - 2, var5 + var7 + 2, var6 + var8 + 2, -10331307);
      var1.fill(var5, var6, var5 + var7, var6 + var8, -3750202);
      var1.fill(var5 + 4, var6 + 4, var5 + var7 - 4, var6 + var8 - 4, -13158601);
      var1.fill(this.getCategorySectionLeft(), this.getContentTop() - 3, this.getCategorySectionRight(), this.getContentBottom() + 3, -14079703);
      var1.fill(this.getContentLeft() - 4, this.getContentTop() - 3, var5 + var7 - 8, this.getContentBottom() + 3, -14671840);

      for (var child : this.children()) {
         if (child instanceof Drawable drawable) {
            drawable.render(var1, var2, var3, var4);
         }
      }

      if (CommandPouchConfig.get().categories.isEmpty()) {
         var1.drawCenteredTextWithShadow(this.textRenderer, Text.literal("No categories configured"), this.getContentLeft() + this.getCommandAreaWidth() / 2, this.getContentTop() + 20, 11184810);
      } else if (CommandPouchConfig.get().categories.get(this.selectedCategory).commands.isEmpty()) {
         var1.drawCenteredTextWithShadow(this.textRenderer, Text.literal("No commands configured"), this.getContentLeft() + this.getCommandAreaWidth() / 2, this.getContentTop() + 20, 11184810);
      }

      this.drawScrollbar(var1, this.getContentLeft() - 8, this.getContentTop(), this.getContentBottom(), this.getMaxCategoryScroll(), this.categoryScroll);
      this.drawScrollbar(var1, var5 + var7 - 12, this.getContentTop(), this.getContentBottom(), this.getMaxCommandScroll(), this.commandScroll);
   }

   private void drawScrollbar(DrawContext var1, int var2, int var3, int var4, double var5, double var7) {
      if (!(var5 <= (double)0.0F)) {
         int var9 = var4 - var3;
         int var10 = Math.max(12, var9 * var9 / (var9 + (int)var5));
         int var11 = var9 - var10;
         int var12 = var3 + (int)((double)var11 * (var7 / var5));
         var1.fill(var2, var3, var2 + 4, var4, -15658735);
         var1.fill(var2, var12, var2 + 4, var12 + var10, -5592406);
      }
   }

   @Override
   public boolean shouldPause() {
      return false;
   }
}
