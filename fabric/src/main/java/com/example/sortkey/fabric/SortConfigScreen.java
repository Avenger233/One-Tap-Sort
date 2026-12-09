package com.example.sortkey.fabric;

import com.example.sortkey.common.SortConfig;
import com.example.sortkey.common.SortMode;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** In-game menu for changing and saving the active sort order. */
public final class SortConfigScreen extends Screen {
    private final Screen parent;
    private SortMode mode;
    private ButtonWidget modeButton;

    public SortConfigScreen(Screen parent) {
        super(Text.translatable("screen.sortkey.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        mode = SortConfig.load(client.runDirectory.toPath());
        modeButton = addDrawableChild(ButtonWidget.builder(modeLabel(), button -> {
            SortMode[] modes = SortMode.values();
            mode = modes[(mode.ordinal() + 1) % modes.length];
            SortConfig.save(client.runDirectory.toPath(), mode);
            button.setMessage(modeLabel());
        }).dimensions(width / 2 - 100, height / 2 - 8, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(width / 2 - 100, height / 2 + 20, 200, 20).build());
    }

    private Text modeLabel() {
        return Text.translatable("screen.sortkey.config.mode", Text.translatable("sortkey.mode." + mode.id()));
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 48, 0xFFFFFF);
    }
}
