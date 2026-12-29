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
            for (String action : List.of("grant", "revoke", "reset")) {
                var targets = Commands.argument("players", GameProfileArgument.gameProfile())
                        .executes(ctx -> update(ctx, action, action.equals("reset") ? "all" : "gui"));
                for (String feature : FEATURES) {
                    targets.then(Commands.literal(feature).executes(ctx -> update(ctx, action, feature)));
                }
                root.then(Commands.literal(action).then(targets));
            }
            dispatcher.register(root);
        });
    }

    private static int update(CommandContext<CommandSourceStack> ctx, String action, String feature)
            throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer operator = source.getPlayerOrException();
        if (!source.getServer().getPlayerList().isOp(operator.nameAndId())) {
            source.sendFailure(Component.translatable("commands.morearmorstands.operator_required"));
            return 0;
        }
        ServerLevel world = source.getServer().overworld();
        var overrides = new HashMap<>(world.getAttachedOrElse(OVERRIDES, Map.of()));
        int count = 0;
        for (NameAndId player : GameProfileArgument.getGameProfiles(ctx, "players")) {
            var previous = overrides.getOrDefault(player.id(), Map.of());
            var rules = new HashMap<>(previous);
            if (feature.equals("all")) {
                rules.clear();
            } else if (action.equals("reset")) {
                rules.remove(feature);
            } else {
                rules.put(feature, action.equals("grant"));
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
