package com.kodari.commandpouch.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Typed access to the recovered screen's private template-field model.
 */
@Mixin(
   targets = "com.kodari.commandpouch.CommandPouchScreen$TemplateField",
   remap = false
)
interface CommandPouchTemplateFieldAccessor {
   @Accessor("token")
   String commandpouch$getToken();

   @Accessor("name")
   String commandpouch$getName();

   @Accessor("value")
   String commandpouch$getValue();

   @Accessor("value")
   void commandpouch$setValue(String value);
}
