package me.mossfet.morearmorstands.registry;

import me.mossfet.morearmorstands.item.QuadrupedArmorStandItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.function.Function;

public class ModItems {

    public static final Item HORSE_ARMOR_STAND = register(
            ModItemIds.HORSE_ARMOR_STAND,
            properties -> new QuadrupedArmorStandItem<>(properties, ModEntityTypes.HORSE_ARMOR_STAND),
            new Item.Properties().stacksTo(16)
    );

    public static final Item WOLF_ARMOR_STAND = register(
            ModItemIds.WOLF_ARMOR_STAND,
            properties -> new QuadrupedArmorStandItem<>(properties, ModEntityTypes.WOLF_ARMOR_STAND),
            new Item.Properties().stacksTo(16)
    );

    public static Item register(ResourceKey<Item> itemKey, Function<Item.Properties, Item> itemFactory, Item.Properties settings) {
        // Create the item instance.
        Item item = itemFactory.apply(settings.setId(itemKey));

        // Register the item.
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);

        return item;
    }

    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(creativeTab -> {
            creativeTab.accept(ModItems.HORSE_ARMOR_STAND);
            creativeTab.accept(ModItems.WOLF_ARMOR_STAND);
        });
    }
}
