package me.mossfet.morearmorstands.config;

import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Properties;
import me.mossfet.morearmorstands.MoreArmorStands;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public record EditorConfig(boolean gui, boolean pose, boolean position, boolean mannequin) {
    public static final StreamCodec<ByteBuf, EditorConfig> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, EditorConfig::gui, ByteBufCodecs.BOOL, EditorConfig::pose,
            ByteBufCodecs.BOOL, EditorConfig::position, ByteBufCodecs.BOOL, EditorConfig::mannequin, EditorConfig::new);
    private static final AttachmentType<EditorConfig> CURRENT = AttachmentRegistry.create(MoreArmorStands.id("editor_config"));
    private static final EditorConfig DISABLED = new EditorConfig(false, false, false, false);

    public boolean available() {
        return gui && (pose || position || mannequin);
    }

    public static EditorConfig get(MinecraftServer server) {
        return server.overworld().getAttachedOrElse(CURRENT, DISABLED);
    }

    public static EditorConfig resolve(MinecraftServer server, Map<String, Boolean> overrides) {
        // A failed load must remain closed even when a player has explicit grants.
        if (!server.overworld().hasAttached(CURRENT)) {
            return DISABLED;
        }
        EditorConfig defaults = get(server);
        return new EditorConfig(overrides.getOrDefault("gui", defaults.gui()), overrides.getOrDefault("pose", defaults.pose()),
                overrides.getOrDefault("position", defaults.position()), overrides.getOrDefault("mannequin", defaults.mannequin()));
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("morearmorstands.properties");
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Path path = file(server);
            if (Files.notExists(path)) {
                new EditorConfig(false, true, true, true).save(server);
                return;
            }
            Properties values = new Properties();
            try (var reader = Files.newBufferedReader(path)) {
                values.load(reader);
                server.overworld().setAttached(CURRENT, new EditorConfig(
                        flag(values, "gui"), flag(values, "pose"), flag(values, "position"), flag(values, "mannequin")));
            } catch (IOException | IllegalArgumentException error) {
                MoreArmorStands.LOGGER.error("Cannot read {}. Stand editing disabled.", path, error);
            }
        });
    }

    private static boolean flag(Properties values, String key) {
        return switch (values.getProperty(key, key.equals("gui") ? "false" : "true").strip().toLowerCase(java.util.Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Expected true or false for " + key);
        };
    }

    public boolean save(MinecraftServer server) {
        Path path = file(server);
        try {
            Path temp = Files.createTempFile(path.getParent(), "morearmorstands", ".tmp");
            try {
                Files.writeString(temp, """
                        # More Armor Stands - edit while the world is closed or use Mod Menu in game
                        gui=%b
                        pose=%b
                        position=%b
                        mannequin=%b
                        """.formatted(gui, pose, position, mannequin));
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
            server.overworld().setAttached(CURRENT, this);
            return true;
        } catch (IOException error) {
            MoreArmorStands.LOGGER.error("Cannot save {}", path, error);
            return false;
        }
    }
}
