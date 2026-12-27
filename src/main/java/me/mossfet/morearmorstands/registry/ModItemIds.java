package me.mossfet.morearmorstands.registry;

import me.mossfet.morearmorstands.MoreArmorStands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class ModItemIds {

    public static final ResourceKey<Item> HORSE_ARMOR_STAND = create("horse_armor_stand");
    public static final ResourceKey<Item> WOLF_ARMOR_STAND = create("wolf_armor_stand");

    public static ResourceKey<Item> create(String name) {
        // Create the item key.
        return ResourceKey.create(Registries.ITEM, MoreArmorStands.id(name));
    }
}
