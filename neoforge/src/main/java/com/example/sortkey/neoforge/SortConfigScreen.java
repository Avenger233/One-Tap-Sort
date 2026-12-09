package com.example.sortkey.neoforge;

import com.example.sortkey.common.SortConfig;
import com.example.sortkey.common.SortMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** In-game menu for changing and saving the active sort order. */
public final class SortConfigScreen extends Screen {
    private final Screen parent;
    private SortMode mode;

    public SortConfigScreen(Screen parent) {
        super(Component.translatable("screen.sortkey.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        mode = SortConfig.load(minecraft.gameDirectory.toPath());
        addRenderableWidget(Button.builder(modeLabel(), button -> {
            SortMode[] modes = SortMode.values();
            mode = modes[(mode.ordinal() + 1) % modes.length];
            SortConfig.save(minecraft.gameDirectory.toPath(), mode);
            button.setMessage(modeLabel());
        }).bounds(width / 2 - 100, height / 2 - 8, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 100, height / 2 + 20, 200, 20).build());
    }

    private Component modeLabel() {
        return Component.translatable("screen.sortkey.config.mode", Component.translatable("sortkey.mode." + mode.id()));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 48, 0xFFFFFF);
    }
}
