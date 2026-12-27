package me.mossfet.morearmorstands;

import me.mossfet.morearmorstands.client.model.ModEntityModelLayers;
import me.mossfet.morearmorstands.client.renderer.entity.HorseArmorStandRenderer;
import me.mossfet.morearmorstands.client.renderer.entity.WolfArmorStandRenderer;
import me.mossfet.morearmorstands.registry.ModEntityTypes;
import net.fabricmc.api.ClientModInitializer;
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
    }

    private static <T extends Entity> void register(EntityType<T> type, EntityRendererProvider<T> renderer) {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), renderer);
    }
}
