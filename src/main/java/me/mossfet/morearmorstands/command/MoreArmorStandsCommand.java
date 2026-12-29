package me.mossfet.morearmorstands.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.mossfet.morearmorstands.MoreArmorStands;
import me.mossfet.morearmorstands.config.EditorConfig;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;

public final class MoreArmorStandsCommand {
    private static final AttachmentType<Set<UUID>> LEGACY_EDITORS = AttachmentRegistry.createPersistent(
            MoreArmorStands.id("pose_editors"), UUIDUtil.CODEC.listOf().xmap(Set::copyOf, List::copyOf));
    private static final AttachmentType<Map<UUID, Map<String, Boolean>>> OVERRIDES = AttachmentRegistry.createPersistent(
            MoreArmorStands.id("editor_overrides"), Codec.unboundedMap(UUIDUtil.STRING_CODEC,
                    Codec.unboundedMap(Codec.STRING, Codec.BOOL)));
    private static final List<String> FEATURES = List.of("gui", "pose", "position", "mannequin");

    private MoreArmorStandsCommand() {}

    public static EditorConfig effectiveConfig(ServerPlayer player) {
        var server = player.level().getServer();
        var overrides = server.overworld().getAttachedOrElse(OVERRIDES, Map.of());
        return EditorConfig.resolve(server, overrides.getOrDefault(player.getUUID(), Map.of()));
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerLevel world = server.overworld();
            Set<UUID> editors = world.getAttachedOrElse(LEGACY_EDITORS, Set.of());
            if (!editors.isEmpty()) {
                var overrides = new HashMap<>(world.getAttachedOrElse(OVERRIDES, Map.of()));
                editors.forEach(id -> overrides.putIfAbsent(id, Map.of("gui", true)));
                world.setAttached(OVERRIDES, Map.copyOf(overrides));
                world.removeAttached(LEGACY_EDITORS);
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
            var root = Commands.literal("morearmorstands")
                    .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_MODERATORS));
            root.then(Commands.literal("check").then(Commands.argument("player", GameProfileArgument.gameProfile())
                    .executes(MoreArmorStandsCommand::check)));
            for (String action : List.of("grant", "revoke", "reset")) {
                var targets = Commands.argument("players", GameProfileArgument.gameProfile())
                        .executes(ctx -> update(ctx, action, action.equals("reset") ? "all" : "gui"));
                targets.then(Commands.literal("all").executes(ctx -> update(ctx, action, "all")));
                for (String feature : FEATURES) {
                    targets.then(Commands.literal(feature).executes(ctx -> update(ctx, action, feature)));
                }
                root.then(Commands.literal(action).then(targets));
            }
            dispatcher.register(root);
        });
    }

    private static boolean isOperator(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer operator = source.getPlayerOrException();
        if (source.getServer().getPlayerList().isOp(operator.nameAndId())) {
            return true;
        }
        source.sendFailure(Component.translatable("commands.morearmorstands.operator_required"));
        return false;
    }

    private static int check(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        if (!isOperator(source)) {
            return 0;
        }
        var server = source.getServer();
        var overrides = server.overworld().getAttachedOrElse(OVERRIDES, Map.of());
        var targets = GameProfileArgument.getGameProfiles(ctx, "player");
        for (NameAndId player : targets) {
            var rules = overrides.getOrDefault(player.id(), Map.of());
            EditorConfig config = EditorConfig.resolve(server, rules);
            source.sendSuccess(() -> Component.translatable("commands.morearmorstands.check", player.name()), false);
            report(source, rules, "gui", config.gui());
            report(source, rules, "pose", config.pose());
            report(source, rules, "position", config.position());
            report(source, rules, "mannequin", config.mannequin());
            if (!config.gui()) {
                source.sendSuccess(() -> Component.translatable("commands.morearmorstands.gui_off"), false);
            } else if (!config.canEdit()) {
                source.sendSuccess(() -> Component.translatable("screen.morearmorstands.pose.preview"), false);
            }
        }
        return targets.size();
    }

    private static void report(CommandSourceStack source, Map<String, Boolean> rules, String feature, boolean enabled) {
        String origin = rules.containsKey(feature) ? "overridden" : "inherited";
        source.sendSuccess(() -> Component.translatable("commands.morearmorstands.setting",
                Component.translatable("screen.morearmorstands.config." + feature),
                Component.translatable(enabled ? "options.on" : "options.off"),
                Component.translatable("commands.morearmorstands." + origin)), false);
    }

    private static int update(CommandContext<CommandSourceStack> ctx, String action, String feature)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        if (!isOperator(source)) {
            return 0;
        }
        ServerLevel world = source.getServer().overworld();
        var overrides = new HashMap<>(world.getAttachedOrElse(OVERRIDES, Map.of()));
        List<String> features = feature.equals("all") ? FEATURES : List.of(feature);
        int count = 0;
        for (NameAndId player : GameProfileArgument.getGameProfiles(ctx, "players")) {
            var previous = overrides.getOrDefault(player.id(), Map.of());
            var rules = new HashMap<>(previous);
            for (String key : features) {
                if (action.equals("reset")) {
                    rules.remove(key);
                } else {
                    rules.put(key, action.equals("grant"));
                }
            }
            boolean changed = !previous.equals(rules);
            if (changed) {
                count++;
                if (rules.isEmpty()) {
                    overrides.remove(player.id());
                } else {
                    overrides.put(player.id(), Map.copyOf(rules));
                }
            }
            source.sendSuccess(() -> Component.translatable("commands.morearmorstands." + action,
                    player.name(), feature), changed);
        }
        if (count > 0) {
            world.setAttached(OVERRIDES, Map.copyOf(overrides));
        }
        return count;
    }
}
