package me.mossfet.morearmorstands.registry;

import me.mossfet.morearmorstands.MoreArmorStands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;

public class ModEntityTypeIds {
    public static final ResourceKey<EntityType<?>> HORSE_ARMOR_STAND = create("horse_armor_stand");
    public static final ResourceKey<EntityType<?>> WOLF_ARMOR_STAND = create("wolf_armor_stand");

    private static ResourceKey<EntityType<?>> create(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, MoreArmorStands.id(name));
    }
}
