package com.kodari.commandpouch;

import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class CommandPouchQuickAddScreen extends CommandPouchBaseScreen {
    private static final int PANEL_WIDTH = 380;
    private static final int PANEL_HEIGHT = 190;

    private final Screen parent;
    private int categoryIndex;
    private EditBox categoryField;
    private EditBox labelField;
    private EditBox commandField;

    public CommandPouchQuickAddScreen(Screen parent, int selectedCategory) {
        super(Component.literal("Add Command"));
        this.parent = parent;
        int categoryCount = CommandPouchConfig.get().categories.size();
        if (categoryCount <= 0) {
            categoryIndex = 0;
        } else {
            categoryIndex = Math.max(0, Math.min(selectedCategory, categoryCount - 1));
        }
    }

    @Override
    protected void init() {
        clearWidgets();
        int panelLeft = getPanelLeft();
        int panelTop = getPanelTop();
        int fieldLeft = panelLeft + 60;
        int fieldWidth = 260;

        categoryField = new EditBox(font, fieldLeft, panelTop + 48, fieldWidth, 18, Component.literal("Category"));
        categoryField.setMaxLength(80);
        categoryField.setValue(getCurrentCategoryName());

        labelField = new EditBox(font, fieldLeft, panelTop + 78, fieldWidth, 18, Component.literal("Button Label"));
        labelField.setMaxLength(80);
        labelField.setValue("New Command");

        commandField = new EditBox(font, fieldLeft, panelTop + 108, fieldWidth, 18, Component.literal("Command"));
        commandField.setMaxLength(256);
        commandField.setValue("/say Hello");

        addRenderableWidget(categoryField);
        addRenderableWidget(labelField);
        addRenderableWidget(commandField);

        int categoryButtonY = panelTop + 138;
        addRenderableWidget(Button.builder(Component.literal("< Category"), ignored -> previousCategory())
                .bounds(fieldLeft, categoryButtonY, 95, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Category >"), ignored -> nextCategory())
                .bounds(fieldLeft + fieldWidth - 95, categoryButtonY, 95, 20).build());

        int footerY = panelTop + PANEL_HEIGHT - 30;
        addRenderableWidget(Button.builder(Component.literal("Cancel"), ignored -> minecraft.gui.setScreen(parent))
                .bounds(panelLeft + PANEL_WIDTH - 192, footerY, 82, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Save"), ignored -> saveCommand())
                .bounds(panelLeft + PANEL_WIDTH - 102, footerY, 82, 20).build());
    }

    private String getCurrentCategoryName() {
        if (CommandPouchConfig.get().categories.isEmpty()) {
            return "Custom";
        }

        if (categoryIndex < 0 || categoryIndex >= CommandPouchConfig.get().categories.size()) {
            categoryIndex = 0;
        }

        String name = CommandPouchConfig.get().categories.get(categoryIndex).name;
        return name == null ? "Custom" : name;
    }

    private void previousCategory() {
        int categoryCount = CommandPouchConfig.get().categories.size();
        if (categoryCount > 0) {
            categoryIndex = (categoryIndex - 1 + categoryCount) % categoryCount;
            rebuildWidgets();
        }
    }

    private void nextCategory() {
        int categoryCount = CommandPouchConfig.get().categories.size();
        if (categoryCount > 0) {
            categoryIndex = (categoryIndex + 1) % categoryCount;
            rebuildWidgets();
        }
    }

    private void saveCommand() {
        String categoryName = clean(categoryField.getValue());
        String label = clean(labelField.getValue());
        String command = clean(commandField.getValue());

        if (categoryName.isEmpty()) {
            categoryName = "Custom";
        }
        if (label.isEmpty()) {
            label = "New Command";
        }
        if (command.isEmpty()) {
            return;
        }

        CommandPouchConfig.Config config = CommandPouchConfig.get();
        CommandPouchConfig.Category targetCategory = null;
        for (CommandPouchConfig.Category category : config.categories) {
            if (category != null && category.name != null && category.name.equalsIgnoreCase(categoryName)) {
                targetCategory = category;
                break;
            }
        }

        if (targetCategory == null) {
            targetCategory = new CommandPouchConfig.Category(categoryName);
            config.categories.add(targetCategory);
        }
        if (targetCategory.commands == null) {
            targetCategory.commands = new ArrayList<>();
        }

        targetCategory.commands.add(new CommandPouchConfig.CommandButton(label, command));
        CommandPouchConfig.save();
        minecraft.gui.setScreen(new CommandPouchScreen());
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private int getPanelLeft() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int getPanelTop() {
        return (height - PANEL_HEIGHT) / 2;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
        int panelLeft = getPanelLeft();
        int panelTop = getPanelTop();
        graphics.fill(panelLeft - 2, panelTop - 2, panelLeft + PANEL_WIDTH + 2, panelTop + PANEL_HEIGHT + 2, -10331307);
        graphics.fill(panelLeft, panelTop, panelLeft + PANEL_WIDTH, panelTop + PANEL_HEIGHT, -3750202);
        graphics.fill(panelLeft + 4, panelTop + 4, panelLeft + PANEL_WIDTH - 4, panelTop + PANEL_HEIGHT - 4, -13158601);
        graphics.centeredText(font, Component.literal("Add Command"), width / 2, panelTop + 14, 16777215);
        graphics.text(font, Component.literal("Category"), panelLeft + 22, panelTop + 53, 16777215);
        graphics.text(font, Component.literal("Label"), panelLeft + 22, panelTop + 83, 16777215);
        graphics.text(font, Component.literal("Command"), panelLeft + 22, panelTop + 113, 16777215);
        graphics.centeredText(font, Component.literal("Type a new category name to create one"),
                width / 2, panelTop + 164, 11184810);
        super.extractRenderState(graphics, mouseX, mouseY, tickDelta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
