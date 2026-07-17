package com.kodari.commandpouch;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class CommandPouchDeleteScreen extends CommandPouchBaseScreen {
    private static final int PANEL_WIDTH = 360;
    private static final int PANEL_HEIGHT = 235;
    private static final int ROW_HEIGHT = 18;
    private static final int ROW_STEP = 21;

    private final Screen parent;
    private int scrollIndex;
    private final Set<Integer> selectedCategories = new HashSet<>();
    private final Set<String> selectedCommands = new HashSet<>();

    public CommandPouchDeleteScreen(Screen parent) {
        super(Component.literal("Delete Commands"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        clampScroll();
        int listLeft = getListLeft();
        int listTop = getListTop();
        int listWidth = getListWidth();
        int visibleCount = getVisibleCount();
        List<Row> rows = buildRows();

        for (int i = 0; i < visibleCount && scrollIndex + i < rows.size(); i++) {
            Row row = rows.get(scrollIndex + i);
            int y = listTop + i * ROW_STEP;
            addRenderableWidget(Button.builder(Component.empty(), ignored -> {
                toggle(row);
                rebuildWidgets();
            }).bounds(listLeft, y, listWidth, ROW_HEIGHT).build());
        }

        int panelLeft = getPanelLeft();
        int footerY = getPanelTop() + PANEL_HEIGHT - 29;
        addRenderableWidget(Button.builder(Component.literal("Cancel"), ignored ->
                minecraft.gui.setScreen(parent != null ? parent : new CommandPouchScreen())
        ).bounds(panelLeft + PANEL_WIDTH - 156, footerY, 74, 20).build());

        Button deleteButton = Button.builder(Component.literal("Delete"), ignored -> deleteSelected())
                .bounds(panelLeft + PANEL_WIDTH - 76, footerY, 70, 20).build();
        deleteButton.active = hasSelection();
        addRenderableWidget(deleteButton);
    }

    private List<Row> buildRows() {
        List<Row> rows = new ArrayList<>();
        List<CommandPouchConfig.Category> categories = CommandPouchConfig.get().categories;
        if (categories == null) {
            return rows;
        }

        for (int categoryIndex = 0; categoryIndex < categories.size(); categoryIndex++) {
            CommandPouchConfig.Category category = categories.get(categoryIndex);
            if (category == null) {
                continue;
            }

            String categoryName = category.name != null && !category.name.isBlank()
                    ? category.name : "Unnamed Category";
            rows.add(new Row(true, categoryIndex, -1, categoryName));

            if (category.commands == null) {
                continue;
            }
            for (int commandIndex = 0; commandIndex < category.commands.size(); commandIndex++) {
                CommandPouchConfig.CommandButton command = category.commands.get(commandIndex);
                if (command != null) {
                    String label = command.label != null && !command.label.isBlank()
                            ? command.label : "Unnamed Command";
                    rows.add(new Row(false, categoryIndex, commandIndex, label));
                }
            }
        }
        return rows;
    }

    private void clampScroll() {
        int maximum = Math.max(0, buildRows().size() - getVisibleCount());
        scrollIndex = Math.max(0, Math.min(scrollIndex, maximum));
    }

    private void toggle(Row row) {
        if (row.isCategory) {
            if (!selectedCategories.remove(row.categoryIndex)) {
                selectedCategories.add(row.categoryIndex);
            }
        } else if (!selectedCommands.remove(row.key())) {
            selectedCommands.add(row.key());
        }
    }

    private boolean isSelected(Row row) {
        return row.isCategory
                ? selectedCategories.contains(row.categoryIndex)
                : selectedCommands.contains(row.key());
    }

    private boolean hasSelection() {
        return !selectedCategories.isEmpty() || !selectedCommands.isEmpty();
    }

    private void deleteSelected() {
        if (!hasSelection()) {
            return;
        }

        List<CommandPouchConfig.Category> categories = CommandPouchConfig.get().categories;
        if (categories == null) {
            return;
        }

        for (int categoryIndex = categories.size() - 1; categoryIndex >= 0; categoryIndex--) {
            if (selectedCategories.contains(categoryIndex)) {
                categories.remove(categoryIndex);
                continue;
            }

            CommandPouchConfig.Category category = categories.get(categoryIndex);
            if (category != null && category.commands != null) {
                for (int commandIndex = category.commands.size() - 1; commandIndex >= 0; commandIndex--) {
                    if (selectedCommands.contains(categoryIndex + ":" + commandIndex)) {
                        category.commands.remove(commandIndex);
                    }
                }
            }
        }

        CommandPouchConfig.save();
        selectedCategories.clear();
        selectedCommands.clear();
        minecraft.gui.setScreen(new CommandPouchScreen());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int maximum = Math.max(0, buildRows().size() - getVisibleCount());
        int oldIndex = scrollIndex;
        if (verticalAmount > 0.0) {
            scrollIndex = Math.max(0, scrollIndex - 1);
        }
        if (verticalAmount < 0.0) {
            scrollIndex = Math.min(maximum, scrollIndex + 1);
        }
        if (oldIndex != scrollIndex) {
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
        int panelLeft = getPanelLeft();
        int panelTop = getPanelTop();
        int panelRight = panelLeft + PANEL_WIDTH;
        int panelBottom = panelTop + PANEL_HEIGHT;
        graphics.fill(panelLeft - 2, panelTop - 2, panelRight + 2, panelBottom + 2, -10658467);
        graphics.fill(panelLeft, panelTop, panelRight, panelBottom, -15263977);
        graphics.fill(panelLeft + 6, panelTop + 6, panelRight - 6, panelBottom - 6, -15921907);
        graphics.centeredText(font, Component.literal("Delete Commands"), width / 2, panelTop + 10, 16777215);
        graphics.centeredText(font, Component.literal("Select category or command"), width / 2, panelTop + 25, -5592406);
        super.extractRenderState(graphics, mouseX, mouseY, tickDelta);
        renderRows(graphics, mouseX, mouseY);
    }

    private void renderRows(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<Row> rows = buildRows();
        int listLeft = getListLeft();
        int listTop = getListTop();
        int listWidth = getListWidth();
        int visibleCount = getVisibleCount();
        graphics.fill(listLeft - 4, listTop - 4, listLeft + listWidth + 4,
                listTop + visibleCount * ROW_STEP + 1, -15658735);

        for (int i = 0; i < visibleCount && scrollIndex + i < rows.size(); i++) {
            Row row = rows.get(scrollIndex + i);
            int y = listTop + i * ROW_STEP;
            boolean hovered = mouseX >= listLeft && mouseX <= listLeft + listWidth
                    && mouseY >= y && mouseY <= y + ROW_HEIGHT;
            boolean selected = isSelected(row);
            int background = row.isCategory ? -13948117 : -14671840;
            if (hovered) {
                background = row.isCategory ? -12961222 : -13619152;
            }
            if (selected) {
                background = -12632257;
            }

            graphics.fill(listLeft, y, listLeft + listWidth, y + ROW_HEIGHT, background);
            String mark = selected ? "[x] " : "[ ] ";
            String label = row.isCategory ? mark + "Category: " + row.label : "   " + mark + row.label;
            int color = row.isCategory ? -1644826 : -2565928;
            graphics.centeredText(font, Component.literal(label), width / 2, y + 5, color);
        }
    }

    private int getPanelLeft() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int getPanelTop() {
        return (height - PANEL_HEIGHT) / 2;
    }

    private int getListLeft() {
        return getPanelLeft() + 14;
    }

    private int getListTop() {
        return getPanelTop() + 43;
    }

    private int getListWidth() {
        return 332;
    }

    private int getListBottom() {
        return getPanelTop() + PANEL_HEIGHT - 43;
    }

    private int getVisibleCount() {
        return Math.max(1, (getListBottom() - getListTop()) / ROW_STEP);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Row(boolean isCategory, int categoryIndex, int commandIndex, String label) {
        String key() {
            return categoryIndex + ":" + commandIndex;
        }
    }
}
