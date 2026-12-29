package me.mossfet.morearmorstands.client.gui;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import me.mossfet.morearmorstands.client.renderer.entity.state.QuadrupedArmorStandRenderState;
import me.mossfet.morearmorstands.client.renderer.entity.state.WolfArmorStandRenderState;
import me.mossfet.morearmorstands.config.EditorConfig;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand.Part;
import me.mossfet.morearmorstands.entity.StandAppearance;
import me.mossfet.morearmorstands.entity.WolfArmorStand;
import me.mossfet.morearmorstands.network.PoseEditor;
import me.mossfet.morearmorstands.network.StandSettings;
import me.mossfet.morearmorstands.network.StandSettings.Offset;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Rotations;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PoseEditorScreen extends Screen {
    private static final String KEY = "screen.morearmorstands.pose.";
    private static final Rotations ZERO = new Rotations(0, 0, 0);
    private final QuadrupedArmorStand stand;
    private final EnumMap<Part, Rotations> original = new EnumMap<>(Part.class);
    private final EnumMap<Part, Rotations> draft = new EnumMap<>(Part.class);
    private final AxisSlider[] sliders = new AxisSlider[3];
    private final int[] offset;
    private int hidden;
    private boolean showBase;
    private boolean gravity;
    private boolean sitting;
    private final EditorConfig config;
    private enum Tab { POSE, POSITION, APPEARANCE, PREVIEW }

    private static final int VISIBLE_VARIANTS = 4;
    private final List<String> variants;
    private final List<String> styles;
    private Tab tab;
    private boolean mannequin;
    private boolean baby;
    private String variant;
    private String style;
    private int otherDetails;
    private boolean dropdown;
    private int firstVariant;
    private boolean draggingPreview;
    private float previewPitch = 0.18F;
    private Button visibility;
    private Part selected = Part.HEAD;
    private float previewYaw = 125;
    private int left;
    private int top;

    public PoseEditorScreen(QuadrupedArmorStand stand, StandSettings settings, EditorConfig config) {
        super(Component.translatable(KEY + "title", stand.getType().getDescription()));
        this.stand = stand;
        this.config = config;
        tab = !config.canEdit() ? Tab.PREVIEW : config.pose() ? Tab.POSE : config.position() ? Tab.POSITION : Tab.APPEARANCE;
        sitting = settings.sitting();
        hidden = settings.hidden();
        variants = stand.mannequinVariants();
        styles = stand.mannequinStyles();
        StandAppearance appearance = settings.appearance();
        mannequin = appearance.mannequin();
        baby = appearance.baby();
        otherDetails = mannequin ? QuadrupedArmorStand.DEFAULT_HIDDEN : 0;
        variant = mannequin ? appearance.variant() : variants.stream().findFirst().orElse("");
        style = mannequin ? appearance.style() : styles.getFirst();
        if (!mannequin && stand instanceof WolfArmorStand wolf) {
            if (variants.contains("minecraft:pale")) {
                variant = "minecraft:pale";
            }
            if (wolf.getCollarColor() != null) {
                style = "tame";
            }
        }
        showBase = settings.base();
        gravity = settings.gravity();
        offset = new int[]{settings.offset().x(), settings.offset().y(), settings.offset().z()};
        for (Part part : Part.values()) {
            original.put(part, stand.getPartPose(part));
        }
        draft.putAll(original);
    }

    @Override
    protected void init() {
        left = (width - 300) / 2;
        top = (height - 214) / 2;
        draggingPreview = false;
        int controls = left + 134;
        tabButton(controls, 44, "rotation", Tab.POSE, config.pose());
        tabButton(controls + 47, 56, "position", Tab.POSITION, config.position());
        tabButton(controls + 106, 60, "appearance", Tab.APPEARANCE, config.mannequin());
        if (tab == Tab.PREVIEW) {
            button(left + 67, 188, 166, CommonComponents.GUI_DONE, this::onClose);
            return;
        }
        if (tab == Tab.APPEARANCE) {
            addAppearanceControls(controls);
        } else {
            addTransformControls(controls);
        }
        button(left, 188, 147, CommonComponents.GUI_CANCEL, this::onClose);
        button(left + 153, 188, 147, CommonComponents.GUI_DONE, this::save);
    }

    private void tabButton(int x, int width, String label, Tab target, boolean enabled) {
        Button button = button(x, 22, width, label, () -> switchMode(target));
        button.active = enabled;
        if (tab == target) {
            button.setMessage(Component.translatable(KEY + label).withStyle(ChatFormatting.UNDERLINE));
        }
        if (!enabled) {
            button.setTooltip(Tooltip.create(Component.translatable(KEY + "disabled")));
        }
    }

    private void addTransformControls(int controls) {
        if (tab == Tab.POSITION) {
            addRenderableWidget(CycleButton.onOffBuilder(gravity).create(controls, top + 48, 166, 20,
                    Component.translatable(KEY + "gravity"), (button, value) -> gravity = value));
            button(controls, 155, 166, "reset_position", () -> {
                Arrays.fill(offset, 0);
                refreshControls();
            });
        } else {
            var selector = addRenderableWidget(CycleButton.<Part>builder(
                    part -> Component.translatable(KEY + part.name().toLowerCase(Locale.ROOT)), selected)
                    .withValues(Part.values()).displayOnlyValue()
                    .create(controls + 23, top + 48, 120, 20, Component.translatable(KEY + "part"), (button, part) -> {
                        selected = part;
                        refreshControls();
                    }));
            button(controls, 48, 20, Component.literal("<"), () -> stepPart(selector, -1))
                    .setTooltip(Tooltip.create(Component.translatable(KEY + "previous_part")));
            button(controls + 146, 48, 20, Component.literal(">"), () -> stepPart(selector, 1))
                    .setTooltip(Tooltip.create(Component.translatable(KEY + "next_part")));
            if (stand instanceof WolfArmorStand) {
                addRenderableWidget(CycleButton.onOffBuilder(sitting).create(left, top + 132, 126, 20,
                        Component.translatable(KEY + "sitting"), (button, value) -> sitting = value));
            }
            visibility = button(left, 155, 61, "hide", () -> {
                hidden ^= selected.mask();
                refreshControls();
            });
            addRenderableWidget(CycleButton.onOffBuilder(showBase).create(left + 65, top + 155, 61, 20,
                    Component.translatable(KEY + "base"), (button, value) -> showBase = value));
            button(controls, 155, 81, "reset_part", () -> {
                draft.put(selected, ZERO);
                hidden = (hidden & ~selected.mask()) | (defaultHidden() & selected.mask());
                refreshControls();
            });
            button(controls + 85, 155, 81, "reset_all", () -> {
                draft.replaceAll((part, pose) -> ZERO);
                sitting = false;
                hidden = defaultHidden();
                showBase = true;
                rebuildWidgets();
            });
        }
        for (int axis = 0; axis < sliders.length; axis++) {
            int y = 75 + axis * 25;
            AxisSlider slider = addRenderableWidget(new AxisSlider(controls + 23, top + y, axis));
            sliders[axis] = slider;
            button(controls, y, 20, Component.literal("-"), () -> slider.step(-1));
            button(controls + 146, y, 20, Component.literal("+"), () -> slider.step(1));
        }
        refreshControls();
    }

    private void stepPart(CycleButton<Part> selector, int direction) {
        Part[] parts = Part.values();
        selected = parts[Math.floorMod(selected.ordinal() + direction, parts.length)];
        selector.setValue(selected);
        refreshControls();
    }

    private int defaultHidden() {
        return mannequin ? 0 : QuadrupedArmorStand.DEFAULT_HIDDEN;
    }

    private StandAppearance appearance() {
        return mannequin ? new StandAppearance(variant, style, baby) : StandAppearance.wood(baby);
    }

    private void switchMode(Tab next) {
        if (tab == next) {
            return;
        }
        tab = next;
        dropdown = false;
        rebuildWidgets();
    }

    private void addAppearanceControls(int x) {
        addRenderableWidget(CycleButton.onOffBuilder(mannequin).create(x, top + 48, 166, 20,
                Component.translatable(KEY + "mannequin"), (button, enabled) -> {
                    // Give the animal its ears and tail while retaining the wood display's settings.
                    int details = hidden & QuadrupedArmorStand.DEFAULT_HIDDEN;
                    hidden = (hidden & ~QuadrupedArmorStand.DEFAULT_HIDDEN) | otherDetails;
                    otherDetails = details;
                    mannequin = enabled;
                    dropdown = false;
                    rebuildWidgets();
                })).active = !variants.isEmpty();
        if (!dropdown) {
            var age = addRenderableWidget(CycleButton.onOffBuilder(baby).create(x, top + (mannequin ? 126 : 74), 166, 20,
                    Component.translatable(KEY + "baby"), (button, value) -> baby = value));
            if (!baby && stand.hasDisplayEquipment()) {
                age.active = false;
                age.setTooltip(Tooltip.create(Component.translatable(KEY + "remove_equipment")));
            }
        }
        if (!mannequin) {
            return;
        }
        button(x, 74, 166, Component.translatable(KEY + "variant", variantName(variant))
                .append(dropdown ? " ^" : " v"), () -> {
            dropdown = !dropdown;
            firstVariant = Math.max(0, Math.min(variants.indexOf(variant), variants.size() - VISIBLE_VARIANTS));
            rebuildWidgets();
        });
        if (!dropdown) {
            addRenderableWidget(CycleButton.<String>builder(value -> Component.translatable(KEY + "style." + value), style)
                    .withValues(styles).create(x, top + 100, 166, 20,
                            Component.translatable(KEY + (stand instanceof WolfArmorStand ? "expression" : "markings")),
                            (button, value) -> style = value));
            if (config.pose()) {
                addRenderableWidget(CycleButton.onOffBuilder(showBase).create(x, top + 152, 166, 20,
                        Component.translatable(KEY + "base"), (button, value) -> showBase = value));
            }
            return;
        }

        boolean scrollable = variants.size() > VISIBLE_VARIANTS;
        for (int i = 0; i < Math.min(VISIBLE_VARIANTS, variants.size()); i++) {
            String option = variants.get(firstVariant + i);
            button(x, 95 + i * 20, scrollable ? 144 : 166, variantName(option), () -> {
                variant = option;
                dropdown = false;
                rebuildWidgets();
            }).active = !option.equals(variant);
        }
        if (scrollable) {
            button(x + 146, 95, 20, Component.literal("^"), () -> scrollVariants(-1)).active = firstVariant > 0;
            button(x + 146, 155, 20, Component.literal("v"), () -> scrollVariants(1)).active =
                    firstVariant + VISIBLE_VARIANTS < variants.size();
        }
    }

    private Component variantName(String id) {
        String name = id.startsWith("minecraft:") ? id.substring(10) : id;
        String fallback = Character.toUpperCase(name.charAt(0)) + name.substring(1).replace('_', ' ');
        return Component.translatableWithFallback(KEY + "variant." + name.replace(':', '.'), fallback);
    }

    private void scrollVariants(int amount) {
        firstVariant = Math.clamp(firstVariant + amount, 0, Math.max(0, variants.size() - VISIBLE_VARIANTS));
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dropdown && dy != 0) {
            scrollVariants(dy > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (dropdown && event.isEscape()) {
            dropdown = false;
            rebuildWidgets();
            return true;
        }
        return super.keyPressed(event);
    }

    private Button button(int x, int y, int width, String key, Runnable action) {
        return button(x, y, width, Component.translatable(KEY + key), action);
    }

    private Button button(int x, int y, int width, Component label, Runnable action) {
        return addRenderableWidget(Button.builder(label, button -> action.run()).bounds(x, top + y, width, 20).build());
    }

    private void refreshControls() {
        if (tab != Tab.POSITION) {
            visibility.setMessage(Component.translatable(KEY + ((hidden & selected.mask()) == 0 ? "hide" : "show")));
        }
        Rotations pose = draft.get(selected);
        sliders[0].showValue(pose.x());
        sliders[1].showValue(pose.y());
        sliders[2].showValue(pose.z());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.isLeftMouse() && event.x() >= left && event.x() < left + 126
                && event.y() >= top + 22 && event.y() < top + 130) {
            draggingPreview = true;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingPreview && event.isLeftMouse()) {
            previewYaw = Mth.wrapDegrees(previewYaw + (float) dx * 1.5F);
            previewPitch = Math.clamp(previewPitch + (float) dy * 0.018F, -Mth.HALF_PI, Mth.HALF_PI);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingPreview && event.isLeftMouse()) {
            draggingPreview = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    private void save() {
        // Preserve unrelated edits made by commands or other players while this screen was open.
        EnumMap<Part, Rotations> changes = new EnumMap<>(draft);
        changes.entrySet().removeIf(entry -> entry.getValue().equals(original.get(entry.getKey())));
        StandSettings settings = new StandSettings(hidden, showBase, gravity, sitting, new Offset(offset[0], offset[1], offset[2]), appearance());
        ClientPlayNetworking.send(new PoseEditor.Save(stand.getUUID(), changes, Optional.of(settings)));
        super.onClose();
    }

    @Override
    public void onClose() {
        // Cancel and Escape release the server-side edit session without applying the draft.
        if (minecraft.player != null && minecraft.level == stand.level()) {
            ClientPlayNetworking.send(new PoseEditor.Save(stand.getUUID(), Map.of(), Optional.empty()));
        }
        super.onClose();
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (minecraft.player == null || !minecraft.player.isAlive() || !stand.isAlive() || stand.isMarker()
                || stand.level() != minecraft.level || !minecraft.player.isWithinEntityInteractionRange(stand, 0)) {
            onClose();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.fill(left - 6, top - 6, left + 306, top + 214, 0xE016161A);
        graphics.centeredText(font, title, width / 2, top + 4, 0xFFFFFFFF);
        graphics.fill(left, top + 22, left + 126, top + 130, 0xFF28282F);
        if (tab != Tab.POSE || !(stand instanceof WolfArmorStand)) {
            graphics.centeredText(font, Component.translatable(KEY + "drag"), left + 63, top + 136, 0xFFE0E0E0);
        }
        if (tab == Tab.POSITION) {
            graphics.centeredText(font, Component.translatable(KEY + "limits"), left + 63, top + 155, 0xFFFFFFFF);
            graphics.centeredText(font, Component.translatable(KEY + "step"), left + 63, top + 167, 0xFFBBBBBB);
        }
        if (tab == Tab.PREVIEW) {
            graphics.centeredText(font, Component.translatable(KEY + "preview"), left + 217, top + 85, 0xFFFFFFFF);
            graphics.centeredText(font, Component.translatable(KEY + "no_edits"), left + 217, top + 100, 0xFFBBBBBB);
        }
        drawPreview(graphics);
        super.extractRenderState(graphics);
    }

    private void drawPreview(GuiGraphicsExtractor graphics) {
        var renderer = minecraft.getEntityRenderDispatcher().getRenderer(stand);
        if (!(renderer.createRenderState(stand, 1) instanceof QuadrupedArmorStandRenderState state)) {
            return;
        }
        // Change only the GUI snapshot. The world entity remains server-authoritative.
        state.setAppearance(stand, appearance());
        if (state instanceof WolfArmorStandRenderState wolf) {
            wolf.sitting = sitting;
        }
        state.poses.putAll(draft);
        state.hiddenParts = hidden;
        state.showBasePlate = showBase;
        state.shadowPieces.clear();
        state.nameTag = null;
        state.outlineColor = 0;
        state.bodyRot = previewYaw;
        state.wiggle = QuadrupedArmorStand.WOBBLE_TIME;
        state.isInvisible = false;
        state.isInvisibleToPlayer = false;
        float height = stand.getType().getDimensions().height();
        float scale = tab == Tab.POSITION ? 82 / (height * state.scale + 1.5F) : 70 / height;
        if (tab != Tab.POSITION) {
            state.scale = 1;
        }
        Quaternionf tilt = new Quaternionf().rotateX(previewPitch);
        Quaternionf rotation = new Quaternionf().rotateZ(Mth.PI).mul(tilt);
        // Orbit the center of the stand and project the world-axis offsets into the same view.
        Vector3f center = new Vector3f(0, height * state.scale / 2, 0);
        if (tab == Tab.POSITION) {
            Vector3f displacement = new Vector3f(offset[0], offset[1], offset[2]).div(Offset.UNITS);
            center.sub(displacement.rotateY((stand.getYRot() - previewYaw) * Mth.DEG_TO_RAD));
        }
        graphics.entity(state, scale, rotation.transform(center).negate(), rotation, tilt,
                left, top + 22, left + 126, top + 130);
    }

    private final class AxisSlider extends AbstractSliderButton {
        private final int axis;
        private final int limit;

        AxisSlider(int x, int y, int axis) {
            super(x, y, 120, 20, Component.empty(), 0.5);
            this.axis = axis;
            limit = tab == Tab.POSITION ? Offset.LIMIT : 180;
        }

        void showValue(float angle) {
            double current = tab == Tab.POSITION ? offset[axis] : Mth.wrapDegrees(angle);
            value = (current + limit) / (2 * limit);
            updateMessage();
        }

        private int units() {
            return (int) Math.round(value * 2 * limit) - limit;
        }

        void step(int delta) {
            setValue((units() + delta + limit) / (2.0 * limit));
        }

        @Override
        protected void updateMessage() {
            String amount = tab == Tab.POSITION ? String.format(Locale.ROOT, "%+.2f", (double) units() / Offset.UNITS) : units() + " deg";
            setMessage(Component.literal("XYZ".charAt(axis) + "  " + amount));
        }

        @Override
        protected void applyValue() {
            if (tab == Tab.POSITION) {
                offset[axis] = units();
                return;
            }
            Rotations old = draft.get(selected);
            draft.put(selected, new Rotations(axis == 0 ? units() : old.x(), axis == 1 ? units() : old.y(), axis == 2 ? units() : old.z()));
        }
    }
}
