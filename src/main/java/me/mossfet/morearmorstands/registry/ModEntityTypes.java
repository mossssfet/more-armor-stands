package me.mossfet.morearmorstands.registry;

import me.mossfet.morearmorstands.entity.HorseArmorStand;
import me.mossfet.morearmorstands.entity.WolfArmorStand;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

public class ModEntityTypes {
    public static final EntityType<HorseArmorStand> HORSE_ARMOR_STAND = register(
            ModEntityTypeIds.HORSE_ARMOR_STAND,
            EntityType.Builder.<HorseArmorStand>of(HorseArmorStand::new, MobCategory.MISC).sized(1.4F, 2.0F).eyeHeight(1.85F).clientTrackingRange(10),
            HorseArmorStand.createAttributes()
    );

    public static final EntityType<WolfArmorStand> WOLF_ARMOR_STAND = register(
            ModEntityTypeIds.WOLF_ARMOR_STAND,
            EntityType.Builder.<WolfArmorStand>of(WolfArmorStand::new, MobCategory.MISC).sized(0.8F, 1.0F).eyeHeight(0.75F).clientTrackingRange(10),
            WolfArmorStand.createAttributes()
    );

    private static <T extends Entity> EntityType<T> register(ResourceKey<EntityType<?>> key, EntityType.Builder<T> builder) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    private static <T extends LivingEntity> EntityType<T> register(ResourceKey<EntityType<?>> key, EntityType.Builder<T> builder, AttributeSupplier.Builder attributes) {
        EntityType<T> type = register(key, builder);
        FabricDefaultAttributeRegistry.register(type, attributes);
        return type;
    }

    public static void initialize() {
    }
}
