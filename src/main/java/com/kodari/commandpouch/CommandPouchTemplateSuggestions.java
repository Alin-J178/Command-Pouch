package com.kodari.commandpouch;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommandSource;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.command.argument.AngleArgumentType;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.argument.BlockPredicateArgumentType;
import net.minecraft.command.argument.BlockStateArgumentType;
import net.minecraft.command.argument.ColumnPosArgumentType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.GameModeArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.command.argument.ItemStackArgumentType;
import net.minecraft.command.argument.MessageArgumentType;
import net.minecraft.command.argument.ParticleEffectArgumentType;
import net.minecraft.command.argument.RotationArgumentType;
import net.minecraft.command.argument.TimeArgumentType;
import net.minecraft.command.argument.Vec2ArgumentType;
import net.minecraft.command.argument.Vec3ArgumentType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CommandPouchTemplateSuggestions {
   private static final int MAX_RECURSION_DEPTH = 8;
   private static final int MAX_VISITED_NODES_PER_ROOT = 512;
   private static final int MAX_TEMPLATES_PER_ROOT = 12;
   private static final int MAX_TOTAL_GENERATED_TEMPLATES = 160;
   private static final int MAX_EXECUTE_TEMPLATES = 5;

   private static ClientPlayNetworkHandler cachedNetworkHandler;
   private static CommandDispatcher<ClientCommandSource> cachedDispatcher;
   private static ClientWorld cachedWorld;
   private static List<String> generatedTemplates = List.of();
   private static int cacheVersion;

   private CommandPouchTemplateSuggestions() {
   }

   public static void refreshCache(MinecraftClient client) {
      ClientWorld world = client.world;
      ClientPlayNetworkHandler networkHandler = world == null ? null : client.getNetworkHandler();
      CommandDispatcher<ClientCommandSource> dispatcher =
         networkHandler == null ? null : networkHandler.getCommandDispatcher();

      /*
       * Minecraft replaces the client dispatcher when a command-tree packet arrives.
       * Comparing world, connection handler, and dispatcher identities therefore
       * refreshes on join, server switches, disconnects, and command-tree updates
       * without doing any tree work during screen rendering.
       */
      if (world == cachedWorld
         && networkHandler == cachedNetworkHandler
         && dispatcher == cachedDispatcher) {
         return;
      }

      cachedWorld = world;
      cachedNetworkHandler = networkHandler;
      cachedDispatcher = dispatcher;
      if (dispatcher == null) {
         generatedTemplates = List.of();
      } else {
         try {
            generatedTemplates = generateTemplates(dispatcher);
         } catch (RuntimeException exception) {
            generatedTemplates = List.of();
            CommandPouchClient.LOGGER.warn("Could not generate command templates from the client command tree", exception);
         }
      }
      cacheVersion++;
   }

   public static int getCacheVersion() {
      return cacheVersion;
   }

   public static List<String> getSuggestions(String rawQuery, List<String> handwrittenTemplates) {
      String query = rawQuery == null ? "" : rawQuery.trim();
      String normalized = query.toLowerCase(Locale.ROOT);
      if (!normalized.startsWith("/")) {
         normalized = "/" + normalized;
      }

      String commandPrefix = rootToken(normalized);
      boolean showAll = normalized.equals("/") || normalized.isBlank();

      /*
       * LinkedHashMap performs duplicate prevention while remembering whether a
       * template was hand-written. Built-ins are inserted first, so an identical
       * generated path never displaces its curated version.
       */
      Map<String, Boolean> candidates = new LinkedHashMap<>();
      for (String template : handwrittenTemplates) {
         candidates.putIfAbsent(template, true);
      }
      for (String template : generatedTemplates) {
         candidates.putIfAbsent(template, false);
      }

      List<RankedTemplate> matches = new ArrayList<>();
      for (Map.Entry<String, Boolean> candidate : candidates.entrySet()) {
         String template = candidate.getKey();
         String lowerTemplate = template.toLowerCase(Locale.ROOT);
         boolean prefixMatch = lowerTemplate.startsWith(normalized);
         boolean commandMatch = rootToken(lowerTemplate).startsWith(commandPrefix);
         if ((showAll || prefixMatch || commandMatch) && !template.equals(query)) {
            matches.add(new RankedTemplate(template, candidate.getValue(), prefixMatch));
         }
      }

      matches.sort(Comparator
         .comparingInt((RankedTemplate entry) -> entry.prefixMatch() ? 0 : 1)
         .thenComparingInt(entry -> entry.handwritten() ? 0 : 1)
         .thenComparingInt(entry -> entry.template().length())
         .thenComparing(RankedTemplate::template, String.CASE_INSENSITIVE_ORDER));

      List<String> result = new ArrayList<>(matches.size());
      for (RankedTemplate match : matches) {
         result.add(match.template());
      }
      return result;
   }

   private static List<String> generateTemplates(CommandDispatcher<ClientCommandSource> dispatcher) {
      List<List<String>> templatesByRoot = new ArrayList<>();
      List<CommandNode<ClientCommandSource>> roots = sortedChildren(dispatcher.getRoot());

      for (CommandNode<ClientCommandSource> root : roots) {
         if (!(root instanceof LiteralCommandNode<ClientCommandSource>)) {
            continue;
         }

         LinkedHashSet<String> rootTemplates = new LinkedHashSet<>();
         RootBudget budget = new RootBudget(MAX_TEMPLATES_PER_ROOT);
         if ("execute".equals(root.getName())) {
            generateExecuteTemplates(root, dispatcher.getRoot(), rootTemplates, budget);
         } else {
            Set<CommandNode<ClientCommandSource>> activePath =
               Collections.newSetFromMap(new IdentityHashMap<>());
            traverse(root, "/" + root.getName(), root.getName(), 0, rootTemplates, budget, activePath);
         }
         if (!rootTemplates.isEmpty()) {
            templatesByRoot.add(List.copyOf(rootTemplates));
         }
      }

      /*
       * Merge roots in rounds so an early alphabetic command cannot consume the
       * entire global budget. Vanilla-sized trees therefore contribute at least one
       * useful path for every visible executable command root.
       */
      LinkedHashSet<String> templates = new LinkedHashSet<>();
      for (int index = 0; index < MAX_TEMPLATES_PER_ROOT; index++) {
         for (List<String> rootTemplates : templatesByRoot) {
            if (index < rootTemplates.size()) {
               templates.add(rootTemplates.get(index));
               if (templates.size() >= MAX_TOTAL_GENERATED_TEMPLATES) {
                  return List.copyOf(templates);
               }
            }
         }
      }

      return List.copyOf(templates);
   }

   /*
    * Brigadier traversal follows literal and argument children recursively and also
    * follows redirects without adding the redirect target's name. A template is
    * emitted only for an executable node. The identity set prevents alias/redirect
    * cycles, while depth, visited-node, and template budgets bound combinatorial trees.
    */
   private static void traverse(
      CommandNode<ClientCommandSource> node,
      String path,
      String rootName,
      int depth,
      LinkedHashSet<String> templates,
      RootBudget budget,
      Set<CommandNode<ClientCommandSource>> activePath
   ) {
      if (depth > MAX_RECURSION_DEPTH
         || budget.visitedNodes >= MAX_VISITED_NODES_PER_ROOT
         || limitReached(templates, budget)
         || !activePath.add(node)) {
         return;
      }

      try {
         budget.visitedNodes++;
         if (node.getCommand() != null) {
            addTemplate(path, templates, budget);
         }
         if (depth == MAX_RECURSION_DEPTH || limitReached(templates, budget)) {
            return;
         }

         for (CommandNode<ClientCommandSource> child : sortedChildren(node)) {
            String token = tokenFor(child, rootName, path);
            if (token != null) {
               traverse(child, path + " " + token, rootName, depth + 1, templates, budget, activePath);
            }
            if (budget.visitedNodes >= MAX_VISITED_NODES_PER_ROOT
               || limitReached(templates, budget)) {
               return;
            }
         }

         CommandNode<ClientCommandSource> redirect = node.getRedirect();
         if (redirect != null
            && budget.visitedNodes < MAX_VISITED_NODES_PER_ROOT
            && !limitReached(templates, budget)) {
            traverse(redirect, path, rootName, depth + 1, templates, budget, activePath);
         }
      } finally {
         activePath.remove(node);
      }
   }

   /*
    * /execute redirects repeatedly back into its own tree and can explode into
    * thousands of combinations. Keep a small set of structurally validated,
    * useful forms instead of applying the general recursive traversal.
    */
   private static void generateExecuteTemplates(
      CommandNode<ClientCommandSource> execute,
      CommandNode<ClientCommandSource> dispatcherRoot,
      LinkedHashSet<String> templates,
      RootBudget budget
   ) {
      CommandNode<ClientCommandSource> run = literalChild(execute, "run");
      if (run == null || run.getRedirect() == null) {
         return;
      }

      String command = supportsSayTemplate(dispatcherRoot) ? "{command=say hello}" : "{command}";
      addExecuteTemplate("/execute run " + command, templates, budget);

      addExecuteModifierTemplate(execute, "as", "/execute as ", " run " + command, templates, budget);
      addExecuteModifierTemplate(execute, "at", "/execute at ", " run " + command, templates, budget);
      addExecuteModifierTemplate(execute, "positioned", "/execute positioned ", " run " + command, templates, budget);

      CommandNode<ClientCommandSource> ifNode = literalChild(execute, "if");
      CommandNode<ClientCommandSource> entityNode = ifNode == null ? null : literalChild(ifNode, "entity");
      ArgumentCommandNode<ClientCommandSource, ?> entityArgument = firstArgumentChild(entityNode);
      if (entityArgument != null && redirectsTo(entityArgument, execute)) {
         addExecuteTemplate(
            "/execute if entity " + placeholderFor(entityArgument, "execute", "/execute if entity")
               + " run " + command,
            templates,
            budget
         );
      }
   }

   private static void addExecuteModifierTemplate(
      CommandNode<ClientCommandSource> execute,
      String literal,
      String prefix,
      String suffix,
      LinkedHashSet<String> templates,
      RootBudget budget
   ) {
      CommandNode<ClientCommandSource> modifier = literalChild(execute, literal);
      ArgumentCommandNode<ClientCommandSource, ?> argument = firstArgumentChild(modifier);
      if (argument != null && redirectsTo(argument, execute)) {
         addExecuteTemplate(
            prefix + placeholderFor(argument, "execute", prefix.trim()) + suffix,
            templates,
            budget
         );
      }
   }

   private static void addExecuteTemplate(
      String template,
      LinkedHashSet<String> templates,
      RootBudget budget
   ) {
      if (budget.count < MAX_EXECUTE_TEMPLATES) {
         addTemplate(template, templates, budget);
      }
   }

   private static boolean supportsSayTemplate(CommandNode<ClientCommandSource> dispatcherRoot) {
      CommandNode<ClientCommandSource> say = literalChild(dispatcherRoot, "say");
      if (say == null) {
         return false;
      }
      for (CommandNode<ClientCommandSource> child : say.getChildren()) {
         if (child instanceof ArgumentCommandNode<?, ?> && child.getCommand() != null) {
            return true;
         }
      }
      return false;
   }

   private static boolean redirectsTo(
      CommandNode<ClientCommandSource> node,
      CommandNode<ClientCommandSource> target
   ) {
      Set<CommandNode<ClientCommandSource>> visited =
         Collections.newSetFromMap(new IdentityHashMap<>());
      CommandNode<ClientCommandSource> current = node;
      for (int hops = 0; hops <= MAX_RECURSION_DEPTH && current != null && visited.add(current); hops++) {
         if (current.getRedirect() == target) {
            return true;
         }
         current = current.getRedirect();
      }
      return false;
   }

   private static String tokenFor(
      CommandNode<ClientCommandSource> node,
      String rootName,
      String path
   ) {
      if (node instanceof LiteralCommandNode<ClientCommandSource>) {
         return node.getName();
      }
      if (node instanceof ArgumentCommandNode<ClientCommandSource, ?> argument) {
         return placeholderFor(argument, rootName, path);
      }
      return null;
   }

   /*
    * Placeholder generation keeps Command Pouch's existing {name} and
    * {name=default} syntax. Mapped Minecraft argument classes provide safe,
    * readable defaults; semantic names cover registry-backed argument types where
    * a generic minecraft:stone value would often be invalid.
    */
   private static String placeholderFor(
      ArgumentCommandNode<ClientCommandSource, ?> node,
      String rootName,
      String path
   ) {
      ArgumentType<?> type = node.getType();
      String name = sanitizeName(node.getName());
      String lowerPath = path.toLowerCase(Locale.ROOT);

      if (type instanceof EntityArgumentType) {
         String label = name.contains("player") ? "player" : "target";
         return placeholder(label, "@s");
      }
      if (type instanceof BlockPosArgumentType || type instanceof Vec3ArgumentType) {
         return placeholder(positionName(name), "~ ~ ~");
      }
      if (type instanceof ColumnPosArgumentType || type instanceof Vec2ArgumentType) {
         return placeholder(positionName(name), "~ ~");
      }
      if (type instanceof RotationArgumentType) {
         return placeholder(name.equals("rotation") ? name : "rotation", "~ ~");
      }
      if (type instanceof AngleArgumentType) {
         return placeholder(name, "~");
      }
      if (type instanceof GameModeArgumentType || name.equals("gamemode")
         || rootName.equals("gamemode") && name.equals("mode")) {
         return placeholder("mode", "survival");
      }
      if (type instanceof ItemStackArgumentType || name.equals("item")) {
         return placeholder("item", "minecraft:diamond");
      }
      if (type instanceof BlockStateArgumentType || type instanceof BlockPredicateArgumentType
         || name.equals("block")) {
         return placeholder("block", "minecraft:stone");
      }
      if (type instanceof ParticleEffectArgumentType || name.equals("particle")) {
         return placeholder("particle", "minecraft:happy_villager");
      }
      if (type instanceof TimeArgumentType) {
         return placeholder(name.equals("time") ? name : "time", "day");
      }
      String semanticDefault = semanticDefault(name, rootName, lowerPath);
      if (semanticDefault != null) {
         return placeholder(name, semanticDefault);
      }
      if (type instanceof IdentifierArgumentType) {
         /*
          * Keep Brigadier's argument name instead of collapsing every identifier
          * to {id=minecraft:stone}. The old behavior made a playsound sound
          * argument look like a generic item/block resource and also supplied an
          * invalid visible default. Exact values still come from Brigadier when
          * the template field is focused.
          */
         return placeholder(name, null);
      }

      if (type instanceof IntegerArgumentType) {
         if (name.equals("amplifier")) {
            return placeholder(name, "0");
         }
         if (name.equals("duration")) {
            return placeholder(name, rootName.equals("weather") ? "600" : "30");
         }
         return placeholder(name, "1");
      }
      if (type instanceof LongArgumentType) {
         return placeholder(name, "1");
      }
      if (type instanceof FloatArgumentType || type instanceof DoubleArgumentType) {
         return placeholder(name, name.equals("rotation") ? "0" : "1");
      }
      if (type instanceof BoolArgumentType) {
         return placeholder(name, "true");
      }
      if (type instanceof MessageArgumentType) {
         return placeholder(name.equals("message") ? name : "message", null);
      }
      if (type instanceof StringArgumentType) {
         if (name.equals("command")) {
            return placeholder(name, "say hello");
         }
         return placeholder(name, null);
      }
      return placeholder(name, null);
   }

   private static String semanticDefault(String name, String rootName, String path) {
      if (name.equals("effect")) {
         return "minecraft:speed";
      }
      if (name.equals("entity") || name.equals("entity_type")) {
         return rootName.equals("summon") ? "minecraft:zombie" : null;
      }
      if (name.equals("sound")) {
         return "minecraft:block.note_block.pling";
      }
      if (name.equals("dimension")) {
         return "minecraft:overworld";
      }
      if (name.equals("biome")) {
         return "minecraft:plains";
      }
      if (name.equals("id") || name.equals("resource") || name.equals("resource_location")) {
         return "minecraft:stone";
      }
      if (name.equals("mode") && rootName.equals("gamemode")) {
         return "survival";
      }
      if (name.equals("difficulty")) {
         return "normal";
      }
      if (name.equals("weather")) {
         return "clear";
      }
      if (name.equals("time") && path.contains("/time set")) {
         return "day";
      }
      return null;
   }

   private static String positionName(String name) {
      return name.equals("pos") || name.equals("location") ? "position" : name;
   }

   private static String sanitizeName(String name) {
      String sanitized = name == null ? "" : name.toLowerCase(Locale.ROOT)
         .replaceAll("[^a-z0-9_]+", "_")
         .replaceAll("^_+|_+$", "");
      return sanitized.isEmpty() ? "value" : sanitized;
   }

   private static String placeholder(String name, String defaultValue) {
      return defaultValue == null || defaultValue.isBlank()
         ? "{" + name + "}"
         : "{" + name + "=" + defaultValue + "}";
   }

   private static CommandNode<ClientCommandSource> literalChild(
      CommandNode<ClientCommandSource> parent,
      String name
   ) {
      if (parent == null) {
         return null;
      }
      CommandNode<ClientCommandSource> child = parent.getChild(name);
      return child instanceof LiteralCommandNode<ClientCommandSource> ? child : null;
   }

   private static ArgumentCommandNode<ClientCommandSource, ?> firstArgumentChild(
      CommandNode<ClientCommandSource> parent
   ) {
      if (parent == null) {
         return null;
      }
      for (CommandNode<ClientCommandSource> child : sortedChildren(parent)) {
         if (child instanceof ArgumentCommandNode<ClientCommandSource, ?> argument) {
            return argument;
         }
      }
      return null;
   }

   private static List<CommandNode<ClientCommandSource>> sortedChildren(
      CommandNode<ClientCommandSource> node
   ) {
      Collection<CommandNode<ClientCommandSource>> children = node.getChildren();
      List<CommandNode<ClientCommandSource>> sorted = new ArrayList<>(children);
      sorted.sort(Comparator
         .comparingInt(CommandPouchTemplateSuggestions::nodeSortOrder)
         .thenComparing(CommandNode::getName, String.CASE_INSENSITIVE_ORDER));
      return sorted;
   }

   private static int nodeSortOrder(CommandNode<ClientCommandSource> node) {
      if (node instanceof LiteralCommandNode<ClientCommandSource>) {
         return 0;
      }
      if (node instanceof ArgumentCommandNode<ClientCommandSource, ?>) {
         return 1;
      }
      return 2;
   }

   private static String rootToken(String template) {
      int space = template.indexOf(' ');
      return space < 0 ? template : template.substring(0, space);
   }

   private static boolean limitReached(LinkedHashSet<String> templates, RootBudget budget) {
      return templates.size() >= MAX_TOTAL_GENERATED_TEMPLATES || budget.count >= budget.maximum;
   }

   private static void addTemplate(
      String template,
      LinkedHashSet<String> templates,
      RootBudget budget
   ) {
      if (!limitReached(templates, budget) && templates.add(template)) {
         budget.count++;
      }
   }

   private record RankedTemplate(String template, boolean handwritten, boolean prefixMatch) {
   }

   private static final class RootBudget {
      final int maximum;
      int count;
      int visitedNodes;

      RootBudget(int maximum) {
         this.maximum = maximum;
      }
   }
}
