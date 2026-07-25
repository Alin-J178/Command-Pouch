package com.kodari.commandpouch.mixin;

import com.kodari.commandpouch.CommandPouchConfig;
import com.kodari.commandpouch.CommandPouchScreen;
import com.kodari.commandpouch.CommandPouchTemplateValueSuggestions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Supplies cached semantic values to the radial template editor while retaining
 * its original field widgets, popup renderer, click handling, and keyboard UI.
 */
@Mixin(CommandPouchScreen.class)
abstract class CommandPouchTemplateAutocompleteMixin extends Screen {
   @Unique
   private static final int COMMANDPOUCH_PAGE_SIZE = 6;

   @Unique
   private static final int COMMANDPOUCH_MAX_VISIBLE_SUGGESTIONS = 6;

   @Unique
   private static final int COMMANDPOUCH_SUGGESTION_ROW_HEIGHT = 18;

   @Unique
   private static final int COMMANDPOUCH_TEMPLATE_TEXT_WIDTH = 190;

   @Shadow
   private CommandPouchConfig.CommandButton templateCommand;

   @Shadow
   @Final
   private List<?> templateFields;

   @Shadow
   @Final
   private List<String> templateSuggestions;

   @Shadow
   private int focusedTemplateField;

   @Shadow
   private int selectedSuggestion;

   @Shadow
   private int suggestionRequestVersion;

   @Shadow
   private int selectedCategory;

   @Shadow
   private boolean favoritesSelected;

   @Shadow
   private int categoryPage;

   @Unique
   private int commandpouch$templateTextDrawIndex;

   protected CommandPouchTemplateAutocompleteMixin(Text title) {
      super(title);
   }

   @Shadow
   private void acceptSelectedSuggestion() {
      throw new AssertionError();
   }

   @Shadow
   private double toLogicalX(double screenX) {
      throw new AssertionError();
   }

   @Shadow
   private double toLogicalY(double screenY) {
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
   private int[] getSlotPoint(int local, int radius) {
      throw new AssertionError();
   }

   @Shadow
   private static String trimToWidth(String value, int width) {
      throw new AssertionError();
   }

   /**
    * The recovered parser constructs each field with the text after '='.
    * Clear that editable value before the first completion request. The token
    * still retains the example for ghost text and internal Brigadier context.
    */
   @Inject(
      method = "beginTemplate",
      at = @At(
         value = "INVOKE",
         target = "Lcom/kodari/commandpouch/CommandPouchScreen;"
            + "updateTemplateSuggestions()V"
      )
   )
   private void commandpouch$startTemplateFieldsEmpty(
      CommandPouchConfig.CommandButton command,
      CallbackInfo callback
   ) {
      for (Object value : this.templateFields) {
         if (value instanceof CommandPouchTemplateFieldAccessor field) {
            field.commandpouch$setValue("");
         }
      }
   }

   @Inject(method = "drawTemplatePopup", at = @At("HEAD"))
   private void commandpouch$beginHintRenderPass(CallbackInfo callback) {
      this.commandpouch$templateTextDrawIndex = 0;
   }

   /**
    * Reuses the existing field text draw call so the popup layout, box sizes,
    * borders, font, scaling, and suggestion overlay remain unchanged. Only the
    * generic empty marker is replaced with non-editable semantic ghost text.
    */
   @Redirect(
      method = "drawTemplatePopup",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/DrawContext;"
            + "drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;"
            + "Lnet/minecraft/text/Text;III)V"
      )
   )
   private void commandpouch$drawTemplateHint(
      DrawContext context,
      TextRenderer renderer,
      Text text,
      int x,
      int y,
      int color
   ) {
      int drawIndex = this.commandpouch$templateTextDrawIndex++;
      /*
       * drawTemplatePopup emits one title call, then a label/value pair for
       * each field. Nested button/suggestion methods are separate targets and
       * are not redirected here.
       */
      if (drawIndex > 0 && drawIndex % 2 == 0) {
         int fieldIndex = drawIndex / 2 - 1;
         if (fieldIndex >= this.templateFields.size()) {
            context.drawTextWithShadow(renderer, text, x, y, color);
            return;
         }
         Object value = this.templateFields.get(fieldIndex);
         if (value instanceof CommandPouchTemplateFieldAccessor field
            && field.commandpouch$getValue().isEmpty()) {
            String hint =
               CommandPouchTemplateValueSuggestions.getPlaceholderHint(
                  field.commandpouch$getToken(),
                  field.commandpouch$getName(),
                  this.templateCommand == null
                     ? ""
                     : this.templateCommand.command
            );
            if (!hint.isEmpty()) {
               String rendered = hint
                  + (fieldIndex == this.focusedTemplateField ? "_" : "");
               text = Text.literal(
                  trimToWidth(
                     rendered,
                     COMMANDPOUCH_TEMPLATE_TEXT_WIDTH
                  )
               );
               color = 0xFF737983;
            }
         }
      }
      context.drawTextWithShadow(renderer, text, x, y, color);
   }

   /**
    * Replaces the recovered reflective completion path with the mapped API used
    * by Minecraft chat. Registry/provider fallbacks are applied only when the
    * live request cannot supply a result; they are never merged into Brigadier's
    * authoritative list.
    */
   @Inject(
      method = "updateTemplateSuggestions",
      at = @At("HEAD"),
      cancellable = true
   )
   private void commandpouch$requestContextSuggestions(CallbackInfo callback) {
      callback.cancel();
      this.templateSuggestions.clear();
      this.selectedSuggestion = 0;
      int requestVersion = ++this.suggestionRequestVersion;

      CommandPouchTemplateFieldAccessor field =
         this.commandpouch$getFocusedTemplateField();
      if (field == null || this.templateCommand == null) {
         return;
      }

      MinecraftClient client = MinecraftClient.getInstance();
      CommandPouchTemplateValueSuggestions.refreshCache(client);
      List<CommandPouchTemplateValueSuggestions.TemplateArgument> arguments =
         new ArrayList<>(this.templateFields.size());
      for (Object value : this.templateFields) {
         if (!(value instanceof CommandPouchTemplateFieldAccessor accessor)) {
            return;
         }
         arguments.add(
            new CommandPouchTemplateValueSuggestions.TemplateArgument(
               accessor.commandpouch$getToken(),
               accessor.commandpouch$getName(),
               accessor.commandpouch$getValue()
            )
         );
      }

      String typed = field.commandpouch$getValue().trim();
      String partialCommand =
         CommandPouchTemplateValueSuggestions.buildPartialCommand(
            this.templateCommand.command,
            arguments,
            this.focusedTemplateField
         );
      int requestedField = this.focusedTemplateField;
      CommandPouchConfig.CommandButton requestedCommand = this.templateCommand;
      Optional<CompletableFuture<List<String>>> request =
         CommandPouchTemplateValueSuggestions.getBrigadierSuggestions(
            client,
            partialCommand
         );
      if (request.isEmpty()) {
         this.commandpouch$applyFallbackSuggestions(
            requestVersion,
            requestedField,
            requestedCommand,
            field.commandpouch$getName(),
            typed,
            partialCommand
         );
         return;
      }

      /*
       * Registry-backed Brigadier arguments can complete asynchronously. Never
       * block the render thread; stale callbacks are discarded using the same
       * request-version discipline as the original editor.
       */
      request.get().whenComplete((suggestions, failure) ->
         client.execute(() -> {
            if (!this.commandpouch$isCurrentRequest(
               requestVersion,
               requestedField,
               requestedCommand,
               typed
            )) {
               return;
            }
            if (failure != null || suggestions == null) {
               this.commandpouch$applyFallbackSuggestions(
                  requestVersion,
                  requestedField,
                  requestedCommand,
                  field.commandpouch$getName(),
                  typed,
                  partialCommand
               );
            } else {
               /*
                * A successful empty list is authoritative. Falling back here
                * would invent values that chat correctly suppresses after an
                * invalid or context-restricting earlier argument.
                */
               this.commandpouch$replaceSuggestions(suggestions);
            }
         })
      );
   }

   @Unique
   private void commandpouch$applyFallbackSuggestions(
      int requestVersion,
      int requestedField,
      CommandPouchConfig.CommandButton requestedCommand,
      String fieldName,
      String typed,
      String partialCommand
   ) {
      if (!this.commandpouch$isCurrentRequest(
         requestVersion,
         requestedField,
         requestedCommand,
         typed
      )) {
         return;
      }
      this.commandpouch$replaceSuggestions(
         CommandPouchTemplateValueSuggestions.getFallbackSuggestions(
            fieldName,
            typed,
            MinecraftClient.getInstance(),
            partialCommand
         )
      );
   }

   @Unique
   private boolean commandpouch$isCurrentRequest(
      int requestVersion,
      int requestedField,
      CommandPouchConfig.CommandButton requestedCommand,
      String requestedTyped
   ) {
      if (requestVersion != this.suggestionRequestVersion
         || requestedCommand != this.templateCommand
         || requestedField != this.focusedTemplateField) {
         return false;
      }
      CommandPouchTemplateFieldAccessor current =
         this.commandpouch$getFocusedTemplateField();
      return current != null
         && current.commandpouch$getValue().trim().equals(requestedTyped);
   }

   @Unique
   private void commandpouch$replaceSuggestions(List<String> suggestions) {
      LinkedHashSet<String> unique = new LinkedHashSet<>();
      for (String suggestion : suggestions) {
         if (suggestion != null && !suggestion.isBlank()) {
            unique.add(suggestion);
         }
         if (unique.size() >= 200) {
            break;
         }
      }
      this.templateSuggestions.clear();
      this.templateSuggestions.addAll(unique);
      this.selectedSuggestion = Math.max(
         0,
         Math.min(
            this.selectedSuggestion,
            Math.max(0, this.templateSuggestions.size() - 1)
         )
      );
   }

   /*
    * Enter accepts the selected row. Escape dismisses only the suggestion list;
    * a second Escape retains the screen's existing template-cancel behavior.
    */
   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void commandpouch$handleSuggestionKeys(
      KeyInput input,
      CallbackInfoReturnable<Boolean> callback
   ) {
      if (this.templateCommand == null || this.templateSuggestions.isEmpty()) {
         return;
      }

      int keyCode = input.getKeycode();
      if (keyCode == 256) {
         this.templateSuggestions.clear();
         this.selectedSuggestion = 0;
         this.suggestionRequestVersion++;
         callback.setReturnValue(true);
      } else if (keyCode == 257 || keyCode == 335) {
         this.acceptSelectedSuggestion();
         callback.setReturnValue(true);
      }
   }

   /**
    * The recovered editor places suggestions inside the template panel and may
    * move them above the focused text box when space is tight. That covers the
    * field the player is currently editing. Keep the original list renderer and
    * input handling, but move the shared SuggestionLayout outside the template
    * panel so rendering, hovering, clicking, and scrolling all use one position.
    */
   @ModifyArgs(
      method = "getSuggestionLayout",
      at = @At(
         value = "INVOKE",
         target = "Lcom/kodari/commandpouch/CommandPouchScreen$SuggestionLayout;"
            + "<init>(IIIIIII)V"
      )
   )
   private void commandpouch$placeSuggestionsOutsidePopup(Args args) {
      int width = args.get(2);
      int height = args.get(3);
      int[] position = this.commandpouch$getExternalSuggestionPosition(
         width,
         height
      );
      args.set(0, position[0]);
      args.set(1, position[1]);
   }

   /*
    * The original popup window follows selectedSuggestion. Moving that selection
    * with the wheel scrolls arbitrarily long lists without replacing or restyling
    * the popup renderer.
    */
   @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
   private void commandpouch$scrollTemplateSuggestions(
      double mouseX,
      double mouseY,
      double horizontalAmount,
      double verticalAmount,
      CallbackInfoReturnable<Boolean> callback
   ) {
      if (this.templateCommand == null || this.templateSuggestions.isEmpty()) {
         return;
      }

      mouseX = this.toLogicalX(mouseX);
      mouseY = this.toLogicalY(mouseY);
      int[] bounds = this.commandpouch$getSuggestionBounds();
      if (!commandpouch$isInside(
         mouseX,
         mouseY,
         bounds[0],
         bounds[1],
         bounds[2],
         bounds[3]
      )) {
         return;
      }

      if (verticalAmount != 0.0) {
         int direction = verticalAmount < 0.0 ? 1 : -1;
         this.selectedSuggestion = Math.max(
            0,
            Math.min(
               this.templateSuggestions.size() - 1,
               this.selectedSuggestion + direction
            )
         );
      }
      callback.setReturnValue(true);
   }

   @Unique
   private CommandPouchTemplateFieldAccessor commandpouch$getFocusedTemplateField() {
      if (this.focusedTemplateField < 0
         || this.focusedTemplateField >= this.templateFields.size()) {
         return null;
      }
      Object field = this.templateFields.get(this.focusedTemplateField);
      return field instanceof CommandPouchTemplateFieldAccessor accessor
         ? accessor
         : null;
   }

   /**
    * Mirrors the already-inspected private popup geometry exactly so the wheel
    * hitbox matches the unchanged rendered suggestion list at every menu scale.
    */
   @Unique
   private int[] commandpouch$getSuggestionBounds() {
      int visible = Math.min(
         COMMANDPOUCH_MAX_VISIBLE_SUGGESTIONS,
         this.templateSuggestions.size()
      );
      int suggestionWidth = 216 - 16;
      int suggestionHeight =
         visible * COMMANDPOUCH_SUGGESTION_ROW_HEIGHT + 2;
      int[] position = this.commandpouch$getExternalSuggestionPosition(
         suggestionWidth,
         suggestionHeight
      );
      return new int[]{
         position[0],
         position[1],
         suggestionWidth,
         suggestionHeight
      };
   }

   /**
    * Places the list above the complete template window when possible, then
    * below it. On very short screens it falls back beside the panel. It never
    * overlaps any template input field or the Back/Run buttons.
    */
   @Unique
   private int[] commandpouch$getExternalSuggestionPosition(
      int suggestionWidth,
      int suggestionHeight
   ) {
      int popupWidth = 216;
      int popupHeight = 24 + this.templateFields.size() * 39 + 34;
      int anchorX = this.getWheelCenterX();
      int anchorY = this.getWheelCenterY();
      if (!this.favoritesSelected && this.selectedCategory >= 0) {
         int local = this.selectedCategory
            - this.categoryPage * COMMANDPOUCH_PAGE_SIZE;
         if (local >= 0 && local < COMMANDPOUCH_PAGE_SIZE) {
            int[] point = this.getSlotPoint(
               local,
               (this.getWheelInnerRadius() + this.getWheelOuterRadius()) / 2
            );
            anchorX = point[0];
            anchorY = point[1];
         }
      }

      boolean onRight = anchorX >= this.getWheelCenterX() - 18;
      int popupX = onRight
         ? this.getWheelCenterX() + this.getWheelOuterRadius() + 13
         : this.getWheelCenterX() - this.getWheelOuterRadius()
            - popupWidth - 13;
      int popupY = anchorY - 14;
      popupY = Math.max(
         this.getLogicalTop() + 8,
         Math.min(this.getLogicalBottom() - popupHeight - 8, popupY)
      );
      popupX = Math.max(
         this.getLogicalLeft() + 8,
         Math.min(this.getLogicalRight() - popupWidth - 8, popupX)
      );

      int margin = 4;
      int x = popupX + 8;
      int aboveY = popupY - suggestionHeight - margin;
      int belowY = popupY + popupHeight + margin;
      int y;
      if (aboveY >= this.getLogicalTop() + 8) {
         y = aboveY;
      } else if (belowY + suggestionHeight <= this.getLogicalBottom() - 8) {
         y = belowY;
      } else {
         int leftX = popupX - suggestionWidth - margin;
         int rightX = popupX + popupWidth + margin;
         if (leftX >= this.getLogicalLeft() + 8) {
            x = leftX;
         } else if (rightX + suggestionWidth <= this.getLogicalRight() - 8) {
            x = rightX;
         } else {
            x = Math.max(
               this.getLogicalLeft() + 8,
               Math.min(
                  this.getLogicalRight() - suggestionWidth - 8,
                  x
               )
            );
         }
         y = Math.max(
            this.getLogicalTop() + 8,
            Math.min(
               this.getLogicalBottom() - suggestionHeight - 8,
               popupY
            )
         );
      }

      return new int[]{x, y};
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
