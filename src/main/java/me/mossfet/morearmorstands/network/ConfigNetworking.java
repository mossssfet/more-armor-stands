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

public final class ConfigNetworking {
    private ConfigNetworking() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Reply.TYPE, Reply.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (request, context) -> {
            var player = context.player();
            var server = player.level().getServer();
            boolean admin = server.isSingleplayerOwner(player.nameAndId()) || server.getPlayerList().isOp(player.nameAndId());
            boolean saved = false;
            if (admin && request.update().isPresent()) {
                EditorConfig next = request.update().get();
                saved = next.save(server);
            }
            ServerPlayNetworking.send(player, new Reply(EditorConfig.get(server), admin, saved));
        });
    }

    public record Request(Optional<EditorConfig> update) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(MoreArmorStands.id("editor_config_request"));
        private static final StreamCodec<ByteBuf, Request> CODEC =
                ByteBufCodecs.optional(EditorConfig.CODEC).map(Request::new, Request::update);

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    public record Reply(EditorConfig config, boolean admin, boolean saved) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(MoreArmorStands.id("editor_config_reply"));
        private static final StreamCodec<ByteBuf, Reply> CODEC = StreamCodec.composite(
                EditorConfig.CODEC, Reply::config, ByteBufCodecs.BOOL, Reply::admin,
                ByteBufCodecs.BOOL, Reply::saved, Reply::new);

        @Override
        public Type<Reply> type() {
            return TYPE;
        }
    }
}
