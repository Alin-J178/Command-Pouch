package com.kodari.commandpouch;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public final class CommandPouchSettingsScreen extends Screen {
   private static final int PREFERRED_PANEL_WIDTH = 300;
   private static final int PREFERRED_PANEL_HEIGHT = 180;
   private static final int OUTER_MARGIN = 20;
   private static final int INNER_MARGIN = 20;
   private static final int CONTROL_HEIGHT = 16;
   private static final int CONTROL_COUNT = 6;
   private static final int MAX_CONTROL_STEP = 24;
   private static final int MAX_SLIDER_WIDTH = 300;
   private static final int FOOTER_GAP = 8;
   private static final int FOOTER_VERTICAL_MARGIN = 6;
   private static final int FOOTER_VERTICAL_GAP = 4;
   private final Screen parent;
   private int panelWidth;
   private int panelHeight;
   private int buttonWidth;
   private int buttonHeight;
   private int spacing;
   private int buttonsPerRow;

   public CommandPouchSettingsScreen(Screen var1) {
      super(Text.literal("Command Pouch Settings"));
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

   @Override
   protected void init() {
      this.clearChildren();
      int var1 = this.getPanelLeft();
      int var2 = this.getSliderLeft();
      int var3 = this.getSliderWidth();
      this.addIntegerSlider("Panel Width", this.getControlTop(0), 180, 800, () -> this.panelWidth, (var1x) -> this.panelWidth = var1x, var2, var3);
      this.addIntegerSlider("Panel Height", this.getControlTop(1), 140, 600, () -> this.panelHeight, (var1x) -> this.panelHeight = var1x, var2, var3);
      this.addIntegerSlider("Button Width", this.getControlTop(2), 20, 400, () -> this.buttonWidth, (var1x) -> this.buttonWidth = var1x, var2, var3);
      this.addIntegerSlider("Button Height", this.getControlTop(3), 12, 40, () -> this.buttonHeight, (var1x) -> this.buttonHeight = var1x, var2, var3);
      this.addIntegerSlider("Spacing", this.getControlTop(4), 1, 30, () -> this.spacing, (var1x) -> this.spacing = var1x, var2, var3);
      this.addIntegerSlider("Buttons Per Row", this.getControlTop(5), 1, 8, () -> this.buttonsPerRow, (var1x) -> this.buttonsPerRow = var1x, var2, var3);
      int var7 = this.getFooterTop();
      int footerButtonWidth = this.getFooterButtonWidth();
      int panelRight = var1 + this.getPanelWidth();
      int horizontalMargin = this.getHorizontalMargin();
      int footerGap = this.getFooterGap();
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), (var1x) -> {
         CommandPouchConfig.UiSettings defaults = CommandPouchConfig.defaultUiSettings();
         this.panelWidth = defaults.panelWidth;
         this.panelHeight = defaults.panelHeight;
         this.buttonWidth = defaults.buttonWidth;
         this.buttonHeight = defaults.buttonHeight;
         this.spacing = defaults.spacing;
         this.buttonsPerRow = defaults.buttonsPerRow;
         this.init();
      }).dimensions(var1 + horizontalMargin, var7, this.getResetButtonWidth(), CONTROL_HEIGHT).build());
      int saveLeft = panelRight - horizontalMargin - footerButtonWidth;
      int cancelLeft = saveLeft - footerGap - footerButtonWidth;
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), (var1x) -> this.client.setScreen(this.parent)).dimensions(cancelLeft, var7, footerButtonWidth, CONTROL_HEIGHT).build());
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Save"), (var1x) -> this.saveAndClose()).dimensions(saveLeft, var7, footerButtonWidth, CONTROL_HEIGHT).build());
   }

   private void addIntegerSlider(String var1, int var2, int var3, int var4, IntSupplier var5, IntConsumer var6, int var7, int var8) {
      this.addDrawableChild(new IntegerSliderWidget(var7, var2, var8, CONTROL_HEIGHT, var1, var3, var4, var5.getAsInt(), var6));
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
      this.client.setScreen(this.parent);
   }

   private int getPanelWidth() {
      return Math.max(1, Math.min(PREFERRED_PANEL_WIDTH, this.width - OUTER_MARGIN * 2));
   }

   private int getPanelHeight() {
      return Math.max(1, Math.min(PREFERRED_PANEL_HEIGHT, this.height - OUTER_MARGIN * 2));
   }

   private int getPanelLeft() {
      return (this.width - this.getPanelWidth()) / 2;
   }

   private int getPanelTop() {
      return (this.height - this.getPanelHeight()) / 2;
   }

   private int getSliderLeft() {
      int horizontalMargin = this.getHorizontalMargin();
      int innerWidth = Math.max(1, this.getPanelWidth() - horizontalMargin * 2);
      int labelWidth = Math.min(130, innerWidth / 3);
      return this.getPanelLeft() + horizontalMargin + labelWidth;
   }

   private int getSliderWidth() {
      int panelRight = this.getPanelLeft() + this.getPanelWidth();
      return Math.max(1, Math.min(MAX_SLIDER_WIDTH, panelRight - this.getHorizontalMargin() - this.getSliderLeft()));
   }

   private int getControlStep() {
      int areaHeight = Math.max(0, this.getControlAreaBottom() - this.getControlAreaTop());
      int availableStep = (areaHeight - CONTROL_HEIGHT) / (CONTROL_COUNT - 1);
      return Math.max(CONTROL_HEIGHT, Math.min(MAX_CONTROL_STEP, availableStep));
   }

   private int getControlAreaTop() {
      int topOffset = Math.min(18, Math.max(0, this.getPanelHeight() - CONTROL_HEIGHT));
      return this.getPanelTop() + topOffset;
   }

   private int getControlAreaBottom() {
      return this.getFooterTop() - FOOTER_VERTICAL_GAP;
   }

   private int getFirstControlTop() {
      int groupHeight = CONTROL_HEIGHT + this.getControlStep() * (CONTROL_COUNT - 1);
      int areaHeight = this.getControlAreaBottom() - this.getControlAreaTop();
      return this.getControlAreaTop() + Math.max(0, (areaHeight - groupHeight) / 2);
   }

   private int getControlTop(int index) {
      int requestedTop = this.getFirstControlTop() + this.getControlStep() * index;
      int maximumTop = Math.max(this.getPanelTop(), this.getFooterTop() - FOOTER_VERTICAL_GAP - CONTROL_HEIGHT);
      return Math.max(this.getPanelTop(), Math.min(requestedTop, maximumTop));
   }

   private int getFooterTop() {
      int verticalMargin = Math.min(FOOTER_VERTICAL_MARGIN, Math.max(0, this.getPanelHeight() - CONTROL_HEIGHT));
      return this.getPanelTop() + this.getPanelHeight() - verticalMargin - CONTROL_HEIGHT;
   }

   private int getHorizontalMargin() {
      return Math.min(INNER_MARGIN, Math.max(0, (this.getPanelWidth() - 1) / 2));
   }

   private int getFooterGap() {
      int innerWidth = Math.max(1, this.getPanelWidth() - this.getHorizontalMargin() * 2);
      return Math.min(FOOTER_GAP, Math.max(0, (innerWidth - 3) / 2));
   }

   private int getFooterButtonWidth() {
      int availableWidth = Math.max(1, this.getPanelWidth() - this.getHorizontalMargin() * 2 - this.getFooterGap() * 2);
      return Math.max(1, Math.min(82, availableWidth / 3));
   }

   private int getResetButtonWidth() {
      int footerButtonWidth = this.getFooterButtonWidth();
      int availableWidth = this.getPanelWidth() - this.getHorizontalMargin() * 2 - this.getFooterGap() * 2 - footerButtonWidth * 2;
      return Math.max(1, Math.min(95, availableWidth));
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

      for (var child : this.children()) {
         if (child instanceof Drawable drawable) {
            drawable.render(var1, var2, var3, var4);
         }
      }

      var1.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Command Pouch Settings"), var5 + var7 / 2, var6 + 6, 16777215);
      int labelLeft = var5 + this.getHorizontalMargin();
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Panel Width"), labelLeft, this.getControlTop(0) + 4, 16777215);
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Panel Height"), labelLeft, this.getControlTop(1) + 4, 16777215);
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Button Width"), labelLeft, this.getControlTop(2) + 4, 16777215);
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Button Height"), labelLeft, this.getControlTop(3) + 4, 16777215);
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Spacing"), labelLeft, this.getControlTop(4) + 4, 16777215);
      var1.drawTextWithShadow(this.textRenderer, Text.literal("Buttons Per Row"), labelLeft, this.getControlTop(5) + 4, 16777215);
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

      private IntegerSliderWidget(int var1, int var2, int var3, int var4, String var5, int var6, int var7, int var8, IntConsumer var9) {
         super(var1, var2, var3, var4, Text.literal(var5), (double)(Math.max(var6, Math.min(var7, var8)) - var6) / (double)(var7 - var6));
         this.label = var5;
         this.minimum = var6;
         this.maximum = var7;
         this.setter = var9;
         this.updateMessage();
      }

      @Override
      protected void updateMessage() {
         String var10001 = this.label;
         this.setMessage(Text.literal(var10001 + ": " + this.getIntegerValue()));
      }

      @Override
      protected void applyValue() {
         this.setter.accept(this.getIntegerValue());
      }

      private int getIntegerValue() {
         return this.minimum + (int)Math.round(this.value * (double)(this.maximum - this.minimum));
      }
   }
}
