package com.kodari.commandpouch;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class CommandPouchScreen extends CommandPouchBaseScreen {
    private int selectedCategory;
    private double commandScroll;
    private double categoryScroll;

    public CommandPouchScreen() {
        super(Component.literal(CommandPouchConfig.get().title));
    }

    @Override
    protected void init() {
        clearWidgets();
        CommandPouchConfig.Config config = CommandPouchConfig.get();
        List<CommandPouchConfig.Category> categories = config.categories;
        CommandPouchConfig.UiSettings ui = config.ui;

        if (selectedCategory >= categories.size()) {
            selectedCategory = Math.max(0, categories.size() - 1);
        }

        categoryScroll = Math.min(categoryScroll, getMaxCategoryScroll());
        commandScroll = Math.min(commandScroll, getMaxCommandScroll());

        int panelLeft = getPanelLeft();
        int panelTop = getPanelTop();
        int contentTop = getContentTop();
        int contentBottom = getContentBottom();
        int categoryWidth = getCategoryWidth();

        for (int i = 0; i < categories.size(); i++) {
            int y = (int) (contentTop + i * (ui.buttonHeight + ui.spacing) - categoryScroll);
            if (y >= contentTop && y + ui.buttonHeight <= contentBottom) {
                int categoryIndex = i;
                CommandPouchConfig.Category category = categories.get(i);
                Button button = Button.builder(Component.literal(category.name), ignored -> {
                    selectedCategory = categoryIndex;
                    commandScroll = 0.0;
                    rebuildWidgets();
                }).bounds(panelLeft + 8, y, categoryWidth - 12, ui.buttonHeight).build();
                button.active = i != selectedCategory;
                addRenderableWidget(button);
            }
        }

        if (!categories.isEmpty()) {
            List<CommandPouchConfig.CommandButton> commands = categories.get(selectedCategory).commands;
            int buttonWidth = getCommandButtonWidth();
            int columns = getCommandColumnCount();
            int rowHeight = ui.buttonHeight + ui.spacing;

            for (int i = 0; i < commands.size(); i++) {
                int row = i / columns;
                int column = i % columns;
                int x = getContentLeft() + column * (buttonWidth + ui.spacing);
                int y = (int) (getContentTop() + row * rowHeight - commandScroll);
                if (y >= getContentTop() && y + ui.buttonHeight <= getContentBottom()) {
                    CommandPouchConfig.CommandButton command = commands.get(i);
                    addRenderableWidget(Button.builder(
                            Component.literal(command.label),
                            ignored -> executeCommand(command.command)
                    ).bounds(x, y, buttonWidth, ui.buttonHeight).build());
                }
            }
        }

        int footerY = panelTop + getPanelHeight() - 8 - ui.buttonHeight;
        int availableWidth = Math.max(1, getPanelWidth() - 24 - ui.spacing * 2);
        int footerButtonWidth = Math.max(50, Math.min(ui.buttonWidth, availableWidth / 3));
        int footerButtonHeight = ui.buttonHeight;

        addRenderableWidget(Button.builder(Component.literal("Delete"), ignored ->
                minecraft.gui.setScreen(new CommandPouchDeleteScreen(this))
        ).bounds(panelLeft + 8, panelTop + 8, footerButtonWidth, footerButtonHeight).build());

        addRenderableWidget(Button.builder(Component.literal("Settings"), ignored ->
                minecraft.gui.setScreen(new CommandPouchSettingsScreen(this))
        ).bounds(panelLeft + 8, footerY, footerButtonWidth, footerButtonHeight).build());

        addRenderableWidget(Button.builder(Component.literal("Add Cmd"), ignored ->
                minecraft.gui.setScreen(new CommandPouchQuickAddScreen(this, selectedCategory))
        ).bounds(panelLeft + 8 + footerButtonWidth + ui.spacing, footerY, footerButtonWidth, footerButtonHeight).build());

        addRenderableWidget(Button.builder(Component.literal("Cancel"), ignored -> onClose())
                .bounds(panelLeft + getPanelWidth() - 8 - footerButtonWidth, footerY, footerButtonWidth, footerButtonHeight)
                .build());
    }

    private void executeCommand(String savedCommand) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.getConnection() != null) {
            String command = savedCommand.trim();
            if (command.startsWith("/")) {
                command = command.substring(1);
            }

            if (!command.isEmpty()) {
                client.getConnection().sendCommand(command);
            }
        }

        onClose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX < getPanelLeft()
                || mouseX > getPanelLeft() + getPanelWidth()
                || mouseY < getContentTop()
                || mouseY > getContentBottom()) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        if (mouseX < getContentLeft()) {
            categoryScroll = clampScroll(categoryScroll - verticalAmount * getScrollStep(), getMaxCategoryScroll());
        } else {
            commandScroll = clampScroll(commandScroll - verticalAmount * getScrollStep(), getMaxCommandScroll());
        }

        rebuildWidgets();
        return true;
    }

    private double getScrollStep() {
        CommandPouchConfig.UiSettings ui = CommandPouchConfig.get().ui;
        return ui.buttonHeight + ui.spacing;
    }

    private double clampScroll(double value, double maximum) {
        return Math.max(0.0, Math.min(maximum, value));
    }

    private double getMaxCategoryScroll() {
        CommandPouchConfig.Config config = CommandPouchConfig.get();
        int contentHeight = config.categories.size() * (config.ui.buttonHeight + config.ui.spacing);
        int viewportHeight = getContentBottom() - getContentTop();
        return Math.max(0, contentHeight - viewportHeight);
    }

    private double getMaxCommandScroll() {
        CommandPouchConfig.Config config = CommandPouchConfig.get();
        if (config.categories.isEmpty() || config.categories.get(selectedCategory).commands.isEmpty()) {
            return 0.0;
        }

        int columns = getCommandColumnCount();
        int rows = (config.categories.get(selectedCategory).commands.size() + columns - 1) / columns;
        int contentHeight = rows * (config.ui.buttonHeight + config.ui.spacing) - config.ui.spacing;
        int viewportHeight = getContentBottom() - getContentTop();
        return Math.max(0, contentHeight - viewportHeight);
    }

    private int getPanelWidth() {
        return Math.min(CommandPouchConfig.get().ui.panelWidth, Math.max(1, width - 20));
    }

    private int getPanelHeight() {
        return Math.min(CommandPouchConfig.get().ui.panelHeight, Math.max(1, height - 20));
    }

    private int getPanelLeft() {
        return (width - getPanelWidth()) / 2;
    }

    private int getPanelTop() {
        return (height - getPanelHeight()) / 2;
    }

    private int getCategoryWidth() {
        return Math.min(120, Math.max(70, getPanelWidth() / 3));
    }

    private int getContentLeft() {
        return getPanelLeft() + getCategoryWidth() + 10;
    }

    private int getContentTop() {
        return getPanelTop() + 36;
    }

    private int getContentBottom() {
        CommandPouchConfig.UiSettings ui = CommandPouchConfig.get().ui;
        return getPanelTop() + getPanelHeight() - (ui.buttonHeight + 14);
    }

    private int getCommandButtonWidth() {
        CommandPouchConfig.UiSettings ui = CommandPouchConfig.get().ui;
        return Math.min(ui.buttonWidth, Math.max(1, getCommandAreaWidth()));
    }

    private int getCommandColumnCount() {
        CommandPouchConfig.UiSettings ui = CommandPouchConfig.get().ui;
        int buttonWidth = getCommandButtonWidth();
        int areaWidth = getCommandAreaWidth();
        int columns = (areaWidth + ui.spacing) / (buttonWidth + ui.spacing);
        return Math.max(1, Math.min(ui.buttonsPerRow, columns));
    }

    private int getCommandAreaWidth() {
        return Math.max(1, getPanelWidth() - getCategoryWidth() - 28);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
        int panelLeft = getPanelLeft();
        int panelTop = getPanelTop();
        int panelWidth = getPanelWidth();
        int panelHeight = getPanelHeight();
        int categoryWidth = getCategoryWidth();

        graphics.fill(panelLeft - 2, panelTop - 2, panelLeft + panelWidth + 2, panelTop + panelHeight + 2, -10331307);
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, -3750202);
        graphics.fill(panelLeft + 4, panelTop + 4, panelLeft + panelWidth - 4, panelTop + panelHeight - 4, -13158601);
        graphics.fill(panelLeft + 6, getContentTop() - 3, panelLeft + categoryWidth, getContentBottom() + 3, -14079703);
        graphics.fill(getContentLeft() - 4, getContentTop() - 3, panelLeft + panelWidth - 8, getContentBottom() + 3, -14671840);
        graphics.centeredText(font, Component.literal(CommandPouchConfig.get().title), width / 2, panelTop + 10, 16777215);
        graphics.centeredText(font, Component.literal("Categories"), panelLeft + 10, panelTop + 25, 13684944);

        if (CommandPouchConfig.get().categories.isEmpty()) {
            graphics.centeredText(font, Component.literal("No categories configured"),
                    getContentLeft() + getCommandAreaWidth() / 2, getContentTop() + 20, 11184810);
        } else if (CommandPouchConfig.get().categories.get(selectedCategory).commands.isEmpty()) {
            graphics.centeredText(font, Component.literal("No commands configured"),
                    getContentLeft() + getCommandAreaWidth() / 2, getContentTop() + 20, 11184810);
        }

        drawScrollbar(graphics, getContentLeft() - 8, getContentTop(), getContentBottom(),
                getMaxCategoryScroll(), categoryScroll);
        drawScrollbar(graphics, panelLeft + panelWidth - 12, getContentTop(), getContentBottom(),
                getMaxCommandScroll(), commandScroll);
        super.extractRenderState(graphics, mouseX, mouseY, tickDelta);
    }

    private void drawScrollbar(GuiGraphicsExtractor graphics, int x, int top, int bottom,
                               double maximum, double current) {
        if (maximum <= 0.0) {
            return;
        }

        int viewportHeight = bottom - top;
        int thumbHeight = Math.max(12, viewportHeight * viewportHeight / (viewportHeight + (int) maximum));
        int travel = viewportHeight - thumbHeight;
        int thumbTop = top + (int) (travel * (current / maximum));
        graphics.fill(x, top, x + 4, bottom, -15658735);
        graphics.fill(x, thumbTop, x + 4, thumbTop + thumbHeight, -5592406);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
