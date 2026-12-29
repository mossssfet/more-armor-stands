package me.mossfet.morearmorstands.network;

import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import me.mossfet.morearmorstands.MoreArmorStands;
import me.mossfet.morearmorstands.command.MoreArmorStandsCommand;
import me.mossfet.morearmorstands.config.EditorConfig;
import me.mossfet.morearmorstands.entity.WolfArmorStand;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand.Part;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Rotations;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PoseEditor {
    // Only accept a save for the stand the server most recently opened for this player.
    private static final Map<ServerPlayer, Session> OPEN = new WeakHashMap<>();

    private record Session(UUID stand, Vec3 position, Vec3 origin, StandSettings initial) {}

    private PoseEditor() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Save.TYPE, Save.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Save.TYPE, (packet, context) -> {
            ServerPlayer player = context.player();
            Session session = OPEN.get(player);
            if (session == null || !session.stand().equals(packet.stand())) {
                return;
            }
            OPEN.remove(player);
            if (packet.settings().isEmpty()) {
                return;
            }
            EditorConfig config = MoreArmorStandsCommand.effectiveConfig(player);
            if (!config.available()) {
                return;
            }
            if (!(player.level().getEntity(packet.stand()) instanceof QuadrupedArmorStand stand)
                    || !canEdit(player, stand)) {
                player.sendOverlayMessage(Component.translatable("screen.morearmorstands.pose.denied"));
                return;
            }

            StandSettings initial = session.initial();
            StandSettings settings = packet.settings().get();
            if (!permitted(config, initial, settings, packet.changes().isEmpty())
                    || (settings.sitting() && !(stand instanceof WolfArmorStand))) {
                player.sendOverlayMessage(Component.translatable("screen.morearmorstands.pose.denied"));
                return;
            }
            if (settings.appearance().baby() && stand.hasDisplayEquipment()) {
                player.sendOverlayMessage(Component.translatable("screen.morearmorstands.pose.remove_equipment"));
                return;
            }
            if (!stand.supportsAppearance(settings.appearance())) {
                player.sendOverlayMessage(Component.translatable("screen.morearmorstands.pose.invalid_variant"));
                return;
            }
            if (!settings.offset().equals(initial.offset()) && !move(player, stand, session, settings.offset())) {
                player.sendOverlayMessage(Component.translatable("screen.morearmorstands.pose.blocked"));
                return;
            }
            if (!settings.appearance().equals(initial.appearance())) {
                stand.setAppearance(settings.appearance());
            }
            int changed = initial.hidden() ^ settings.hidden();
            stand.setHiddenParts((stand.hiddenParts() & ~changed) | (settings.hidden() & changed));
            if (settings.base() != initial.base()) {
                stand.setNoBasePlate(!settings.base());
            }
            if (settings.gravity() != initial.gravity()) {
                stand.setNoGravity(!settings.gravity());
                stand.setDeltaMovement(Vec3.ZERO);
            }
            if (stand instanceof WolfArmorStand wolf && settings.sitting() != initial.sitting()) {
                wolf.setSitting(settings.sitting());
            }
            packet.changes().forEach(stand::setPartPose);
        });
    }

    public static void open(ServerPlayer player, QuadrupedArmorStand stand) {
        EditorConfig config = MoreArmorStandsCommand.effectiveConfig(player);
        if (!config.available()) {
            return;
        }
        if (!canEdit(player, stand) || !ServerPlayNetworking.canSend(player, Open.TYPE)) {
            player.sendOverlayMessage(Component.translatable("screen.morearmorstands.pose.denied"));
            return;
        }
        Vec3 anchor = stand.editorOrigin();
        Vec3 origin = new Vec3(axisOrigin(anchor.x, stand.getX()), axisOrigin(anchor.y, stand.getY()),
                axisOrigin(anchor.z, stand.getZ()));
        StandSettings settings = StandSettings.capture(stand, origin);
        OPEN.put(player, new Session(stand.getUUID(), stand.position(), origin, settings));
        ServerPlayNetworking.send(player, new Open(stand.getUUID(), settings, config));
    }

    // If physics or a command moved the stand out of its editing area, rebase only that axis.
    private static double axisOrigin(double anchor, double current) {
        double limit = (double) StandSettings.Offset.LIMIT / StandSettings.Offset.UNITS;
        return Math.abs(anchor - current) <= limit + 1.0E-6 ? anchor : current;
    }

    private static boolean permitted(EditorConfig config, StandSettings before, StandSettings after, boolean noRotations) {
        if (!config.position() && (before.gravity() != after.gravity() || !before.offset().equals(after.offset()))) {
            return false;
        }
        if (!config.mannequin() && !before.appearance().equals(after.appearance())) {
            return false;
        }
        if (config.pose()) {
            return true;
        }
        // Switching appearance can restore the default ears and tail, even with Pose locked.
        int hidden = before.hidden();
        if (before.appearance().mannequin() != after.appearance().mannequin()) {
            hidden = after.appearance().mannequin() ? hidden & ~QuadrupedArmorStand.DEFAULT_HIDDEN
                    : hidden | QuadrupedArmorStand.DEFAULT_HIDDEN;
        }
        return noRotations && before.sitting() == after.sitting() && before.base() == after.base()
                && hidden == after.hidden();
    }

    private static boolean canEdit(ServerPlayer player, QuadrupedArmorStand stand) {
        return player.isAlive() && !player.isSpectator() && player.mayBuild()
                && stand.isAlive() && !stand.isMarker() && player.level() == stand.level()
                && player.mayInteract(player.level(), stand.blockPosition())
                && player.isWithinEntityInteractionRange(stand, 0) && player.hasLineOfSight(stand);
    }

    private static boolean move(ServerPlayer player, QuadrupedArmorStand stand, Session session, StandSettings.Offset offset) {
        if (!offset.valid() || stand.isPassenger() || stand.isVehicle()
                || stand.position().distanceToSqr(session.position()) > 1.0E-8) {
            return false;
        }
        ServerLevel level = player.level();
        Vec3 delta = session.origin().add(offset.blocks()).subtract(stand.position());
        AABB path = stand.getBoundingBox().expandTowards(delta);
        if (path.minY < level.getMinY() || path.maxY > level.getMaxY() + 1
                || !level.getWorldBorder().isWithinBounds(path) || !level.noCollision(stand, path)
                || !player.isWithinEntityInteractionRange(stand.getBoundingBox().move(delta), 0)) {
            return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(path.deflate(1.0E-6))) {
            if (!player.mayInteract(level, pos)) {
                return false;
            }
        }
        stand.setEditorOrigin(session.origin());
        stand.move(MoverType.PLAYER, delta);
        return true;
    }

    public record Open(UUID stand, StandSettings settings, EditorConfig config) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(MoreArmorStands.id("open_pose_editor"));
        private static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Open::stand, StandSettings.CODEC, Open::settings, EditorConfig.CODEC, Open::config, Open::new);

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    public record Save(UUID stand, Map<Part, Rotations> changes, Optional<StandSettings> settings) implements CustomPacketPayload {
        public static final Type<Save> TYPE = new Type<>(MoreArmorStands.id("save_pose"));
        private static final StreamCodec<ByteBuf, Map<Part, Rotations>> CHANGES = ByteBufCodecs.map(
                size -> new EnumMap<>(Part.class), ByteBufCodecs.enumCodec(Part.class, Part::ordinal),
                Rotations.STREAM_CODEC, Part.values().length);
        private static final StreamCodec<ByteBuf, Save> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Save::stand, CHANGES, Save::changes,
                ByteBufCodecs.optional(StandSettings.CODEC), Save::settings, Save::new);

        @Override
        public Type<Save> type() {
            return TYPE;
        }
    }
}
