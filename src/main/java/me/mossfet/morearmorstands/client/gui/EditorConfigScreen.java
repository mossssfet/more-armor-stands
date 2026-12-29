package me.mossfet.morearmorstands.client.gui;

import java.util.Optional;
import java.util.function.Consumer;
import me.mossfet.morearmorstands.config.EditorConfig;
import me.mossfet.morearmorstands.network.ConfigNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class EditorConfigScreen extends Screen {
    private static final String KEY = "screen.morearmorstands.config.";
    private final Screen parent;
    private boolean requested;
    private boolean loaded;
    private boolean admin;
    private boolean saving;
    private boolean gui;
    private boolean pose;
    private boolean position;
    private boolean mannequin;
    private String status = "world";

    public EditorConfigScreen(Screen parent) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (!requested && minecraft.level != null && ClientPlayNetworking.canSend(ConfigNetworking.Request.TYPE)) {
            requested = true;
            status = "loading";
            ClientPlayNetworking.send(new ConfigNetworking.Request(Optional.empty()));
        }
        int x = width / 2 - 110;
        int y = height / 2 - 54;
        if (loaded) {
            toggle(x, y, "gui", gui, value -> gui = value);
            toggle(x, y + 24, "pose", pose, value -> pose = value);
            toggle(x, y + 48, "position", position, value -> position = value);
            toggle(x, y + 72, "mannequin", mannequin, value -> mannequin = value);
        }
        if (admin) {
            addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                    .bounds(x, y + 120, 108, 20).build()).active = !saving;
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> save())
                    .bounds(x + 112, y + 120, 108, 20).build()).active = !saving;
        } else {
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                    .bounds(x, y + 120, 220, 20).build());
        }
    }

    private void toggle(int x, int y, String name, boolean current, Consumer<Boolean> setter) {
        addRenderableWidget(CycleButton.onOffBuilder(current).create(x, y, 220, 20,
                Component.translatable(KEY + name), (button, value) -> setter.accept(value))).active = admin && !saving;
    }

    public void receive(ConfigNetworking.Reply reply) {
        if (saving && reply.saved()) {
            onClose();
            return;
        }
        admin = reply.admin();
        if (!saving || !admin) {
            gui = reply.config().gui();
            pose = reply.config().pose();
            position = reply.config().position();
            mannequin = reply.config().mannequin();
        }
        status = !admin ? "read_only" : saving ? "failed" : "note";
        loaded = true;
        saving = false;
        rebuildWidgets();
    }

    private void save() {
        saving = true;
        status = "saving";
        rebuildWidgets();
        EditorConfig config = new EditorConfig(gui, pose, position, mannequin);
        ClientPlayNetworking.send(new ConfigNetworking.Request(Optional.of(config)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.centeredText(font, title, width / 2, height / 2 - 78, 0xFFFFFFFF);
        graphics.centeredText(font, Component.translatable(KEY + status), width / 2, height / 2 + 47, 0xFFE0E0E0);
        super.extractRenderState(graphics);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
