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
import net.minecraft.server.permissions.PermissionSet;

public final class EditorConfigScreen extends Screen {
    private static final String KEY = "screen.morearmorstands.config.";
    private final Screen parent;
    private PermissionSet requestedPermissions;
    private EditorConfig baseline;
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
    public void tick() {
        super.tick();
        refreshPermissions();
    }

    private void refreshPermissions() {
        // Vanilla updates the local permission set on /op and /deop. Let the server
        // decide whether the new permissions allow editing world defaults.
        if (!saving && minecraft.player != null && requestedPermissions != minecraft.player.permissions()
                && ClientPlayNetworking.canSend(ConfigNetworking.Request.TYPE)) {
            requestedPermissions = minecraft.player.permissions();
            if (baseline == null) {
                status = "loading";
            }
            ClientPlayNetworking.send(new ConfigNetworking.Request(Optional.empty()));
        }
    }

    @Override
    protected void init() {
        refreshPermissions();
        int x = width / 2 - 110;
        int y = height / 2 - 54;
        if (baseline != null) {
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
        // A broadcast from another operator is not an acknowledgement of our save.
        if (saving && !reply.saveResponse()) {
            return;
        }
        if (saving && reply.saved()) {
            onClose();
            return;
        }
        admin = reply.admin();
        EditorConfig current = reply.config();
        if (baseline != null && admin) {
            current = changes().applyTo(current);
        }
        baseline = reply.config();
        gui = current.gui();
        pose = current.pose();
        position = current.position();
        mannequin = current.mannequin();
        status = !admin ? "read_only" : saving ? "failed" : "note";
        saving = false;
        rebuildWidgets();
    }

    private ConfigNetworking.Changes changes() {
        return new ConfigNetworking.Changes(baseline, new EditorConfig(gui, pose, position, mannequin));
    }

    private void save() {
        var changes = changes();
        if (changes.baseline().equals(changes.edited())) {
            onClose();
            return;
        }
        saving = true;
        status = "saving";
        rebuildWidgets();
        ClientPlayNetworking.send(new ConfigNetworking.Request(Optional.of(changes)));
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
