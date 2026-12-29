package me.mossfet.morearmorstands.entity;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import me.mossfet.morearmorstands.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypeIds;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.Markings;
import net.minecraft.world.entity.animal.equine.Variant;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class HorseArmorStand extends QuadrupedArmorStand {
    private static final List<String> COATS = Arrays.stream(Variant.values()).map(Variant::getSerializedName).toList();
    private static final List<String> MARKINGS = Arrays.stream(Markings.values())
            .map(marking -> marking.name().toLowerCase(Locale.ROOT)).toList();

    @Override
    public List<String> mannequinVariants() {
        return COATS;
    }

    @Override
    public List<String> mannequinStyles() {
        return MARKINGS;
    }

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
