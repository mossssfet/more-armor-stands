package me.mossfet.morearmorstands.network;

import io.netty.buffer.ByteBuf;
import java.util.Optional;
import me.mossfet.morearmorstands.MoreArmorStands;
import me.mossfet.morearmorstands.config.EditorConfig;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class ConfigNetworking {
    private ConfigNetworking() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Reply.TYPE, Reply.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (request, context) -> {
            var player = context.player();
            var server = player.level().getServer();
            boolean saving = request.update().isPresent();
            boolean saved = false;
            if (saving && isAdmin(player)) {
                // Merge against the latest settings even if a broadcast is still in flight.
                EditorConfig next = request.update().get().applyTo(EditorConfig.get(server));
                saved = next.save(server);
            }
            EditorConfig current = EditorConfig.get(server);
            ServerPlayNetworking.send(player, new Reply(current, isAdmin(player), saving, saved));
            if (saved) {
                for (var other : server.getPlayerList().getPlayers()) {
                    if (other != player && ServerPlayNetworking.canSend(other, Reply.TYPE)) {
                        ServerPlayNetworking.send(other, new Reply(current, isAdmin(other), false, false));
                    }
                }
            }
        });
    }

    private static boolean isAdmin(ServerPlayer player) {
        var server = player.level().getServer();
        return server.isSingleplayerOwner(player.nameAndId()) || server.getPlayerList().isOp(player.nameAndId());
    }

    public record Changes(EditorConfig baseline, EditorConfig edited) {
        private static final StreamCodec<ByteBuf, Changes> CODEC = StreamCodec.composite(
                EditorConfig.CODEC, Changes::baseline, EditorConfig.CODEC, Changes::edited, Changes::new);

        public EditorConfig applyTo(EditorConfig current) {
            return new EditorConfig(
                    edited.gui() != baseline.gui() ? edited.gui() : current.gui(),
                    edited.pose() != baseline.pose() ? edited.pose() : current.pose(),
                    edited.position() != baseline.position() ? edited.position() : current.position(),
                    edited.mannequin() != baseline.mannequin() ? edited.mannequin() : current.mannequin());
        }
    }

    public record Request(Optional<Changes> update) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(MoreArmorStands.id("editor_config_request_v2"));
        private static final StreamCodec<ByteBuf, Request> CODEC =
                ByteBufCodecs.optional(Changes.CODEC).map(Request::new, Request::update);

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    public record Reply(EditorConfig config, boolean admin, boolean saveResponse, boolean saved) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(MoreArmorStands.id("editor_config_reply_v2"));
        private static final StreamCodec<ByteBuf, Reply> CODEC = StreamCodec.composite(
                EditorConfig.CODEC, Reply::config, ByteBufCodecs.BOOL, Reply::admin,
                ByteBufCodecs.BOOL, Reply::saveResponse, ByteBufCodecs.BOOL, Reply::saved, Reply::new);

        @Override
        public Type<Reply> type() {
            return TYPE;
        }
    }
}
