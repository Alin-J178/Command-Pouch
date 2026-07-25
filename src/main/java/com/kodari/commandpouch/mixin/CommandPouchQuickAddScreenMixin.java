package com.kodari.commandpouch.mixin;

import com.kodari.commandpouch.CommandPouchQuickAddScreen;
import com.kodari.commandpouch.CommandPouchCategoryIcons;
import com.kodari.commandpouch.CommandPouchConfig;
import com.kodari.commandpouch.CommandPouchTemplateSuggestions;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(CommandPouchQuickAddScreen.class)
abstract class CommandPouchQuickAddScreenMixin extends Screen {
   @Unique
   private static final int COMMANDPOUCH_FIELD_X_OFFSET = 78;

   @Unique
   private static final int COMMANDPOUCH_FULL_FIELD_WIDTH = 246;

   @Unique
   private static final int COMMANDPOUCH_SUGGESTION_ROW_HEIGHT = 18;

   @Unique
   private static final int COMMANDPOUCH_MAX_VISIBLE_SUGGESTIONS = 4;

   @Unique
   private static final int COMMANDPOUCH_CATEGORY_FIELD_WIDTH = 168;

   @Unique
   private static final int COMMANDPOUCH_CATEGORY_Y_OFFSET = 42;

   @Unique
   private static final int COMMANDPOUCH_CATEGORY_ROW_HEIGHT = 18;

   @Unique
   private static final int COMMANDPOUCH_MAX_VISIBLE_CATEGORIES = 6;

   @Shadow
   @Final
   private static List<String> TEMPLATE_PRESETS;

   @Shadow
   private int categoryIndex;

   @Shadow
   private TextFieldWidget categoryField;

   @Shadow
   private TextFieldWidget commandField;

   @Shadow
   @Final
   private List<String> templateSuggestions;

   @Shadow
   private int selectedTemplateSuggestion;

   @Shadow
   private String lastSuggestionQuery;

   @Shadow
   private boolean commandFieldClicked;

   @Shadow
   private boolean iconPickerOpen;

   @Shadow
   private String selectedIcon;

   @Unique
   private int commandpouch$templateCacheVersion = -1;

   @Unique
   private int commandpouch$commandSuggestionScrollOffset;

   @Unique
   private boolean commandpouch$categoryPopupOpen;

   @Unique
   private int commandpouch$highlightedCategory;

   @Unique
   private int commandpouch$categoryScrollOffset;

   protected CommandPouchQuickAddScreenMixin(Text title) {
      super(title);
   }

   @Shadow
   private boolean isCommandFieldFocused() {
      throw new AssertionError();
   }

   @Shadow
   private int getPanelTop() {
      throw new AssertionError();
   }

   @Shadow
   private int getPanelLeft() {
      throw new AssertionError();
   }

   @Shadow
   private int getCategoryFieldX() {
      throw new AssertionError();
   }

   @Shadow
   private String ellipsize(String text, int maxWidth) {
      throw new AssertionError();
   }

   @Shadow
   private void acceptSelectedTemplate() {
      throw new AssertionError();
   }

   /*
    * Replace only the suggestion data refresh. The category popup suppresses
    * command suggestions while open so both overlays can never compete.
    */
   @Inject(method = "refreshTemplateSuggestions", at = @At("HEAD"), cancellable = true)
   private void commandpouch$refreshTemplateSuggestions(CallbackInfo callback) {
      if (this.commandpouch$categoryPopupOpen) {
         this.templateSuggestions.clear();
         this.lastSuggestionQuery = "";
         this.selectedTemplateSuggestion = 0;
         this.commandpouch$commandSuggestionScrollOffset = 0;
         callback.cancel();
         return;
      }

      if (this.commandField == null || !this.isCommandFieldFocused()) {
         this.templateSuggestions.clear();
         this.lastSuggestionQuery = "";
         this.selectedTemplateSuggestion = 0;
         this.commandpouch$templateCacheVersion = -1;
         this.commandpouch$commandSuggestionScrollOffset = 0;
         callback.cancel();
         return;
      }

      String query = this.commandField.getText();
      query = query == null ? "" : query.trim();
      int cacheVersion = CommandPouchTemplateSuggestions.getCacheVersion();
      if (query.equals(this.lastSuggestionQuery)
         && cacheVersion == this.commandpouch$templateCacheVersion) {
         callback.cancel();
         return;
      }

      this.lastSuggestionQuery = query;
      this.commandpouch$templateCacheVersion = cacheVersion;
      this.templateSuggestions.clear();
      this.templateSuggestions.addAll(
         CommandPouchTemplateSuggestions.getSuggestions(query, TEMPLATE_PRESETS)
      );
      this.selectedTemplateSuggestion = Math.max(
         0,
         Math.min(this.selectedTemplateSuggestion, this.templateSuggestions.size() - 1)
      );
      if (this.templateSuggestions.isEmpty()) {
         this.commandpouch$commandSuggestionScrollOffset = 0;
      }
      callback.cancel();
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void commandpouch$resetCategoryPopup(CallbackInfo callback) {
      this.commandpouch$categoryPopupOpen = false;
      this.commandpouch$categoryScrollOffset = 0;
      this.commandpouch$highlightedCategory = Math.max(0, this.categoryIndex);
      this.commandpouch$commandSuggestionScrollOffset = 0;
   }

   /*
    * Keep the original four-row geometry and colors, but use a persistent scroll
    * offset rather than deriving the first row from the keyboard selection. This
    * lets the mouse wheel move through a long list without resizing the popup.
    */
   @Inject(method = "drawTemplateSuggestions", at = @At("HEAD"), cancellable = true)
   private void commandpouch$drawScrollableTemplateSuggestions(
      DrawContext context,
      int mouseX,
      int mouseY,
      CallbackInfo callback
   ) {
      if (this.templateSuggestions.isEmpty()) {
         this.commandpouch$commandSuggestionScrollOffset = 0;
         callback.cancel();
         return;
      }

      int count = this.templateSuggestions.size();
      int visibleRows = this.commandpouch$getVisibleSuggestionRows(count);
      this.commandpouch$clampCommandSuggestionState(count, visibleRows);
      int x = this.commandpouch$getCommandSuggestionPopupX();
      int y = this.commandpouch$getCommandSuggestionPopupY(visibleRows);
      int width = COMMANDPOUCH_FULL_FIELD_WIDTH;
      int height = visibleRows * COMMANDPOUCH_SUGGESTION_ROW_HEIGHT + 2;
      int hoveredRow = this.commandpouch$getSuggestionRowAt(
         mouseX,
         mouseY,
         x,
         y,
         width,
         visibleRows
      );
      if (hoveredRow >= 0) {
         this.selectedTemplateSuggestion =
            this.commandpouch$commandSuggestionScrollOffset + hoveredRow;
      }

      // These are the exact border, background, row, text, and hover colors used
      // by the original suggestion renderer, so only interaction changes.
      context.fill(x - 2, y - 2, x + width + 2, y + height + 2, 0xFF090A0C);
      context.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF4C5058);
      context.fill(x, y, x + width, y + height, 0xF8272A30);

      for (int row = 0; row < visibleRows; row++) {
         int suggestion = this.commandpouch$commandSuggestionScrollOffset + row;
         int rowY = y + 1 + row * COMMANDPOUCH_SUGGESTION_ROW_HEIGHT;
         boolean hovered = row == hoveredRow;
         boolean selected = suggestion == this.selectedTemplateSuggestion;
         if (hovered || selected) {
            context.fill(
               x + 1,
               rowY,
               x + width - 1,
               rowY + COMMANDPOUCH_SUGGESTION_ROW_HEIGHT,
               selected ? 0xFF405331 : 0xFF34383F
            );
         }

         String display = this.ellipsize(
            this.templateSuggestions.get(suggestion),
            width - 12
         );
         context.drawTextWithShadow(
            this.textRenderer,
            Text.literal(display),
            x + 6,
            rowY + 5,
            0xFFF4F4F4
         );
      }
      callback.cancel();
   }

   /*
    * render TAIL keeps the category popup above the unchanged dialog even though
    * the original command-suggestion renderer is replaced and cancelled above.
    */
   @Inject(method = "render", at = @At("TAIL"))
   private void commandpouch$drawCategoryPopup(
      DrawContext context,
      int mouseX,
      int mouseY,
      float delta,
      CallbackInfo callback
   ) {
      if (!this.commandpouch$categoryPopupOpen) {
         return;
      }

      List<CommandPouchConfig.Category> categories = this.commandpouch$getCategories();
      int count = categories.size();
      int visibleRows = this.commandpouch$getVisibleCategoryRows(count);
      if (visibleRows <= 0) {
         this.commandpouch$categoryPopupOpen = false;
         return;
      }

      this.commandpouch$clampCategoryState(count, visibleRows);
      int x = this.getCategoryFieldX();
      int y = this.commandpouch$getCategoryPopupY(visibleRows);
      int width = COMMANDPOUCH_CATEGORY_FIELD_WIDTH;
      int height = visibleRows * COMMANDPOUCH_CATEGORY_ROW_HEIGHT + 2;

      int hoveredRow = this.commandpouch$getPopupRowAt(mouseX, mouseY, x, y, width, visibleRows);
      if (hoveredRow >= 0) {
         this.commandpouch$highlightedCategory =
            this.commandpouch$categoryScrollOffset + hoveredRow;
      }

      // Exact border, background, row height, text position, and colors used by
      // the existing command suggestion popup.
      context.fill(x - 2, y - 2, x + width + 2, y + height + 2, 0xFF090A0C);
      context.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF4C5058);
      context.fill(x, y, x + width, y + height, 0xF8272A30);

      for (int row = 0; row < visibleRows; row++) {
         int category = this.commandpouch$categoryScrollOffset + row;
         int rowY = y + 1 + row * COMMANDPOUCH_CATEGORY_ROW_HEIGHT;
         boolean current = category == this.categoryIndex;
         boolean highlighted = category == this.commandpouch$highlightedCategory;
         if (current || highlighted) {
            context.fill(
               x + 1,
               rowY,
               x + width - 1,
               rowY + COMMANDPOUCH_CATEGORY_ROW_HEIGHT,
               current ? 0xFF405331 : 0xFF34383F
            );
         }

         String name = this.commandpouch$getCategoryName(categories, category);
         String display = this.ellipsize(name, width - 12);
         context.drawTextWithShadow(
            this.textRenderer,
            Text.literal(display),
            x + 6,
            rowY + 5,
            0xFFF4F4F4
         );
      }
   }

   /*
    * Popup rows are consumed before the base screen can click through them.
    * Any click outside closes the popup, then continues into the original handler
    * so fields, arrows, icons, Save, and Cancel keep their existing behavior.
    */
   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void commandpouch$handleCategoryPopupClick(
      Click click,
      boolean doubled,
      CallbackInfoReturnable<Boolean> callback
   ) {
      if (click.button() != 0 || this.categoryField == null) {
         return;
      }

      double mouseX = click.x();
      double mouseY = click.y();
      int fieldX = this.getCategoryFieldX();
      int fieldY = this.getPanelTop() + COMMANDPOUCH_CATEGORY_Y_OFFSET;
      boolean categoryFieldClicked = commandpouch$isInside(
         mouseX,
         mouseY,
         fieldX,
         fieldY,
         COMMANDPOUCH_CATEGORY_FIELD_WIDTH,
         COMMANDPOUCH_CATEGORY_ROW_HEIGHT
      );

      if (this.commandpouch$categoryPopupOpen) {
         List<CommandPouchConfig.Category> categories = this.commandpouch$getCategories();
         int visibleRows = this.commandpouch$getVisibleCategoryRows(categories.size());
         if (visibleRows > 0) {
            this.commandpouch$clampCategoryState(categories.size(), visibleRows);
            int popupY = this.commandpouch$getCategoryPopupY(visibleRows);
            int row = this.commandpouch$getPopupRowAt(
               mouseX,
               mouseY,
               fieldX,
               popupY,
               COMMANDPOUCH_CATEGORY_FIELD_WIDTH,
               visibleRows
            );
            int popupHeight = visibleRows * COMMANDPOUCH_CATEGORY_ROW_HEIGHT + 2;
            if (row >= 0) {
               this.commandpouch$selectCategory(
                  this.commandpouch$categoryScrollOffset + row,
                  categories
               );
               callback.setReturnValue(true);
               return;
            }
            if (commandpouch$isInside(
               mouseX,
               mouseY,
               fieldX,
               popupY,
               COMMANDPOUCH_CATEGORY_FIELD_WIDTH,
               popupHeight
            )) {
               callback.setReturnValue(true);
               return;
            }
         }
         this.commandpouch$categoryPopupOpen = false;
         if (categoryFieldClicked) {
            return;
         }
      } else if (categoryFieldClicked) {
         this.commandpouch$openCategoryPopup();
      }

      if (!this.commandpouch$categoryPopupOpen && !this.templateSuggestions.isEmpty()) {
         int count = this.templateSuggestions.size();
         int visibleRows = this.commandpouch$getVisibleSuggestionRows(count);
         this.commandpouch$clampCommandSuggestionState(count, visibleRows);
         int popupX = this.commandpouch$getCommandSuggestionPopupX();
         int popupY = this.commandpouch$getCommandSuggestionPopupY(visibleRows);
         int row = this.commandpouch$getSuggestionRowAt(
            mouseX,
            mouseY,
            popupX,
            popupY,
            COMMANDPOUCH_FULL_FIELD_WIDTH,
            visibleRows
         );
         int popupHeight = visibleRows * COMMANDPOUCH_SUGGESTION_ROW_HEIGHT + 2;
         if (row >= 0) {
            this.selectedTemplateSuggestion =
               this.commandpouch$commandSuggestionScrollOffset + row;
            this.acceptSelectedTemplate();
            callback.setReturnValue(true);
            return;
         }
         if (commandpouch$isInside(
            mouseX,
            mouseY,
            popupX,
            popupY,
            COMMANDPOUCH_FULL_FIELD_WIDTH,
            popupHeight
         )) {
            callback.setReturnValue(true);
         }
      }
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void commandpouch$handleCategoryPopupKey(
      KeyInput input,
      CallbackInfoReturnable<Boolean> callback
   ) {
      if (!this.commandpouch$categoryPopupOpen) {
         return;
      }

      int keyCode = input.getKeycode();
      if (keyCode == 256) {
         this.commandpouch$categoryPopupOpen = false;
         callback.setReturnValue(true);
         return;
      }
      if (keyCode == 258) {
         this.commandpouch$categoryPopupOpen = false;
         return;
      }

      List<CommandPouchConfig.Category> categories = this.commandpouch$getCategories();
      int count = categories.size();
      int visibleRows = this.commandpouch$getVisibleCategoryRows(count);
      if (visibleRows <= 0) {
         this.commandpouch$categoryPopupOpen = false;
         return;
      }
      this.commandpouch$clampCategoryState(count, visibleRows);

      if (keyCode == 265 || keyCode == 264) {
         int direction = keyCode == 265 ? -1 : 1;
         this.commandpouch$highlightedCategory =
            Math.floorMod(this.commandpouch$highlightedCategory + direction, count);
         this.commandpouch$ensureHighlightedCategoryVisible(visibleRows, count);
         callback.setReturnValue(true);
         return;
      }
      if (keyCode == 257 || keyCode == 335) {
         this.commandpouch$selectCategory(this.commandpouch$highlightedCategory, categories);
         callback.setReturnValue(true);
      }
   }

   @Override
   public boolean mouseScrolled(
      double mouseX,
      double mouseY,
      double horizontalAmount,
      double verticalAmount
   ) {
      if (this.commandpouch$categoryPopupOpen) {
         int count = this.commandpouch$getCategories().size();
         int visibleRows = this.commandpouch$getVisibleCategoryRows(count);
         if (visibleRows > 0) {
            this.commandpouch$clampCategoryState(count, visibleRows);
            int x = this.getCategoryFieldX();
            int y = this.commandpouch$getCategoryPopupY(visibleRows);
            int height = visibleRows * COMMANDPOUCH_CATEGORY_ROW_HEIGHT + 2;
            if (commandpouch$isInside(
               mouseX,
               mouseY,
               x,
               y,
               COMMANDPOUCH_CATEGORY_FIELD_WIDTH,
               height
            )) {
               if (verticalAmount != 0.0 && count > visibleRows) {
                  int relativeHighlight = Math.max(
                     0,
                     Math.min(
                        visibleRows - 1,
                        this.commandpouch$highlightedCategory - this.commandpouch$categoryScrollOffset
                     )
                  );
                  int direction = verticalAmount < 0.0 ? 1 : -1;
                  int maximum = count - visibleRows;
                  this.commandpouch$categoryScrollOffset = Math.max(
                     0,
                     Math.min(maximum, this.commandpouch$categoryScrollOffset + direction)
                  );
                  this.commandpouch$highlightedCategory = Math.min(
                     count - 1,
                     this.commandpouch$categoryScrollOffset + relativeHighlight
                  );
               }
               return true;
            }
         }
      }

      if (!this.templateSuggestions.isEmpty()) {
         int count = this.templateSuggestions.size();
         int visibleRows = this.commandpouch$getVisibleSuggestionRows(count);
         this.commandpouch$clampCommandSuggestionState(count, visibleRows);
         int x = this.commandpouch$getCommandSuggestionPopupX();
         int y = this.commandpouch$getCommandSuggestionPopupY(visibleRows);
         int height = visibleRows * COMMANDPOUCH_SUGGESTION_ROW_HEIGHT + 2;
         if (commandpouch$isInside(
            mouseX,
            mouseY,
            x,
            y,
            COMMANDPOUCH_FULL_FIELD_WIDTH,
            height
         )) {
            if (verticalAmount != 0.0 && count > visibleRows) {
               int relativeSelection = Math.max(
                  0,
                  Math.min(
                     visibleRows - 1,
                     this.selectedTemplateSuggestion
                        - this.commandpouch$commandSuggestionScrollOffset
                  )
               );
               int direction = verticalAmount < 0.0 ? 1 : -1;
               int maximum = count - visibleRows;
               this.commandpouch$commandSuggestionScrollOffset = Math.max(
                  0,
                  Math.min(
                     maximum,
                     this.commandpouch$commandSuggestionScrollOffset + direction
                  )
               );
               this.selectedTemplateSuggestion = Math.min(
                  count - 1,
                  this.commandpouch$commandSuggestionScrollOffset + relativeSelection
               );
            }
            return true;
         }
      }
      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   @Inject(method = "acceptSelectedTemplate", at = @At("TAIL"))
   private void commandpouch$resetSuggestionScrollAfterAccept(CallbackInfo callback) {
      this.commandpouch$commandSuggestionScrollOffset = 0;
   }

   @Unique
   private void commandpouch$openCategoryPopup() {
      List<CommandPouchConfig.Category> categories = this.commandpouch$getCategories();
      if (categories.isEmpty()) {
         return;
      }

      this.commandpouch$categoryPopupOpen = true;
      this.iconPickerOpen = false;
      this.templateSuggestions.clear();
      this.selectedTemplateSuggestion = 0;
      this.commandpouch$commandSuggestionScrollOffset = 0;
      this.lastSuggestionQuery = "";
      this.commandFieldClicked = false;

      int visibleRows = this.commandpouch$getVisibleCategoryRows(categories.size());
      this.commandpouch$highlightedCategory = Math.max(
         0,
         Math.min(this.categoryIndex, categories.size() - 1)
      );
      this.commandpouch$categoryScrollOffset = Math.max(
         0,
         Math.min(
            categories.size() - visibleRows,
            this.commandpouch$highlightedCategory - visibleRows / 2
         )
      );
   }

   @Unique
   private void commandpouch$selectCategory(
      int index,
      List<CommandPouchConfig.Category> categories
   ) {
      if (index < 0 || index >= categories.size() || this.categoryField == null) {
         this.commandpouch$categoryPopupOpen = false;
         return;
      }

      String name = this.commandpouch$getCategoryName(categories, index);
      this.categoryIndex = index;
      this.commandpouch$highlightedCategory = index;
      this.categoryField.setText(name);
      this.selectedIcon = CommandPouchCategoryIcons.getIcon(name);
      this.commandpouch$categoryPopupOpen = false;
   }

   @Unique
   private void commandpouch$clampCategoryState(int count, int visibleRows) {
      if (count <= 0 || visibleRows <= 0) {
         this.commandpouch$highlightedCategory = 0;
         this.commandpouch$categoryScrollOffset = 0;
         return;
      }
      this.commandpouch$highlightedCategory = Math.max(
         0,
         Math.min(this.commandpouch$highlightedCategory, count - 1)
      );
      this.commandpouch$categoryScrollOffset = Math.max(
         0,
         Math.min(this.commandpouch$categoryScrollOffset, count - visibleRows)
      );
      this.commandpouch$ensureHighlightedCategoryVisible(visibleRows, count);
   }

   @Unique
   private void commandpouch$ensureHighlightedCategoryVisible(int visibleRows, int count) {
      if (this.commandpouch$highlightedCategory < this.commandpouch$categoryScrollOffset) {
         this.commandpouch$categoryScrollOffset = this.commandpouch$highlightedCategory;
      } else if (this.commandpouch$highlightedCategory
         >= this.commandpouch$categoryScrollOffset + visibleRows) {
         this.commandpouch$categoryScrollOffset =
            this.commandpouch$highlightedCategory - visibleRows + 1;
      }
      this.commandpouch$categoryScrollOffset = Math.max(
         0,
         Math.min(this.commandpouch$categoryScrollOffset, count - visibleRows)
      );
   }

   @Unique
   private int commandpouch$getVisibleCategoryRows(int count) {
      if (count <= 0) {
         return 0;
      }
      int categoryFieldY = this.getPanelTop() + COMMANDPOUCH_CATEGORY_Y_OFFSET;
      int availableHeight = categoryFieldY - 4 - 5;
      int rowsThatFit = Math.max(
         1,
         (availableHeight - 2) / COMMANDPOUCH_CATEGORY_ROW_HEIGHT
      );
      return Math.min(
         count,
         Math.min(COMMANDPOUCH_MAX_VISIBLE_CATEGORIES, rowsThatFit)
      );
   }

   @Unique
   private int commandpouch$getVisibleSuggestionRows(int count) {
      return Math.max(0, Math.min(COMMANDPOUCH_MAX_VISIBLE_SUGGESTIONS, count));
   }

   @Unique
   private int commandpouch$getCommandSuggestionPopupX() {
      return this.getPanelLeft() + COMMANDPOUCH_FIELD_X_OFFSET;
   }

   @Unique
   private int commandpouch$getCommandSuggestionPopupY(int visibleRows) {
      int height = visibleRows * COMMANDPOUCH_SUGGESTION_ROW_HEIGHT + 2;
      return Math.max(4, this.getPanelTop() - height - 5);
   }

   @Unique
   private void commandpouch$clampCommandSuggestionState(int count, int visibleRows) {
      if (count <= 0 || visibleRows <= 0) {
         this.selectedTemplateSuggestion = 0;
         this.commandpouch$commandSuggestionScrollOffset = 0;
         return;
      }
      this.selectedTemplateSuggestion = Math.max(
         0,
         Math.min(this.selectedTemplateSuggestion, count - 1)
      );
      this.commandpouch$commandSuggestionScrollOffset = Math.max(
         0,
         Math.min(this.commandpouch$commandSuggestionScrollOffset, count - visibleRows)
      );
      if (this.selectedTemplateSuggestion
         < this.commandpouch$commandSuggestionScrollOffset) {
         this.commandpouch$commandSuggestionScrollOffset =
            this.selectedTemplateSuggestion;
      } else if (this.selectedTemplateSuggestion
         >= this.commandpouch$commandSuggestionScrollOffset + visibleRows) {
         this.commandpouch$commandSuggestionScrollOffset =
            this.selectedTemplateSuggestion - visibleRows + 1;
      }
   }

   @Unique
   private int commandpouch$getSuggestionRowAt(
      double mouseX,
      double mouseY,
      int x,
      int y,
      int width,
      int visibleRows
   ) {
      int height = visibleRows * COMMANDPOUCH_SUGGESTION_ROW_HEIGHT + 2;
      if (!commandpouch$isInside(mouseX, mouseY, x, y, width, height)) {
         return -1;
      }
      int row = (int)((mouseY - y - 1) / COMMANDPOUCH_SUGGESTION_ROW_HEIGHT);
      return row >= 0 && row < visibleRows ? row : -1;
   }

   @Unique
   private int commandpouch$getCategoryPopupY(int visibleRows) {
      int categoryFieldY = this.getPanelTop() + COMMANDPOUCH_CATEGORY_Y_OFFSET;
      int height = visibleRows * COMMANDPOUCH_CATEGORY_ROW_HEIGHT + 2;
      return categoryFieldY - height - 5;
   }

   @Unique
   private int commandpouch$getPopupRowAt(
      double mouseX,
      double mouseY,
      int x,
      int y,
      int width,
      int visibleRows
   ) {
      int height = visibleRows * COMMANDPOUCH_CATEGORY_ROW_HEIGHT + 2;
      if (!commandpouch$isInside(mouseX, mouseY, x, y, width, height)) {
         return -1;
      }
      int row = (int)((mouseY - y - 1) / COMMANDPOUCH_CATEGORY_ROW_HEIGHT);
      return row >= 0 && row < visibleRows ? row : -1;
   }

   @Unique
   private List<CommandPouchConfig.Category> commandpouch$getCategories() {
      CommandPouchConfig.Config config = CommandPouchConfig.get();
      return config == null || config.categories == null ? List.of() : config.categories;
   }

   @Unique
   private String commandpouch$getCategoryName(
      List<CommandPouchConfig.Category> categories,
      int index
   ) {
      CommandPouchConfig.Category category = categories.get(index);
      return category == null || category.name == null ? "Custom" : category.name;
   }

   @Unique
   private static boolean commandpouch$isInside(
      double mouseX,
      double mouseY,
      int x,
      int y,
      int width,
      int height
   ) {
      return mouseX >= x && mouseX < x + width
         && mouseY >= y && mouseY < y + height;
   }
}
