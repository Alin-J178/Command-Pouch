package com.kodari.commandpouch;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

abstract class CommandPouchBaseScreen extends Screen {
    protected CommandPouchBaseScreen(Component title) {
        super(title);
    }

    @Override
    public void added() {
        super.added();
        CommandPouchClient.prepareScreenToggle();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (CommandPouchClient.handleScreenToggle(event, minecraft)) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        CommandPouchClient.handleScreenToggleRelease(event);
        return super.keyReleased(event);
    }
}
