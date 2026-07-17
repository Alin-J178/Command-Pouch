package com.kodari.commandpouch;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class CommandPouchSettingsScreen extends CommandPouchBaseScreen {
    private static final int PANEL_WIDTH = 400;
    private static final int PANEL_HEIGHT = 270;

    private final Screen parent;
    private int panelWidth;
    private int panelHeight;
    private int buttonWidth;
    private int buttonHeight;
    private int spacing;
    private int buttonsPerRow;

    public CommandPouchSettingsScreen(Screen parent) {
        super(Component.literal("Command Pouch Settings"));
        this.parent = parent;
        loadValues();
    }

    private void loadValues() {
        CommandPouchConfig.UiSettings ui = CommandPouchConfig.get().ui;
        panelWidth = ui.panelWidth;
        panelHeight = ui.panelHeight;
        buttonWidth = ui.buttonWidth;
        buttonHeight = ui.buttonHeight;
        spacing = ui.spacing;
        buttonsPerRow = ui.buttonsPerRow;
    }

    @Override
    protected void init() {
        clearWidgets();
        int panelLeft = getPanelLeft();
        int panelTop = getPanelTop();
        int firstRowY = panelTop + 44;
        int rowSpacing = 30;
        int sliderLeft = panelLeft + 90;
        int sliderWidth = 220;

        addIntegerSlider("Panel Width", firstRowY, 180, 800,
                () -> panelWidth, value -> panelWidth = value, sliderLeft, sliderWidth);
        addIntegerSlider("Panel Height", firstRowY + rowSpacing, 140, 600,
                () -> panelHeight, value -> panelHeight = value, sliderLeft, sliderWidth);
        addIntegerSlider("Button Width", firstRowY + rowSpacing * 2, 20, 400,
                () -> buttonWidth, value -> buttonWidth = value, sliderLeft, sliderWidth);
        addIntegerSlider("Button Height", firstRowY + rowSpacing * 3, 12, 40,
                () -> buttonHeight, value -> buttonHeight = value, sliderLeft, sliderWidth);
        addIntegerSlider("Spacing", firstRowY + rowSpacing * 4, 1, 30,
                () -> spacing, value -> spacing = value, sliderLeft, sliderWidth);
        addIntegerSlider("Buttons Per Row", firstRowY + rowSpacing * 5, 1, 8,
                () -> buttonsPerRow, value -> buttonsPerRow = value, sliderLeft, sliderWidth);

        int footerY = panelTop + PANEL_HEIGHT - 30;
        addRenderableWidget(Button.builder(Component.literal("Reset"), ignored -> {
            CommandPouchConfig.UiSettings defaults = CommandPouchConfig.defaultUiSettings();
            panelWidth = defaults.panelWidth;
            panelHeight = defaults.panelHeight;
            buttonWidth = defaults.buttonWidth;
            buttonHeight = defaults.buttonHeight;
            spacing = defaults.spacing;
            buttonsPerRow = defaults.buttonsPerRow;
            rebuildWidgets();
        }).bounds(panelLeft + 12, footerY, 95, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Cancel"), ignored -> minecraft.gui.setScreen(parent))
                .bounds(panelLeft + 215, footerY, 82, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Save"), ignored -> saveAndClose())
                .bounds(panelLeft + 305, footerY, 82, 20).build());
    }

    private void addIntegerSlider(String label, int y, int minimum, int maximum,
                                  IntSupplier getter, IntConsumer setter, int x, int width) {
        addRenderableWidget(new IntegerSliderWidget(
                x, y, width, 20, label, minimum, maximum, getter.getAsInt(), setter
        ));
    }

    private void saveAndClose() {
        CommandPouchConfig.UiSettings ui = new CommandPouchConfig.UiSettings();
        ui.panelWidth = panelWidth;
        ui.panelHeight = panelHeight;
        ui.buttonWidth = buttonWidth;
        ui.buttonHeight = buttonHeight;
        ui.spacing = spacing;
        ui.buttonsPerRow = buttonsPerRow;
        CommandPouchConfig.saveUiSettings(ui);
        minecraft.gui.setScreen(parent);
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
        graphics.centeredText(font, Component.literal("Command Pouch Settings"), width / 2, panelTop + 12, 16777215);
        int labelX = panelLeft + 16;
        graphics.text(font, Component.literal("Panel Width"), labelX, panelTop + 50, 16777215);
        graphics.text(font, Component.literal("Panel Height"), labelX, panelTop + 80, 16777215);
        graphics.text(font, Component.literal("Button Width"), labelX, panelTop + 110, 16777215);
        graphics.text(font, Component.literal("Button Height"), labelX, panelTop + 140, 16777215);
        graphics.text(font, Component.literal("Spacing"), labelX, panelTop + 170, 16777215);
        graphics.text(font, Component.literal("Buttons Per Row"), labelX, panelTop + 200, 16777215);
        super.extractRenderState(graphics, mouseX, mouseY, tickDelta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class IntegerSliderWidget extends AbstractSliderButton {
        private final String label;
        private final int minimum;
        private final int maximum;
        private final IntConsumer setter;

        private IntegerSliderWidget(int x, int y, int width, int height, String label,
                                    int minimum, int maximum, int current, IntConsumer setter) {
            super(x, y, width, height, Component.literal(label),
                    (double) (Math.max(minimum, Math.min(maximum, current)) - minimum) / (maximum - minimum));
            this.label = label;
            this.minimum = minimum;
            this.maximum = maximum;
            this.setter = setter;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label + ": " + getIntegerValue()));
        }

        @Override
        protected void applyValue() {
            setter.accept(getIntegerValue());
        }

        private int getIntegerValue() {
            return minimum + (int) Math.round(value * (maximum - minimum));
        }
    }
}
