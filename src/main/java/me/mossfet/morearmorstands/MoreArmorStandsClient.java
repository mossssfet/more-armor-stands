package me.mossfet.morearmorstands;

import me.mossfet.morearmorstands.client.gui.EditorConfigScreen;
import me.mossfet.morearmorstands.client.gui.PoseEditorScreen;
import me.mossfet.morearmorstands.network.ConfigNetworking;
import me.mossfet.morearmorstands.client.model.ModEntityModelLayers;
import me.mossfet.morearmorstands.client.renderer.entity.HorseArmorStandRenderer;
import me.mossfet.morearmorstands.client.renderer.entity.WolfArmorStandRenderer;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import me.mossfet.morearmorstands.network.PoseEditor;
import me.mossfet.morearmorstands.registry.ModEntityTypes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public class MoreArmorStandsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModEntityModelLayers.registerModelLayers();
        register(ModEntityTypes.HORSE_ARMOR_STAND, HorseArmorStandRenderer::new);
        register(ModEntityTypes.WOLF_ARMOR_STAND, WolfArmorStandRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(ConfigNetworking.Reply.TYPE, (packet, context) -> {
            if (context.client().gui.screen() instanceof EditorConfigScreen screen) {
                screen.receive(packet);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(PoseEditor.Open.TYPE, (packet, context) -> {
            if (context.player().level().getEntity(packet.stand()) instanceof QuadrupedArmorStand stand) {
                context.client().gui.setScreen(new PoseEditorScreen(stand, packet.settings(), packet.config()));
            }
        });
    }

    private static <T extends Entity> void register(EntityType<T> type, EntityRendererProvider<T> renderer) {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), renderer);
    }
}
