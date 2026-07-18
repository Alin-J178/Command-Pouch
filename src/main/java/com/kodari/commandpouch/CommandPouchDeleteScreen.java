package com.kodari.commandpouch;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class CommandPouchDeleteScreen extends Screen {
   private static final int PANEL_WIDTH = 360;
   private static final int PANEL_HEIGHT = 235;
   private static final int ROW_HEIGHT = 18;
   private static final int ROW_GAP = 3;
   private final Screen parent;
   private int scrollIndex = 0;
   private final Set<Integer> selectedCategories = new HashSet<>();
   private final Set<String> selectedCommands = new HashSet<>();

   public CommandPouchDeleteScreen(Screen var1) {
      super(Text.literal("Delete Commands"));
      this.parent = var1;
   }

   @Override
   protected void init() {
      this.clearChildren();
      this.clampScroll();
      int var1 = this.getListLeft();
      int var2 = this.getListTop();
      int var3 = this.getListWidth();
      int var4 = this.getVisibleCount();
      byte var5 = 21;
      List<Row> var6 = this.buildRows();

      for(int var7 = 0; var7 < var4 && this.scrollIndex + var7 < var6.size(); ++var7) {
         Row var8 = var6.get(this.scrollIndex + var7);
         int var9 = var2 + var7 * var5;
         this.addDrawableChild(ButtonWidget.builder(Text.literal(""), (var2x) -> {
            this.toggle(var8);
            this.init();
         }).dimensions(var1, var9, var3, 18).build());
      }

      int var11 = this.getPanelLeft();
      int var12 = this.getPanelTop();
      int var13 = var12 + 235 - 29;
      this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), (var1x) -> this.client.setScreen(this.parent != null ? this.parent : new CommandPouchScreen())).dimensions(var11 + 360 - 156, var13, 74, 20).build());
      ButtonWidget var10 = ButtonWidget.builder(Text.literal("Delete"), (var1x) -> this.deleteSelected()).dimensions(var11 + 360 - 76, var13, 70, 20).build();
      var10.active = this.hasSelection();
      this.addDrawableChild(var10);
   }

   private List<Row> buildRows() {
      ArrayList<Row> var1 = new ArrayList<>();
      List<CommandPouchConfig.Category> var2 = CommandPouchConfig.get().categories;
      if (var2 == null) {
         return var1;
      } else {
         for(int var3 = 0; var3 < var2.size(); ++var3) {
            CommandPouchConfig.Category var4 = var2.get(var3);
            if (var4 != null) {
               String var5 = var4.name != null && !var4.name.isBlank() ? var4.name : "Unnamed Category";
               var1.add(new Row(true, var3, -1, var5));
               if (var4.commands != null) {
                  for(int var6 = 0; var6 < var4.commands.size(); ++var6) {
                     CommandPouchConfig.CommandButton var7 = var4.commands.get(var6);
                     if (var7 != null) {
                        String var8 = var7.label != null && !var7.label.isBlank() ? var7.label : "Unnamed Command";
                        var1.add(new Row(false, var3, var6, var8));
                     }
                  }
               }
            }
         }

         return var1;
      }
   }

   private void clampScroll() {
      List<Row> var1 = this.buildRows();
      int var2 = this.getVisibleCount();
      int var3 = Math.max(0, var1.size() - var2);
      if (this.scrollIndex > var3) {
         this.scrollIndex = var3;
      }

      if (this.scrollIndex < 0) {
         this.scrollIndex = 0;
      }

   }

   private void toggle(Row var1) {
      if (var1.isCategory) {
         Integer var2 = var1.categoryIndex;
         if (!this.selectedCategories.remove(var2)) {
            this.selectedCategories.add(var2);
         }
      } else {
         String var3 = var1.key();
         if (!this.selectedCommands.remove(var3)) {
            this.selectedCommands.add(var3);
         }
      }

   }

   private boolean isSelected(Row var1) {
      return var1.isCategory ? this.selectedCategories.contains(var1.categoryIndex) : this.selectedCommands.contains(var1.key());
   }

   private boolean hasSelection() {
      return !this.selectedCategories.isEmpty() || !this.selectedCommands.isEmpty();
   }

   private void deleteSelected() {
      if (this.hasSelection()) {
         CommandPouchConfig.Config var1 = CommandPouchConfig.get();
         List<CommandPouchConfig.Category> var2 = var1.categories;
         if (var2 != null) {
            for(int var3 = var2.size() - 1; var3 >= 0; --var3) {
               if (this.selectedCategories.contains(var3)) {
                  var2.remove(var3);
               } else {
                  CommandPouchConfig.Category var4 = var2.get(var3);
                  if (var4 != null && var4.commands != null) {
                     for(int var5 = var4.commands.size() - 1; var5 >= 0; --var5) {
                        if (this.selectedCommands.contains(var3 + ":" + var5)) {
                           var4.commands.remove(var5);
                        }
                     }
                  }
               }
            }

            saveConfigReflectively();
            this.selectedCategories.clear();
            this.selectedCommands.clear();
            this.client.setScreen(new CommandPouchScreen());
         }
      }
   }

   private static void saveConfigReflectively() {
      try {
         Method var0 = CommandPouchConfig.class.getDeclaredMethod("save");
         var0.setAccessible(true);
         var0.invoke((Object)null);
      } catch (Throwable var1) {
      }

   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      List<Row> var9 = this.buildRows();
      int var10 = this.getVisibleCount();
      int var11 = Math.max(0, var9.size() - var10);
      int var12 = this.scrollIndex;
      if (var7 > (double)0.0F) {
         this.scrollIndex = Math.max(0, this.scrollIndex - 1);
      }

      if (var7 < (double)0.0F) {
         this.scrollIndex = Math.min(var11, this.scrollIndex + 1);
      }

      if (var12 != this.scrollIndex) {
         this.init();
      }

      return true;
   }

   @Override
   public void render(DrawContext var1, int var2, int var3, float var4) {
      this.renderBackground(var1, var2, var3, var4);
      int var5 = this.getPanelLeft();
      int var6 = this.getPanelTop();
      int var7 = var5 + 360;
      int var8 = var6 + 235;
      var1.fill(var5 - 2, var6 - 2, var7 + 2, var8 + 2, -10658467);
      var1.fill(var5, var6, var7, var8, -15263977);
      var1.fill(var5 + 6, var6 + 6, var7 - 6, var8 - 6, -15921907);

      for (var child : this.children()) {
         if (child instanceof Drawable drawable) {
            drawable.render(var1, var2, var3, var4);
         }
      }

      var1.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Delete Commands"), this.width / 2, var6 + 10, 16777215);
      var1.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Select category or command"), this.width / 2, var6 + 25, -5592406);
      this.renderRows(var1, var2, var3);
   }

   private void renderRows(DrawContext var1, int var2, int var3) {
      List<Row> var4 = this.buildRows();
      int var5 = this.getListLeft();
      int var6 = this.getListTop();
      int var7 = this.getListWidth();
      int var8 = this.getVisibleCount();
      byte var9 = 21;
      var1.fill(var5 - 4, var6 - 4, var5 + var7 + 4, var6 + var8 * var9 + 1, -15658735);

      for(int var10 = 0; var10 < var8 && this.scrollIndex + var10 < var4.size(); ++var10) {
         Row var11 = var4.get(this.scrollIndex + var10);
         int var12 = var6 + var10 * var9;
         boolean var13 = var2 >= var5 && var2 <= var5 + var7 && var3 >= var12 && var3 <= var12 + 18;
         boolean var14 = this.isSelected(var11);
         int var15 = var11.isCategory ? -13948117 : -14671840;
         if (var13) {
            var15 = var11.isCategory ? -12961222 : -13619152;
         }

         if (var14) {
            var15 = -12632257;
         }

         var1.fill(var5, var12, var5 + var7, var12 + 18, var15);
         String var16 = var14 ? "[x] " : "[ ] ";
         String var17 = var11.isCategory ? var16 + "Category: " + var11.label : "   " + var16 + var11.label;
         int var18 = var11.isCategory ? -1644826 : -2565928;
         var1.drawCenteredTextWithShadow(this.textRenderer, Text.literal(var17), this.width / 2, var12 + 5, var18);
      }

   }

   private int getPanelLeft() {
      return (this.width - 360) / 2;
   }

   private int getPanelTop() {
      return (this.height - 235) / 2;
   }

   private int getListLeft() {
      return this.getPanelLeft() + 14;
   }

   private int getListTop() {
      return this.getPanelTop() + 43;
   }

   private int getListWidth() {
      return 332;
   }

   private int getListBottom() {
      return this.getPanelTop() + 235 - 43;
   }

   private int getVisibleCount() {
      return Math.max(1, (this.getListBottom() - this.getListTop()) / 21);
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   private static final class Row {
      final boolean isCategory;
      final int categoryIndex;
      final int commandIndex;
      final String label;

      Row(boolean var1, int var2, int var3, String var4) {
         this.isCategory = var1;
         this.categoryIndex = var2;
         this.commandIndex = var3;
         this.label = var4;
      }

      String key() {
         return this.categoryIndex + ":" + this.commandIndex;
      }
   }
}
