# Command Pouch — editable icon names + PNGs

This IntelliJ project avoids Fabric Loom and Minecraft mappings completely.
The working Java renderer is already compiled into the included base JAR.
You edit the names and images as normal resource files, then Gradle packages them.

## Open in IntelliJ

1. Extract this ZIP to a short path, such as `C:\Dev\CommandPouchNames`.
2. Open the extracted folder that directly contains `build.gradle`.
3. Set the Gradle JVM to Java 21.

## Edit the displayed names

Open:

`src/main/resources/assets/commandpouch/icon_names.properties`

Edit only the text after the `=` sign. Example:

```properties
heart=Favourite
diamond=Crafting Table
block=Ruby
```

Do not change the IDs on the left. They are internal IDs and remain connected to
the PNG filenames.

Current matching names:

- `auto` = Automatic
- `hourglass` = Clock
- `lightning` = Creeper Head
- `sword` = Diamond Sword
- `heart` = Diamond
- `diamond` = Crafting Table
- `chest` = Chest
- `star` = Book and Quill
- `key` = Zombie Head
- `coin` = Emerald
- `potion` = Potion
- `block` = Ruby

## Replace images

PNG files are here:

`src/main/resources/assets/commandpouch/textures/gui/icons/`

Keep their exact filenames.

## Build

Run in the IntelliJ Terminal:

```bat
.\gradlew.bat clean build
```

The finished JAR appears at:

`build\libs\Command-Pouch-1.1.0-alpha.11.3-editable-icon-names.jar`

Remove all older Command Pouch JARs from the Prism instance and install only the
new JAR. Fully restart Minecraft after changing names or PNGs.
