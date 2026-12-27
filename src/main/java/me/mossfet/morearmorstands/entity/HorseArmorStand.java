package me.mossfet.morearmorstands.entity;

import me.mossfet.morearmorstands.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypeIds;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class HorseArmorStand extends QuadrupedArmorStand {
    public HorseArmorStand(EntityType<? extends HorseArmorStand> type, Level level) {
        super(type, level, EntityTypeIds.HORSE);
    }

    @Override
    protected Item standItem() {
        return ModItems.HORSE_ARMOR_STAND;
    }

    @Override
    protected boolean supportsSlot(EquipmentSlot slot) {
        return super.supportsSlot(slot) || slot == EquipmentSlot.SADDLE;
    }

    @Override
    protected EquipmentSlot clickedSlot(Vec3 location) {
        boolean high = location.y() >= getBbHeight() * 0.65;
        EquipmentSlot preferred = high ? EquipmentSlot.SADDLE : EquipmentSlot.BODY;
        if (hasItemInSlot(preferred) && canUseSlot(preferred)) {
            return preferred;
        }
        return high ? EquipmentSlot.BODY : EquipmentSlot.SADDLE;
    }
}
