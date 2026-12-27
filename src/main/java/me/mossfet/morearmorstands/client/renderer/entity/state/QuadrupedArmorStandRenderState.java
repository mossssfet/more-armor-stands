package me.mossfet.morearmorstands.client.renderer.entity.state;

import java.util.EnumMap;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand.Part;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Rotations;
import net.minecraft.world.item.ItemStack;

public class QuadrupedArmorStandRenderState extends LivingEntityRenderState {
    public final EnumMap<Part, Rotations> poses = new EnumMap<>(Part.class);
    public ItemStack bodyArmor = ItemStack.EMPTY;
    public boolean showBasePlate;
    public boolean marker;
    public float wiggle;
}
