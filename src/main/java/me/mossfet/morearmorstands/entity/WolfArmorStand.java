package me.mossfet.morearmorstands.entity;

import me.mossfet.morearmorstands.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypeIds;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class WolfArmorStand extends QuadrupedArmorStand {
    public WolfArmorStand(EntityType<? extends WolfArmorStand> type, Level level) {
        super(type, level, EntityTypeIds.WOLF);
    }

    @Override
    protected Item standItem() {
        return ModItems.WOLF_ARMOR_STAND;
    }
}
