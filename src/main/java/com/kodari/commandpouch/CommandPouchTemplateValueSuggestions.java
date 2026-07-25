package com.kodari.commandpouch;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.suggestion.Suggestion;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommandSource;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * Extensible provider layer for values entered into command-template fields.
 *
 * <p>The Brigadier-backed provider is authoritative because only the live
 * command path knows the exact argument type and server-visible values. Cached
 * registry providers run only if Brigadier is unavailable or fails; hardcoded
 * values are the final fallback. Add a new {@link ProviderRule}
 * instead of adding field-name cases to the screen mixin.</p>
 */
public final class CommandPouchTemplateValueSuggestions {
   private static final String ENTITY = "entity";
   private static final String BIOME = "biome";
   private static final String DIMENSION = "dimension";
   private static final String ITEM = "item";
   private static final String BLOCK = "block";
   private static final String EFFECT = "effect";
   private static final String PARTICLE = "particle";
   private static final String SOUND = "sound";
   private static final String STRUCTURE = "structure";
   private static final String ENCHANTMENT = "enchantment";
   private static final String RECIPE = "recipe";

   private static final Map<String, List<String>> FALLBACKS = Map.ofEntries(
      Map.entry(ENTITY, List.of(
         "minecraft:zombie", "minecraft:skeleton", "minecraft:creeper",
         "minecraft:pig", "minecraft:cow"
      )),
      Map.entry(BIOME, List.of(
         "minecraft:plains", "minecraft:forest", "minecraft:desert"
      )),
      Map.entry(DIMENSION, List.of(
         "overworld", "the_nether", "the_end",
         "minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"
      )),
      Map.entry(ITEM, List.of(
         "minecraft:diamond", "minecraft:stone", "minecraft:apple"
      )),
      Map.entry(BLOCK, List.of(
         "minecraft:stone", "minecraft:dirt", "minecraft:oak_planks"
      )),
      Map.entry(EFFECT, List.of(
         "minecraft:speed", "minecraft:strength", "minecraft:regeneration"
      )),
      Map.entry(PARTICLE, List.of(
         "minecraft:happy_villager", "minecraft:flame", "minecraft:smoke"
      )),
      Map.entry(SOUND, List.of(
         "minecraft:entity.player.levelup", "minecraft:block.note_block.pling"
      )),
      Map.entry(STRUCTURE, List.of(
         "minecraft:village_plains", "minecraft:stronghold"
      )),
      Map.entry(ENCHANTMENT, List.of(
         "minecraft:sharpness", "minecraft:efficiency", "minecraft:unbreaking"
      )),
      Map.entry(RECIPE, List.of(
         "minecraft:crafting_table", "minecraft:chest"
      ))
   );

   private static final List<ProviderRule> PROVIDERS = List.of(
      /*
       * Contextual rules also support templates saved by older releases, where
       * registry arguments were flattened to a generic field named "id".
       */
      registryRule(
         context -> isAmbiguousResourceName(context.fieldName())
            && commandRoot(context.partialCommand()).equals("playsound"),
         SOUND
      ),
      registryRule(
         context -> isAmbiguousResourceName(context.fieldName())
            && commandRoot(context.partialCommand()).equals("give"),
         ITEM
      ),
      registryRule(
         context -> isAmbiguousResourceName(context.fieldName())
            && commandRoot(context.partialCommand()).equals("summon"),
         ENTITY
      ),
      registryRule(
         context -> isAmbiguousResourceName(context.fieldName())
            && commandRoot(context.partialCommand()).equals("effect"),
         EFFECT
      ),
      registryRule(
         context -> isAmbiguousResourceName(context.fieldName())
            && commandRoot(context.partialCommand()).equals("particle"),
         PARTICLE
      ),
      registryRule(
         context -> isAmbiguousResourceName(context.fieldName())
            && (commandRoot(context.partialCommand()).equals("setblock")
               || commandRoot(context.partialCommand()).equals("fill")),
         BLOCK
      ),
      registryRule(nameContains("biome"), BIOME),
      registryRule(nameContainsAny("dimension", "world"), DIMENSION),
      registryRule(nameContainsAny("item", "stack"), ITEM),
      registryRule(
         context -> nameContains("block").test(context)
            && !nameContainsAny("position", "coordinate", "location").test(context),
         BLOCK
      ),
      registryRule(nameContains("particle"), PARTICLE),
      registryRule(nameContainsAny("status_effect", "effect"), EFFECT),
      registryRule(nameContains("sound"), SOUND),
      registryRule(nameContains("structure"), STRUCTURE),
      registryRule(nameContains("enchant"), ENCHANTMENT),
      registryRule(nameContains("recipe"), RECIPE),
      registryRule(nameContainsAny("entity_type", "entity", "mob"), ENTITY),
      new ProviderRule(
         context -> nameContainsAny("gamemode", "game_mode").test(context)
            || context.fieldName().equals("mode")
               && commandRoot(context.partialCommand()).equals("gamemode"),
         context -> List.of("survival", "creative", "adventure", "spectator")
      ),
      new ProviderRule(
         context -> context.fieldName().equals("source")
            && commandRoot(context.partialCommand()).equals("playsound"),
         CommandPouchTemplateValueSuggestions::soundCategories
      ),
      new ProviderRule(
         nameContains("weather"),
         context -> List.of("clear", "rain", "thunder")
      ),
      new ProviderRule(
         nameContains("difficulty"),
         context -> List.of("peaceful", "easy", "normal", "hard")
      ),
      new ProviderRule(
         nameContainsAny("objective", "scoreboard_objective"),
         CommandPouchTemplateValueSuggestions::scoreboardObjectives
      ),
      new ProviderRule(
         nameContains("team"),
         CommandPouchTemplateValueSuggestions::scoreboardTeams
      ),
      new ProviderRule(
         context -> nameContainsAny(
            "player", "username", "user"
         ).test(context) || isPlayerOnlyTarget(context),
         CommandPouchTemplateValueSuggestions::playersAndPlayerSelectors
      ),
      new ProviderRule(
         nameContainsAny("target", "selector"),
         CommandPouchTemplateValueSuggestions::playersAndEntitySelectors
      ),
      new ProviderRule(
         CommandPouchTemplateValueSuggestions::isCoordinateField,
         CommandPouchTemplateValueSuggestions::coordinates
      ),
      new ProviderRule(
         nameContainsAny("boolean", "bool", "enabled"),
         context -> List.of("true", "false")
      ),
      new ProviderRule(
         CommandPouchTemplateValueSuggestions::isIntegerField,
         context -> List.of("1", "0", "10", "64")
      )
   );

   private static ClientWorld cachedWorld;
   private static ClientPlayNetworkHandler cachedNetworkHandler;
   private static DynamicRegistryManager cachedRegistryManager;
   private static Map<String, List<String>> registryValues = FALLBACKS;
   private static Map<String, List<String>> staticRegistryValues = Map.of();
   private static boolean staticRegistriesCached;

   private CommandPouchTemplateValueSuggestions() {
   }

   /**
    * Registry enumeration happens only when static values are first needed or
    * the joined world/connection registry manager changes. Template rendering
    * and typing only filter immutable cached lists.
    */
   public static void refreshCache(MinecraftClient client) {
      if (!staticRegistriesCached) {
         staticRegistryValues = buildStaticRegistryCache();
         staticRegistriesCached = true;
      }

      ClientWorld world = client.world;
      ClientPlayNetworkHandler handler = client.getNetworkHandler();
      DynamicRegistryManager manager = handler == null
         ? null
         : handler.getRegistryManager();
      if (world == cachedWorld
         && handler == cachedNetworkHandler
         && manager == cachedRegistryManager) {
         return;
      }

      cachedWorld = world;
      cachedNetworkHandler = handler;
      cachedRegistryManager = manager;
      Map<String, List<String>> values = new LinkedHashMap<>(FALLBACKS);
      values.putAll(staticRegistryValues);

      if (handler != null && manager != null) {
         putDynamicRegistry(values, BIOME, manager, RegistryKeys.BIOME);
         putDynamicRegistry(values, STRUCTURE, manager, RegistryKeys.STRUCTURE);
         putDynamicRegistry(values, ENCHANTMENT, manager, RegistryKeys.ENCHANTMENT);
         putDynamicRegistry(values, RECIPE, manager, RegistryKeys.RECIPE);

         List<String> dimensions = handler.getWorldKeys().stream()
            .map(RegistryKey::getValue)
            .map(Identifier::toString)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
         if (!dimensions.isEmpty()) {
            values.put(DIMENSION, dimensions);
         }
      }
      registryValues = immutableValueMap(values);
   }

   /**
    * Requests completions from the exact dispatcher and command source used by
    * Minecraft chat. The partial command must not include the leading slash.
    * An empty Optional means there is no live command tree to ask.
    */
   public static Optional<CompletableFuture<List<String>>>
   getBrigadierSuggestions(
      MinecraftClient client,
      String partialCommand
   ) {
      ClientPlayNetworkHandler handler = client.getNetworkHandler();
      if (handler == null || partialCommand == null) {
         return Optional.empty();
      }

      try {
         CommandDispatcher<ClientCommandSource> dispatcher =
            handler.getCommandDispatcher();
         ClientCommandSource source = handler.getCommandSource();
         ParseResults<ClientCommandSource> parse =
            dispatcher.parse(partialCommand, source);
         CompletableFuture<List<String>> values = dispatcher
            .getCompletionSuggestions(parse, partialCommand.length())
            .thenApply(suggestions -> {
               LinkedHashSet<String> unique = new LinkedHashSet<>();
               for (Suggestion suggestion : suggestions.getList()) {
                  String text = suggestion.getText();
                  if (text != null && !text.isBlank()) {
                     unique.add(text);
                  }
                  if (unique.size() >= 200) {
                     break;
                  }
               }
               return List.copyOf(unique);
            });
         return Optional.of(values);
      } catch (RuntimeException exception) {
         return Optional.empty();
      }
   }

   /**
    * Reconstructs the command only through the focused placeholder. Earlier
    * fields use their current values; if one was cleared, a temporary semantic
    * default is used solely for parsing and never written back to the UI.
    */
   public static String buildPartialCommand(
      String template,
      List<TemplateArgument> fields,
      int focusedIndex
   ) {
      String source = template == null ? "" : template.trim();
      if (source.startsWith("/")) {
         source = source.substring(1);
      }
      if (fields.isEmpty() || focusedIndex < 0
         || focusedIndex >= fields.size()) {
         return source;
      }

      StringBuilder partial = new StringBuilder();
      int cursor = 0;
      for (int index = 0; index <= focusedIndex; index++) {
         TemplateArgument field = fields.get(index);
         int tokenIndex = source.indexOf(field.token(), cursor);
         if (tokenIndex < 0) {
            return source;
         }
         partial.append(source, cursor, tokenIndex);
         if (index == focusedIndex) {
            partial.append(trim(field.value()));
            return partial.toString();
         }

         String value = trim(field.value());
         if (value.isEmpty()) {
            value = placeholderDefault(field.token());
            if (value.isEmpty()) {
               value = constructionDefault(
                  field.name(),
                  partial.toString()
               );
            }
         }
         partial.append(value);
         cursor = tokenIndex + field.token().length();
      }
      return partial.toString();
   }

   /**
    * Returns ghost text for an empty field without changing its editable value.
    * An explicit {name=example} is preferred; otherwise a semantic construction
    * value is reused when it is meaningful enough to show to the user.
    */
   public static String getPlaceholderHint(
      String token,
      String fieldName,
      String command
   ) {
      String explicit = placeholderDefault(token);
      if (!explicit.isEmpty()) {
         return explicit;
      }
      String inferred = constructionDefault(fieldName, command);
      return inferred.equals("value") ? "" : inferred;
   }

   /**
    * Cached registry and hardcoded suggestions. This method is deliberately
    * separate from Brigadier so fallback data can never pollute an authoritative
    * live result (for example item IDs in /playsound's sound position).
    */
   public static List<String> getFallbackSuggestions(
      String fieldName,
      String typedValue,
      MinecraftClient client,
      String partialCommand
   ) {
      String normalizedName = normalizeFieldName(fieldName);
      String typed = typedValue == null ? "" : typedValue.trim();
      SuggestionContext context =
         new SuggestionContext(
            normalizedName,
            typed,
            partialCommand == null ? "" : partialCommand,
            client
         );
      LinkedHashSet<String> candidates = new LinkedHashSet<>();
      for (ProviderRule rule : PROVIDERS) {
         if (rule.matches().test(context)) {
            candidates.addAll(rule.provider().suggest(context));
            /*
             * Provider order runs from exact semantic matches to broad scalar
             * fallbacks. Stop at the first match so unrelated registries are
             * never combined merely because a label is ambiguous.
             */
            break;
         }
      }

      String lowerTyped = typed.toLowerCase(Locale.ROOT);
      List<String> prefixMatches = new ArrayList<>();
      List<String> otherMatches = new ArrayList<>();
      for (String candidate : candidates) {
         if (candidate == null || candidate.isBlank()) {
            continue;
         }
         String lowerCandidate = candidate.toLowerCase(Locale.ROOT);
         if (typed.isEmpty() || lowerCandidate.startsWith(lowerTyped)) {
            prefixMatches.add(candidate);
         } else if (lowerCandidate.contains(lowerTyped)) {
            otherMatches.add(candidate);
         }
      }

      Comparator<String> ordering = Comparator
         .comparingInt(String::length)
         .thenComparing(String.CASE_INSENSITIVE_ORDER);
      prefixMatches.sort(ordering);
      otherMatches.sort(ordering);
      prefixMatches.addAll(otherMatches);
      return prefixMatches;
   }

   private static String constructionDefault(
      String fieldName,
      String commandPrefix
   ) {
      String name = normalizeFieldName(fieldName);
      String root = commandRoot(commandPrefix);
      if (isAmbiguousResourceName(name)) {
         return switch (root) {
            case "playsound" -> "minecraft:entity.player.levelup";
            case "give" -> "minecraft:diamond";
            case "summon" -> "minecraft:pig";
            case "effect" -> "minecraft:speed";
            case "particle" -> "minecraft:flame";
            case "setblock", "fill" -> "minecraft:stone";
            default -> "minecraft:stone";
         };
      }
      if (name.contains("sound")) {
         return "minecraft:entity.player.levelup";
      }
      if (name.equals("source") && root.equals("playsound")) {
         return "master";
      }
      if (name.contains("player") || name.contains("target")
         || name.contains("selector")) {
         return "@s";
      }
      if (name.contains("entity") || name.contains("mob")) {
         return root.equals("summon")
            ? "minecraft:zombie"
            : "minecraft:pig";
      }
      if (name.contains("item") || name.contains("stack")) {
         return "minecraft:diamond";
      }
      if (name.contains("block")
         && !name.contains("position")) {
         return "minecraft:stone";
      }
      if (name.contains("effect")) {
         return "minecraft:speed";
      }
      if (name.contains("particle")) {
         return "minecraft:flame";
      }
      if (name.contains("biome")) {
         return "minecraft:plains";
      }
      if (name.contains("dimension") || name.equals("world")) {
         return "minecraft:overworld";
      }
      if (name.contains("structure")) {
         return "minecraft:village_plains";
      }
      if (name.contains("enchant")) {
         return "minecraft:sharpness";
      }
      if (name.contains("recipe")) {
         return "minecraft:chest";
      }
      if (name.contains("gamemode") || name.equals("mode")) {
         return "survival";
      }
      if (name.contains("difficulty")) {
         return "normal";
      }
      if (name.contains("weather")) {
         return "clear";
      }
      if (isCoordinateName(name)) {
         return name.equals("x") || name.equals("y") || name.equals("z")
            || name.endsWith("_x") || name.endsWith("_y")
            || name.endsWith("_z")
            ? "~"
            : "~ ~ ~";
      }
      if (name.contains("boolean") || name.contains("bool")
         || name.contains("enabled")) {
         return "true";
      }
      if (isIntegerName(name)) {
         return "1";
      }
      if (name.equals("message") || name.equals("command")) {
         return "say hello";
      }
      return "value";
   }

   private static String commandRoot(String partialCommand) {
      String command = partialCommand == null
         ? ""
         : partialCommand.stripLeading();
      if (command.startsWith("/")) {
         command = command.substring(1);
      }
      int end = command.indexOf(' ');
      return (end < 0 ? command : command.substring(0, end))
         .toLowerCase(Locale.ROOT);
   }

   private static String trim(String value) {
      return value == null ? "" : value.trim();
   }

   private static String placeholderDefault(String token) {
      if (token == null || token.length() < 3) {
         return "";
      }
      int start = token.charAt(0) == '{' ? 1 : 0;
      int end = token.charAt(token.length() - 1) == '}'
         ? token.length() - 1
         : token.length();
      int equals = token.indexOf('=', start);
      if (equals < 0 || equals >= end - 1) {
         return "";
      }
      return token.substring(equals + 1, end).trim();
   }

   private static boolean isAmbiguousResourceName(String name) {
      return name.equals("id")
         || name.equals("identifier")
         || name.equals("resource")
         || name.equals("resource_location");
   }

   private static Map<String, List<String>> buildStaticRegistryCache() {
      Map<String, List<String>> values = new LinkedHashMap<>();
      putRegistry(values, ENTITY, Registries.ENTITY_TYPE);
      putRegistry(values, ITEM, Registries.ITEM);
      putRegistry(values, BLOCK, Registries.BLOCK);
      putRegistry(values, EFFECT, Registries.STATUS_EFFECT);
      putRegistry(values, PARTICLE, Registries.PARTICLE_TYPE);
      putRegistry(values, SOUND, Registries.SOUND_EVENT);
      return immutableValueMap(values);
   }

   private static void putRegistry(
      Map<String, List<String>> destination,
      String key,
      Registry<?> registry
   ) {
      List<String> ids = registryIds(registry);
      if (!ids.isEmpty()) {
         destination.put(key, ids);
      }
   }

   private static void putDynamicRegistry(
      Map<String, List<String>> destination,
      String key,
      DynamicRegistryManager manager,
      RegistryKey<? extends Registry<?>> registryKey
   ) {
      try {
         List<String> ids = registryIds(manager.getOrThrow(registryKey));
         if (!ids.isEmpty()) {
            destination.put(key, ids);
         }
      } catch (RuntimeException ignored) {
         // Not every server synchronizes every dynamic registry to clients.
      }
   }

   private static List<String> registryIds(Registry<?> registry) {
      return registry.getIds().stream()
         .map(Identifier::toString)
         .sorted(String.CASE_INSENSITIVE_ORDER)
         .toList();
   }

   private static Map<String, List<String>> immutableValueMap(
      Map<String, List<String>> source
   ) {
      Map<String, List<String>> result = new LinkedHashMap<>();
      for (Map.Entry<String, List<String>> entry : source.entrySet()) {
         result.put(entry.getKey(), List.copyOf(entry.getValue()));
      }
      return Map.copyOf(result);
   }

   private static ProviderRule registryRule(
      Predicate<SuggestionContext> matcher,
      String registryName
   ) {
      return new ProviderRule(
         matcher,
         context -> registryValues.getOrDefault(
            registryName,
            FALLBACKS.getOrDefault(registryName, List.of())
         )
      );
   }

   private static Predicate<SuggestionContext> nameContains(String value) {
      return context -> context.fieldName().contains(value);
   }

   private static Predicate<SuggestionContext> nameContainsAny(
      String... values
   ) {
      return context -> {
         for (String value : values) {
            if (context.fieldName().contains(value)) {
               return true;
            }
         }
         return false;
      };
   }

   private static Collection<String> soundCategories(
      SuggestionContext context
   ) {
      return Arrays.stream(SoundCategory.values())
         .map(SoundCategory::getName)
         .toList();
   }

   private static Collection<String> playersAndPlayerSelectors(
      SuggestionContext context
   ) {
      LinkedHashSet<String> values = new LinkedHashSet<>(
         List.of("@s", "@p", "@a", "@r")
      );
      values.addAll(onlinePlayerNames(context.client()));
      return values;
   }

   private static Collection<String> playersAndEntitySelectors(
      SuggestionContext context
   ) {
      LinkedHashSet<String> values = new LinkedHashSet<>(
         List.of("@s", "@p", "@a", "@e", "@r", "@n")
      );
      values.addAll(onlinePlayerNames(context.client()));
      return values;
   }

   private static Collection<String> onlinePlayerNames(
      MinecraftClient client
   ) {
      if (client == null) {
         return List.of();
      }
      ClientPlayNetworkHandler handler = client.getNetworkHandler();
      if (handler != null) {
         return handler.getPlayerList().stream()
            .map(PlayerListEntry::getProfile)
            .map(profile -> profile.name())
            .filter(name -> name != null && !name.isBlank())
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
      }
      return List.of();
   }

   private static Collection<String> scoreboardObjectives(
      SuggestionContext context
   ) {
      Scoreboard scoreboard = getScoreboard(context.client());
      return scoreboard == null ? List.of() : scoreboard.getObjectiveNames();
   }

   private static Collection<String> scoreboardTeams(
      SuggestionContext context
   ) {
      Scoreboard scoreboard = getScoreboard(context.client());
      return scoreboard == null ? List.of() : scoreboard.getTeamNames();
   }

   private static Scoreboard getScoreboard(MinecraftClient client) {
      if (client == null) {
         return null;
      }
      ClientPlayNetworkHandler handler = client.getNetworkHandler();
      return handler == null ? null : handler.getScoreboard();
   }

   private static Collection<String> coordinates(SuggestionContext context) {
      LinkedHashSet<String> values = new LinkedHashSet<>();
      String name = context.fieldName();
      BlockPos cursor = context.client().crosshairTarget instanceof BlockHitResult hit
         ? hit.getBlockPos()
         : null;
      if (name.equals("x") || name.endsWith("_x")) {
         values.add("~");
         values.add("^");
         if (cursor != null) {
            values.add(Integer.toString(cursor.getX()));
         }
      } else if (name.equals("y") || name.endsWith("_y")) {
         values.add("~");
         values.add("^");
         if (cursor != null) {
            values.add(Integer.toString(cursor.getY()));
         }
      } else if (name.equals("z") || name.endsWith("_z")) {
         values.add("~");
         values.add("^");
         if (cursor != null) {
            values.add(Integer.toString(cursor.getZ()));
         }
      } else {
         values.add("~");
         values.add("~ ~ ~");
         values.add("^ ^ ^");
         if (cursor != null) {
            values.add(
               cursor.getX() + " " + cursor.getY() + " " + cursor.getZ()
            );
         }
      }
      return values;
   }

   private static boolean isCoordinateField(SuggestionContext context) {
      return isCoordinateName(context.fieldName());
   }

   private static boolean isPlayerOnlyTarget(SuggestionContext context) {
      if (!nameContainsAny("target", "selector").test(context)) {
         return false;
      }
      return switch (commandRoot(context.partialCommand())) {
         case "advancement", "clear", "experience", "gamemode", "give",
              "playsound", "recipe", "spawnpoint", "xp" -> true;
         default -> false;
      };
   }

   private static boolean isCoordinateName(String name) {
      if (name.contains("resource_location")) {
         return false;
      }
      return name.equals("x")
         || name.equals("y")
         || name.equals("z")
         || name.endsWith("_x")
         || name.endsWith("_y")
         || name.endsWith("_z")
         || name.contains("position")
         || name.contains("coordinate")
         || name.equals("pos")
         || name.equals("location");
   }

   private static boolean isIntegerField(SuggestionContext context) {
      return isIntegerName(context.fieldName());
   }

   private static boolean isIntegerName(String name) {
      return name.contains("integer")
         || name.contains("amount")
         || name.contains("count")
         || name.contains("duration")
         || name.contains("amplifier")
         || name.contains("level")
         || name.contains("limit")
         || name.contains("radius");
   }

   private static String normalizeFieldName(String value) {
      if (value == null) {
         return "value";
      }
      return value.trim()
         .toLowerCase(Locale.ROOT)
         .replaceAll("[^a-z0-9]+", "_")
         .replaceAll("^_+|_+$", "");
   }

   @FunctionalInterface
   public interface SuggestionProvider {
      Collection<String> suggest(SuggestionContext context);
   }

   public record SuggestionContext(
      String fieldName,
      String typed,
      String partialCommand,
      MinecraftClient client
   ) {
   }

   public record TemplateArgument(
      String token,
      String name,
      String value
   ) {
   }

   private record ProviderRule(
      Predicate<SuggestionContext> matches,
      SuggestionProvider provider
   ) {
   }
}
