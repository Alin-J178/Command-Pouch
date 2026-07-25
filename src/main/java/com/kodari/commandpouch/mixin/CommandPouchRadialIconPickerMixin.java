package com.kodari.commandpouch.mixin;

import com.kodari.commandpouch.CommandPouchCategoryIcons;
import com.kodari.commandpouch.CommandPouchConfig;
import com.kodari.commandpouch.CommandPouchIconRenderer;
import com.kodari.commandpouch.CommandPouchScreen;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Adds category-icon editing as a scale-aware overlay without changing the
 * radial wheel renderer or its normal left-click behavior.
 */
@Mixin(CommandPouchScreen.class)
abstract class CommandPouchRadialIconPickerMixin extends Screen {
   @Unique
   private static final int COMMANDPOUCH_PAGE_SIZE = 6;

   @Unique
   private static final int COMMANDPOUCH_ICON_COLUMNS = 4;

   @Unique
   private static final int COMMANDPOUCH_ICON_CELL = 30;

   @Unique
   private static final int COMMANDPOUCH_MAX_VISIBLE_ICON_ROWS = 3;

   @Unique
   private static final int COMMANDPOUCH_PICKER_HEADER_HEIGHT = 22;

   @Unique
   private static final int COMMANDPOUCH_PICKER_FOOTER_HEIGHT = 22;

   @Unique
   private static final int COMMANDPOUCH_PICKER_MARGIN = 8;

   @Unique
   private int commandpouch$iconPickerCategory = -1;

   @Unique
   private int commandpouch$iconPickerScrollRow;

   protected CommandPouchRadialIconPickerMixin(Text title) {
      super(title);
   }

   @Shadow
   private int categoryPage;

   @Shadow
   private boolean organizerOpen;

   @Shadow
   private CommandPouchConfig.CommandButton templateCommand;

   @Shadow
   private double toLogicalX(double screenX) {
      throw new AssertionError();
   }

   @Shadow
   private double toLogicalY(double screenY) {
      throw new AssertionError();
   }

   @Shadow
   private int getHoveredCategoryIndex(double mouseX, double mouseY) {
      throw new AssertionError();
   }

   @Shadow
   private int[] getSlotPoint(int local, int radius) {
      throw new AssertionError();
   }

   @Shadow
   private int getLogicalLeft() {
      throw new AssertionError();
   }

   @Shadow
   private int getLogicalRight() {
      throw new AssertionError();
   }

   @Shadow
   private int getLogicalTop() {
      throw new AssertionError();
   }

   @Shadow
   private int getLogicalBottom() {
      throw new AssertionError();
   }

   @Shadow
   private int getWheelCenterX() {
      throw new AssertionError();
   }

   @Shadow
   private int getWheelCenterY() {
      throw new AssertionError();
   }

   @Shadow
   private int getWheelOuterRadius() {
      throw new AssertionError();
   }

   @Shadow
   private int getWheelInnerRadius() {
      throw new AssertionError();
   }

   @Shadow
   private float getMenuScale() {
      throw new AssertionError();
   }

   @Shadow
   private void closePopup() {
      throw new AssertionError();
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void commandpouch$resetRadialIconPicker(CallbackInfo callback) {
      this.commandpouch$closeIconPicker();
   }

   /*
    * The base radial render restores its scale matrix before returning. Apply
    * the same transform here so picker pixels and hitboxes use the wheel's
    * existing logical coordinate system at every configured menu scale.
    */
   @Inject(method = "render", at = @At("TAIL"))
   private void commandpouch$drawRadialIconPicker(
      DrawContext context,
      int mouseX,
      int mouseY,
      float delta,
      CallbackInfo callback
   ) {
      if (!this.commandpouch$isIconPickerOpen()) {
         return;
      }

      int logicalMouseX = (int)Math.round(this.toLogicalX(mouseX));
      int logicalMouseY = (int)Math.round(this.toLogicalY(mouseY));
      float scale = this.getMenuScale();
      float pivotX = this.width / 2.0F;
      float pivotY = this.height / 2.0F;
      Matrix3x2fStack matrices = context.getMatrices();
      matrices.pushMatrix();
      matrices.translate(pivotX, pivotY);
      matrices.scale(scale, scale);
      matrices.translate(-pivotX, -pivotY);

      try {
         this.commandpouch$drawIconPicker(context, logicalMouseX, logicalMouseY);
      } finally {
         matrices.popMatrix();
      }
   }

   /*
    * Picker cells are handled before the radial screen. Outside clicks close
    * only this overlay and then continue into the original handler, preserving
    * category opening, commands, favorites, controls, and organizer behavior.
    */
   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void commandpouch$handleRadialIconPickerClick(
      Click click,
      boolean doubled,
      CallbackInfoReturnable<Boolean> callback
   ) {
      double mouseX = this.toLogicalX(click.x());
      double mouseY = this.toLogicalY(click.y());
      int button = click.button();

      if (this.commandpouch$isIconPickerOpen()) {
         int[] layout = this.commandpouch$getIconPickerLayout();
         if (commandpouch$isInside(mouseX, mouseY, layout[0], layout[1], layout[2], layout[3])) {
            if (button == 0) {
               int icon = this.commandpouch$getIconAt(mouseX, mouseY, layout);
               if (icon >= 0) {
                  this.commandpouch$assignIcon(icon);
               }
            }
            callback.setReturnValue(true);
            return;
         }
      }

      int category = this.getHoveredCategoryIndex(mouseX, mouseY);
      if (button == 1
         && category >= 0
         && !this.organizerOpen
         && this.templateCommand == null) {
         if (this.commandpouch$iconPickerCategory == category) {
            this.commandpouch$closeIconPicker();
         } else {
            this.closePopup();
            this.commandpouch$iconPickerCategory = category;
            this.commandpouch$iconPickerScrollRow = 0;
         }
         callback.setReturnValue(true);
         return;
      }

      if (this.commandpouch$isIconPickerOpen()) {
         this.commandpouch$closeIconPicker();
      }
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void commandpouch$closeRadialIconPickerWithEscape(
      KeyInput input,
      CallbackInfoReturnable<Boolean> callback
   ) {
      if (this.commandpouch$isIconPickerOpen() && input.getKeycode() == 256) {
         this.commandpouch$closeIconPicker();
         callback.setReturnValue(true);
      }
   }

   @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
   private void commandpouch$scrollRadialIconPicker(
      double mouseX,
      double mouseY,
      double horizontalAmount,
      double verticalAmount,
      CallbackInfoReturnable<Boolean> callback
   ) {
      if (!this.commandpouch$isIconPickerOpen()) {
         return;
      }

      mouseX = this.toLogicalX(mouseX);
      mouseY = this.toLogicalY(mouseY);
      int[] layout = this.commandpouch$getIconPickerLayout();
      if (!commandpouch$isInside(mouseX, mouseY, layout[0], layout[1], layout[2], layout[3])) {
         return;
      }

      if (verticalAmount != 0.0) {
         int totalRows = this.commandpouch$getTotalIconRows();
         int maximum = Math.max(0, totalRows - layout[4]);
         int direction = verticalAmount < 0.0 ? 1 : -1;
         this.commandpouch$iconPickerScrollRow = Math.max(
            0,
            Math.min(maximum, this.commandpouch$iconPickerScrollRow + direction)
         );
      }
      callback.setReturnValue(true);
   }

   @Inject(method = "changeCategoryPage", at = @At("TAIL"))
   private void commandpouch$closeIconPickerAfterPageChange(
      int direction,
      CallbackInfo callback
   ) {
      this.commandpouch$closeIconPicker();
   }

   @Unique
   private void commandpouch$drawIconPicker(
      DrawContext context,
      int mouseX,
      int mouseY
   ) {
      int[] layout = this.commandpouch$getIconPickerLayout();
      int x = layout[0];
      int y = layout[1];
      int width = layout[2];
      int height = layout[3];
      int visibleRows = layout[4];
      int totalRows = this.commandpouch$getTotalIconRows();
      int maximumScrollRow = Math.max(0, totalRows - visibleRows);
      this.commandpouch$iconPickerScrollRow = Math.max(
         0,
         Math.min(maximumScrollRow, this.commandpouch$iconPickerScrollRow)
      );

      context.fill(x - 2, y - 2, x + width + 2, y + height + 2, 0xFF090A0C);
      context.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF4C5058);
      context.fill(x, y, x + width, y + height, 0xF21A1C20);
      context.drawCenteredTextWithShadow(
         this.textRenderer,
         Text.literal("Category Icon"),
         x + width / 2,
         y + 7,
         0xFFF4F4F4
      );

      String selectedIcon = this.commandpouch$getSelectedIcon();
      String hoveredName = null;
      List<String> icons = CommandPouchIconRenderer.ICON_IDS;
      for (int visibleRow = 0; visibleRow < visibleRows; visibleRow++) {
         int iconRow = this.commandpouch$iconPickerScrollRow + visibleRow;
         for (int column = 0; column < COMMANDPOUCH_ICON_COLUMNS; column++) {
            int index = iconRow * COMMANDPOUCH_ICON_COLUMNS + column;
            if (index >= icons.size()) {
               break;
            }

            int cellX = x + 6 + column * COMMANDPOUCH_ICON_CELL;
            int cellY = y + COMMANDPOUCH_PICKER_HEADER_HEIGHT
               + visibleRow * COMMANDPOUCH_ICON_CELL;
            String iconId = icons.get(index);
            boolean selected = iconId.equals(selectedIcon);
            boolean hovered = commandpouch$isInside(
               mouseX,
               mouseY,
               cellX,
               cellY,
               COMMANDPOUCH_ICON_CELL - 3,
               COMMANDPOUCH_ICON_CELL - 3
            );
            int border = selected
               ? 0xFF9FBC68
               : (hovered ? 0xFFB58C42 : 0xFF3C4047);
            int fill = selected
               ? 0xE33B4F2E
               : (hovered ? 0xE33A3327 : 0xE324272D);
            context.fill(
               cellX - 1,
               cellY - 1,
               cellX + COMMANDPOUCH_ICON_CELL - 2,
               cellY + COMMANDPOUCH_ICON_CELL - 2,
               border
            );
            context.fill(
               cellX,
               cellY,
               cellX + COMMANDPOUCH_ICON_CELL - 3,
               cellY + COMMANDPOUCH_ICON_CELL - 3,
               fill
            );
            this.commandpouch$drawIconChoice(
               context,
               iconId,
               cellX + 13,
               cellY + 13
            );
            if (hovered) {
               hoveredName = CommandPouchIconRenderer.displayName(iconId);
            }
         }
      }

      String footer = hoveredName == null
         ? CommandPouchIconRenderer.displayName(selectedIcon)
         : hoveredName;
      context.drawCenteredTextWithShadow(
         this.textRenderer,
         Text.literal(footer),
         x + width / 2,
         y + height - 13,
         0xFFD6D8DC
      );

      if (maximumScrollRow > 0) {
         int top = y + COMMANDPOUCH_PICKER_HEADER_HEIGHT;
         int bottom = top + visibleRows * COMMANDPOUCH_ICON_CELL - 3;
         this.commandpouch$drawScrollBar(
            context,
            x + width - 4,
            top,
            bottom,
            totalRows,
            visibleRows,
            this.commandpouch$iconPickerScrollRow
         );
      }
   }

   @Unique
   private void commandpouch$drawIconChoice(
      DrawContext context,
      String iconId,
      int centerX,
      int centerY
   ) {
      if ("auto".equals(iconId)) {
         context.drawCenteredTextWithShadow(
            this.textRenderer,
            Text.literal("A"),
            centerX,
            centerY - 4,
            0xFFFFE0A0
         );
      } else {
         CommandPouchIconRenderer.draw(context, iconId, centerX, centerY);
      }
   }

   @Unique
   private void commandpouch$drawScrollBar(
      DrawContext context,
      int x,
      int top,
      int bottom,
      int totalRows,
      int visibleRows,
      int scrollRow
   ) {
      int height = bottom - top;
      int thumbHeight = Math.max(
         10,
         height * visibleRows / Math.max(1, totalRows)
      );
      thumbHeight = Math.min(height, thumbHeight);
      int travel = height - thumbHeight;
      int maximumScrollRow = Math.max(0, totalRows - visibleRows);
      int thumbY = top + (maximumScrollRow == 0
         ? 0
         : travel * scrollRow / maximumScrollRow);
      context.fill(x, top, x + 2, bottom, 0xFF111318);
      context.fill(x, thumbY, x + 2, thumbY + thumbHeight, 0xFF777D86);
   }

   /*
    * Layout is computed in the radial screen's logical coordinates. Match the
    * existing command popup rule: left slices prefer the left side and every
    * other slice prefers the right. Only the opposite side is a fallback, so
    * the icon picker can never move underneath the wheel or bottom controls.
    */
   @Unique
   private int[] commandpouch$getIconPickerLayout() {
      int totalRows = Math.max(1, this.commandpouch$getTotalIconRows());
      int logicalTop = this.getLogicalTop() + COMMANDPOUCH_PICKER_MARGIN;
      int logicalBottom = this.getLogicalBottom() - COMMANDPOUCH_PICKER_MARGIN;
      int availableHeight = Math.max(1, logicalBottom - logicalTop);
      int rowsThatFit = Math.max(
         1,
         (availableHeight
            - COMMANDPOUCH_PICKER_HEADER_HEIGHT
            - COMMANDPOUCH_PICKER_FOOTER_HEIGHT)
            / COMMANDPOUCH_ICON_CELL
      );
      int visibleRows = Math.min(
         totalRows,
         Math.min(COMMANDPOUCH_MAX_VISIBLE_ICON_ROWS, rowsThatFit)
      );
      int width = COMMANDPOUCH_ICON_COLUMNS * COMMANDPOUCH_ICON_CELL + 12;
      int height = COMMANDPOUCH_PICKER_HEADER_HEIGHT
         + visibleRows * COMMANDPOUCH_ICON_CELL
         + COMMANDPOUCH_PICKER_FOOTER_HEIGHT;

      int centerX = this.getWheelCenterX();
      int outer = this.getWheelOuterRadius();
      int local = Math.max(
         0,
         Math.min(
            COMMANDPOUCH_PAGE_SIZE - 1,
            this.commandpouch$iconPickerCategory
               - this.categoryPage * COMMANDPOUCH_PAGE_SIZE
         )
      );
      int[] anchor = this.getSlotPoint(
         local,
         (this.getWheelInnerRadius() + outer) / 2
      );

      int rightX = centerX + outer + 41;
      int leftX = centerX - outer - width - 13;
      int sideY = anchor[1] - height / 2;

      int logicalLeft = this.getLogicalLeft() + COMMANDPOUCH_PICKER_MARGIN;
      int logicalRight = this.getLogicalRight() - COMMANDPOUCH_PICKER_MARGIN;
      boolean prefersRight = anchor[0] >= centerX - 18;
      boolean rightFits = rightX + width <= logicalRight;
      boolean leftFits = leftX >= logicalLeft;
      boolean useRight;
      if ((prefersRight && rightFits) || (!leftFits && rightFits)) {
         useRight = true;
      } else if ((!prefersRight && leftFits) || (!rightFits && leftFits)) {
         useRight = false;
      } else {
         int rightRoom = logicalRight - (centerX + outer + 41);
         int leftRoom = centerX - outer - 13 - logicalLeft;
         useRight = rightRoom >= leftRoom;
      }

      int x = useRight ? rightX : leftX;
      int y = sideY;
      x = Math.max(logicalLeft, Math.min(logicalRight - width, x));
      y = Math.max(logicalTop, Math.min(logicalBottom - height, y));
      return new int[]{x, y, width, height, visibleRows};
   }

   @Unique
   private int commandpouch$getIconAt(
      double mouseX,
      double mouseY,
      int[] layout
   ) {
      int gridX = layout[0] + 6;
      int gridY = layout[1] + COMMANDPOUCH_PICKER_HEADER_HEIGHT;
      int localX = (int)(mouseX - gridX);
      int localY = (int)(mouseY - gridY);
      if (localX < 0 || localY < 0) {
         return -1;
      }
      int column = localX / COMMANDPOUCH_ICON_CELL;
      int visibleRow = localY / COMMANDPOUCH_ICON_CELL;
      int withinX = localX % COMMANDPOUCH_ICON_CELL;
      int withinY = localY % COMMANDPOUCH_ICON_CELL;
      if (column < 0
         || column >= COMMANDPOUCH_ICON_COLUMNS
         || visibleRow < 0
         || visibleRow >= layout[4]
         || withinX >= COMMANDPOUCH_ICON_CELL - 3
         || withinY >= COMMANDPOUCH_ICON_CELL - 3) {
         return -1;
      }
      int index = (this.commandpouch$iconPickerScrollRow + visibleRow)
         * COMMANDPOUCH_ICON_COLUMNS + column;
      return index < CommandPouchIconRenderer.ICON_IDS.size() ? index : -1;
   }

   @Unique
   private void commandpouch$assignIcon(int iconIndex) {
      List<CommandPouchConfig.Category> categories =
         CommandPouchConfig.get().categories;
      if (iconIndex < 0
         || iconIndex >= CommandPouchIconRenderer.ICON_IDS.size()
         || this.commandpouch$iconPickerCategory < 0
         || this.commandpouch$iconPickerCategory >= categories.size()) {
         this.commandpouch$closeIconPicker();
         return;
      }

      CommandPouchConfig.Category category =
         categories.get(this.commandpouch$iconPickerCategory);
      if (category != null && category.name != null) {
         // setIcon sanitizes the identifier and writes the existing icon
         // properties configuration immediately.
         CommandPouchCategoryIcons.setIcon(
            category.name,
            CommandPouchIconRenderer.ICON_IDS.get(iconIndex)
         );
      }
      this.commandpouch$closeIconPicker();
   }

   @Unique
   private String commandpouch$getSelectedIcon() {
      List<CommandPouchConfig.Category> categories =
         CommandPouchConfig.get().categories;
      if (this.commandpouch$iconPickerCategory < 0
         || this.commandpouch$iconPickerCategory >= categories.size()) {
         return "auto";
      }
      CommandPouchConfig.Category category =
         categories.get(this.commandpouch$iconPickerCategory);
      return category == null
         ? "auto"
         : CommandPouchCategoryIcons.getIcon(category.name);
   }

   @Unique
   private boolean commandpouch$isIconPickerOpen() {
      List<CommandPouchConfig.Category> categories =
         CommandPouchConfig.get().categories;
      if (this.commandpouch$iconPickerCategory < 0
         || this.commandpouch$iconPickerCategory >= categories.size()
         || this.commandpouch$iconPickerCategory / COMMANDPOUCH_PAGE_SIZE
            != this.categoryPage
         || CommandPouchIconRenderer.ICON_IDS.isEmpty()) {
         this.commandpouch$closeIconPicker();
         return false;
      }
      return true;
   }

   @Unique
   private int commandpouch$getTotalIconRows() {
      return (CommandPouchIconRenderer.ICON_IDS.size()
         + COMMANDPOUCH_ICON_COLUMNS - 1) / COMMANDPOUCH_ICON_COLUMNS;
   }

   @Unique
   private void commandpouch$closeIconPicker() {
      this.commandpouch$iconPickerCategory = -1;
      this.commandpouch$iconPickerScrollRow = 0;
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
