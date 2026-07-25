package com.kodari.commandpouch;

import java.util.List;

/**
 * Small build-time validation for the command prefixes sent to Brigadier.
 * A live server is still required to validate server-owned suggestion values.
 */
public final class CommandPouchTemplateValueSuggestionsValidation {
   private CommandPouchTemplateValueSuggestionsValidation() {
   }

   public static void main(String[] arguments) {
      expect(
         "give ",
         partial(
            "/give {item=minecraft:diamond}",
            0,
            field(
               "{item=minecraft:diamond}",
               "Item",
               ""
            )
         )
      );
      expect(
         "example chosen ",
         partial(
            "/example {choice=chosen} {next}",
            1,
            field("{choice=chosen}", "Choice", ""),
            field("{next}", "Next", "")
         )
      );
      expect(
         "give @s minecraft:apple ",
         partial(
            "/give {target=@s} {item=minecraft:diamond} {count=1}",
            2,
            field("{target=@s}", "Target", ""),
            field(
               "{item=minecraft:diamond}",
               "Item",
               "minecraft:apple"
            ),
            field("{count=1}", "Count", "")
         )
      );
      expect(
         "time set ",
         partial(
            "/time set {time=day}",
            0,
            field("{time=day}", "Time", "")
         )
      );
      expect(
         "minecraft:diamond",
         CommandPouchTemplateValueSuggestions.getPlaceholderHint(
            "{item=minecraft:diamond}",
            "Item",
            "/give {item=minecraft:diamond}"
         )
      );
      expect(
         "minecraft:zombie",
         CommandPouchTemplateValueSuggestions.getPlaceholderHint(
            "{entity}",
            "Entity",
            "/summon {entity}"
         )
      );
      expect(
         "",
         CommandPouchTemplateValueSuggestions.getPlaceholderHint(
            "{value}",
            "Value",
            "/example {value}"
         )
      );
      expect(
         "playsound minecraft:",
         partial(
            "/playsound {sound} {source=master} {targets=@s}",
            0,
            field("{sound}", "Sound", "minecraft:"),
            field("{source=master}", "Source", "master"),
            field("{targets=@s}", "Targets", "@s")
         )
      );
      expect(
         "playsound minecraft:entity.player.levelup m",
         partial(
            "/playsound {sound} {source} {targets=@s}",
            1,
            field("{sound}", "Sound", ""),
            field("{source}", "Source", "m"),
            field("{targets=@s}", "Targets", "@s")
         )
      );
      expect(
         "give @s minecraft:",
         partial(
            "/give {targets} {item} {count=1}",
            1,
            field("{targets}", "Targets", "@s"),
            field("{item}", "Item", "minecraft:"),
            field("{count=1}", "Count", "1")
         )
      );
      expect(
         "give Alex minecraft:",
         partial(
            "/give {targets} {item} {count=1}",
            1,
            field("{targets}", "Targets", "Alex"),
            field("{item}", "Item", "minecraft:"),
            field("{count=1}", "Count", "1")
         )
      );
      expect(
         "summon minecraft:",
         partial(
            "/summon {entity} {position=~ ~ ~}",
            0,
            field("{entity}", "Entity", "minecraft:"),
            field("{position=~ ~ ~}", "Position", "~ ~ ~")
         )
      );
      expect(
         "effect give @s minecraft:",
         partial(
            "/effect give {targets} {effect} {seconds=30}",
            1,
            field("{targets}", "Targets", "@s"),
            field("{effect}", "Effect", "minecraft:"),
            field("{seconds=30}", "Seconds", "30")
         )
      );
      expect(
         "particle minecraft:",
         partial(
            "/particle {particle} {position=~ ~ ~}",
            0,
            field("{particle}", "Particle", "minecraft:"),
            field("{position=~ ~ ~}", "Position", "~ ~ ~")
         )
      );
      expect(
         "setblock ~ ~ ~ minecraft:",
         partial(
            "/setblock {position} {block}",
            1,
            field("{position}", "Position", ""),
            field("{block}", "Block", "minecraft:")
         )
      );
      expect(
         "fill ~ ~ ~ ~ ~ ~ minecraft:",
         partial(
            "/fill {from} {to} {block}",
            2,
            field("{from}", "Position From", ""),
            field("{to}", "Position To", ""),
            field("{block}", "Block", "minecraft:")
         )
      );
      expect(
         "gamemode cr",
         partial(
            "/gamemode {mode} {player=@s}",
            0,
            field("{mode}", "Mode", "cr"),
            field("{player=@s}", "Player", "@s")
         )
      );
      expect(
         "execute as @s run say",
         partial(
            "/execute as {target} run {command}",
            1,
            field("{target}", "Target", ""),
            field("{command}", "Command", "say")
         )
      );

      List<String> oldPlaysoundFallback =
         CommandPouchTemplateValueSuggestions.getFallbackSuggestions(
            "Id",
            "minecraft:",
            null,
            "playsound minecraft:"
         );
      require(
         oldPlaysoundFallback.contains("minecraft:entity.player.levelup"),
         "Old generic playsound fields must use sound fallback values"
      );
      require(
         oldPlaysoundFallback.stream().noneMatch(
            value -> value.equals("minecraft:stone")
               || value.startsWith("minecraft:stone_")
         ),
         "Playsound fallback leaked item/block IDs"
      );

      List<String> sounds = fallback(
         "Sound",
         "",
         "playsound "
      );
      containsAll(
         sounds,
         "minecraft:entity.player.levelup",
         "minecraft:block.note_block.pling"
      );
      containsNone(
         sounds,
         "minecraft:diamond",
         "minecraft:stone",
         "minecraft:zombie",
         "minecraft:speed",
         "minecraft:flame"
      );

      List<String> soundSources = fallback(
         "Source",
         "",
         "playsound minecraft:entity.player.levelup "
      );
      containsAll(
         soundSources,
         "master", "music", "record", "weather", "block", "hostile",
         "neutral", "player", "ambient", "voice", "ui"
      );
      containsNone(
         soundSources,
         "minecraft:stone",
         "minecraft:entity.player.levelup"
      );

      List<String> items = fallback("Item", "", "give @s ");
      containsAll(
         items,
         "minecraft:diamond",
         "minecraft:stone",
         "minecraft:apple"
      );
      containsNone(
         items,
         "minecraft:zombie",
         "minecraft:speed",
         "minecraft:flame",
         "minecraft:entity.player.levelup"
      );

      List<String> entities = fallback("Entity", "", "summon ");
      containsAll(
         entities,
         "minecraft:zombie",
         "minecraft:skeleton",
         "minecraft:creeper"
      );
      containsNone(
         entities,
         "minecraft:diamond",
         "minecraft:speed",
         "minecraft:flame",
         "minecraft:entity.player.levelup"
      );

      List<String> effects = fallback(
         "Effect",
         "",
         "effect give @s "
      );
      containsAll(
         effects,
         "minecraft:speed",
         "minecraft:strength",
         "minecraft:regeneration"
      );
      containsNone(
         effects,
         "minecraft:diamond",
         "minecraft:zombie",
         "minecraft:flame",
         "minecraft:entity.player.levelup"
      );

      List<String> particles = fallback("Particle", "", "particle ");
      containsAll(
         particles,
         "minecraft:happy_villager",
         "minecraft:flame",
         "minecraft:smoke"
      );
      containsNone(
         particles,
         "minecraft:diamond",
         "minecraft:zombie",
         "minecraft:speed",
         "minecraft:entity.player.levelup"
      );

      List<String> blocks = fallback(
         "Block",
         "",
         "setblock ~ ~ ~ "
      );
      containsAll(
         blocks,
         "minecraft:stone",
         "minecraft:dirt",
         "minecraft:oak_planks"
      );
      containsNone(
         blocks,
         "minecraft:diamond",
         "minecraft:apple",
         "minecraft:zombie",
         "minecraft:speed",
         "minecraft:entity.player.levelup"
      );

      List<String> playerTargets = fallback(
         "Targets",
         "",
         "playsound minecraft:entity.player.levelup master "
      );
      containsAll(playerTargets, "@s", "@p", "@a", "@r");
      containsNone(playerTargets, "@e", "@n");

      List<String> entityTargets = fallback(
         "Targets",
         "",
         "kill "
      );
      containsAll(
         entityTargets,
         "@s", "@p", "@a", "@e", "@r", "@n"
      );
   }

   private static String partial(
      String template,
      int focused,
      CommandPouchTemplateValueSuggestions.TemplateArgument... fields
   ) {
      return CommandPouchTemplateValueSuggestions.buildPartialCommand(
         template,
         List.of(fields),
         focused
      );
   }

   private static CommandPouchTemplateValueSuggestions.TemplateArgument field(
      String token,
      String name,
      String value
   ) {
      return new CommandPouchTemplateValueSuggestions.TemplateArgument(
         token,
         name,
         value
      );
   }

   private static List<String> fallback(
      String fieldName,
      String typed,
      String partialCommand
   ) {
      return CommandPouchTemplateValueSuggestions.getFallbackSuggestions(
         fieldName,
         typed,
         null,
         partialCommand
      );
   }

   private static void containsAll(
      List<String> actual,
      String... expected
   ) {
      for (String value : expected) {
         require(
            actual.contains(value),
            "Expected fallback to contain <" + value + "> but got " + actual
         );
      }
   }

   private static void containsNone(
      List<String> actual,
      String... forbidden
   ) {
      for (String value : forbidden) {
         require(
            !actual.contains(value),
            "Fallback contained unrelated <" + value + ">: " + actual
         );
      }
   }

   private static void expect(String expected, String actual) {
      require(
         expected.equals(actual),
         "Expected <" + expected + "> but got <" + actual + ">"
      );
   }

   private static void require(boolean condition, String message) {
      if (!condition) {
         throw new AssertionError(message);
      }
   }
}
