package com.kodari.commandpouch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class CommandPouchConfig {
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("commandpouch.json");
   private static Config config;

   private CommandPouchConfig() {
   }

   public static void load() {
      Config loaded = null;
      if (Files.exists(CONFIG_PATH, new LinkOption[0])) {
         try {
            Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8);

            try {
               loaded = (Config)GSON.fromJson(reader, Config.class);
            } catch (Throwable var5) {
               if (reader != null) {
                  try {
                     reader.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (reader != null) {
               reader.close();
            }
         } catch (Exception exception) {
            CommandPouchClient.LOGGER.warn("Could not read commandpouch.json. Using default configuration.", exception);
         }
      }

      if (loaded == null) {
         loaded = defaultConfig();
      }

      sanitize(loaded);
      config = loaded;
      save();
   }

   public static Config get() {
      if (config == null) {
         load();
      }

      return config;
   }

   public static UiSettings defaultUiSettings() {
      return new UiSettings();
   }

   public static void saveUiSettings(UiSettings settings) {
      Config current = get();
      current.ui = copyUiSettings(settings);
      sanitize(current);
      JsonObject root = null;
      if (Files.exists(CONFIG_PATH, new LinkOption[0])) {
         try {
            Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8);

            try {
               JsonElement parsed = JsonParser.parseReader(reader);
               if (parsed != null && parsed.isJsonObject()) {
                  root = parsed.getAsJsonObject();
               }
            } catch (Throwable var10) {
               if (reader != null) {
                  try {
                     reader.close();
                  } catch (Throwable var7) {
                     var10.addSuppressed(var7);
                  }
               }

               throw var10;
            }

            if (reader != null) {
               reader.close();
            }
         } catch (Exception exception) {
            CommandPouchClient.LOGGER.warn("Could not preserve commandpouch.json while saving UI settings.", exception);
         }
      }

      if (root == null) {
         root = GSON.toJsonTree(current).getAsJsonObject();
      }

      root.add("ui", GSON.toJsonTree(current.ui));

      try {
         Files.createDirectories(CONFIG_PATH.getParent());
         Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8);

         try {
            GSON.toJson(root, writer);
         } catch (Throwable var8) {
            if (writer != null) {
               try {
                  writer.close();
               } catch (Throwable var6) {
                  var8.addSuppressed(var6);
               }
            }

            throw var8;
         }

         if (writer != null) {
            writer.close();
         }
      } catch (Exception exception) {
         CommandPouchClient.LOGGER.warn("Could not save commandpouch.json.", exception);
      }

   }

   private static UiSettings copyUiSettings(UiSettings source) {
      UiSettings copy = new UiSettings();
      copy.panelWidth = source.panelWidth;
      copy.panelHeight = source.panelHeight;
      copy.buttonWidth = source.buttonWidth;
      copy.buttonHeight = source.buttonHeight;
      copy.spacing = source.spacing;
      copy.buttonsPerRow = source.buttonsPerRow;
      return copy;
   }

   private static void save() {
      try {
         Files.createDirectories(CONFIG_PATH.getParent());
         Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8);

         try {
            GSON.toJson(config, writer);
         } catch (Throwable var4) {
            if (writer != null) {
               try {
                  writer.close();
               } catch (Throwable var3) {
                  var4.addSuppressed(var3);
               }
            }

            throw var4;
         }

         if (writer != null) {
            writer.close();
         }
      } catch (Exception exception) {
         CommandPouchClient.LOGGER.warn("Could not save commandpouch.json.", exception);
      }

   }

   private static void sanitize(Config loaded) {
      if (loaded.title == null || loaded.title.isBlank()) {
         loaded.title = "Command Pouch";
      }

      if (loaded.ui == null) {
         loaded.ui = new UiSettings();
      }

      loaded.ui.panelWidth = clamp(loaded.ui.panelWidth, 180, 800);
      loaded.ui.panelHeight = clamp(loaded.ui.panelHeight, 140, 600);
      loaded.ui.buttonWidth = clamp(loaded.ui.buttonWidth, 20, 400);
      loaded.ui.buttonHeight = clamp(loaded.ui.buttonHeight, 12, 40);
      loaded.ui.spacing = clamp(loaded.ui.spacing, 1, 30);
      loaded.ui.buttonsPerRow = clamp(loaded.ui.buttonsPerRow, 1, 8);
      if (loaded.categories == null || loaded.categories.isEmpty()) {
         if (loaded.commands != null && !loaded.commands.isEmpty()) {
            Category custom = new Category("Custom");
            custom.commands.addAll(loaded.commands);
            loaded.categories = new ArrayList<>();
            loaded.categories.add(custom);
         } else if (loaded.categories == null) {
            loaded.categories = defaultConfig().categories;
         } else {
            loaded.categories = new ArrayList<>();
         }
      }

      loaded.commands = null;
      loaded.categories.removeIf((categoryx) -> categoryx == null || categoryx.name == null || categoryx.name.isBlank());

      for(Category category : loaded.categories) {
         if (category.commands == null) {
            category.commands = new ArrayList<>();
         }

         category.commands.removeIf((command) -> command == null || command.label == null || command.label.isBlank() || command.command == null || command.command.isBlank());
      }

   }

   private static int clamp(int value, int minimum, int maximum) {
      return Math.max(minimum, Math.min(maximum, value));
   }

   private static Config defaultConfig() {
      Config defaults = new Config();
      Category timeWeather = new Category("Time / Weather");
      timeWeather.commands.add(new CommandButton("Day", "/time set day"));
      timeWeather.commands.add(new CommandButton("Night", "/time set night"));
      timeWeather.commands.add(new CommandButton("Rain", "/weather rain"));
      timeWeather.commands.add(new CommandButton("Clear Weather", "/weather clear"));
      defaults.categories.add(timeWeather);
      Category gameRules = new Category("Game Rules");
      gameRules.commands.add(new CommandButton("Keep Inventory", "/gamerule keepInventory true"));
      gameRules.commands.add(new CommandButton("Mob Griefing", "/gamerule mobGriefing false"));
      gameRules.commands.add(new CommandButton("Daylight Cycle", "/gamerule doDaylightCycle true"));
      defaults.categories.add(gameRules);
      Category creativeTools = new Category("Creative Tools");
      creativeTools.commands.add(new CommandButton("Creative Mode", "/gamemode creative"));
      creativeTools.commands.add(new CommandButton("Survival Mode", "/gamemode survival"));
      creativeTools.commands.add(new CommandButton("Spectator Mode", "/gamemode spectator"));
      defaults.categories.add(creativeTools);
      Category companion = new Category("Companion");
      companion.commands.add(new CommandButton("Summon Horse", "/summon horse ~ ~ ~"));
      companion.commands.add(new CommandButton("Summon Wolf", "/summon wolf ~ ~ ~"));
      defaults.categories.add(companion);
      Category custom = new Category("Custom");
      custom.commands.add(new CommandButton("Spawn", "/spawn"));
      custom.commands.add(new CommandButton("Home", "/home"));
      custom.commands.add(new CommandButton("Accept Teleport", "/tpaccept"));
      custom.commands.add(new CommandButton("Back", "/back"));
      defaults.categories.add(custom);
      return defaults;
   }

   public static final class Config {
      public String title = "Command Pouch";
      public UiSettings ui = new UiSettings();
      public List<Category> categories = new ArrayList<>();
      private transient List<CommandButton> commands;
   }

   public static final class UiSettings {
      public int panelWidth = 360;
      public int panelHeight = 220;
      public int buttonWidth = 140;
      public int buttonHeight = 20;
      public int spacing = 6;
      public int buttonsPerRow = 2;
   }

   public static final class Category {
      public String name;
      public List<CommandButton> commands = new ArrayList<>();

      public Category() {
      }

      public Category(String name) {
         this.name = name;
      }
   }

   public static final class CommandButton {
      public String label;
      public String command;

      public CommandButton() {
      }

      public CommandButton(String label, String command) {
         this.label = label;
         this.command = command;
      }
   }
}
