package me.mossfet.morearmorstands.client.model;

import me.mossfet.morearmorstands.MoreArmorStands;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

public class ModEntityModelLayers {
    // This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
    public static final ModelLayerLocation HORSE_ARMOR_STAND = createMain("horse_armor_stand");
    public static final ModelLayerLocation WOLF_ARMOR_STAND = createMain("wolf_armor_stand");

    public static final ModelLayerLocation WOLF_MANNEQUIN = createMain("wolf_mannequin");

    private static ModelLayerLocation createMain(String name) {
        return new ModelLayerLocation(MoreArmorStands.id(name), "main");
    }

    public static void registerModelLayers() {
        ModelLayerRegistry.registerModelLayer(ModEntityModelLayers.HORSE_ARMOR_STAND, HorseArmorStandModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(WOLF_MANNEQUIN, WolfArmorStandModel::createMannequinLayer);
        ModelLayerRegistry.registerModelLayer(ModEntityModelLayers.WOLF_ARMOR_STAND, WolfArmorStandModel::createBodyLayer);
    }
}
