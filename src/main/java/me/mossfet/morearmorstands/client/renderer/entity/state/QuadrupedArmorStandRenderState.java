package me.mossfet.morearmorstands.client.renderer.entity.state;

import java.util.EnumMap;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand.Part;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import me.mossfet.morearmorstands.entity.StandAppearance;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Rotations;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public abstract class QuadrupedArmorStandRenderState extends LivingEntityRenderState {
    public final EnumMap<Part, Rotations> poses = new EnumMap<>(Part.class);
    public ItemStack bodyArmor = ItemStack.EMPTY;
    public int hiddenParts = QuadrupedArmorStand.DEFAULT_HIDDEN;
    public boolean showBasePlate;
    public boolean marker;
    public boolean babyStand;
    public float wiggle;
    public @Nullable Identifier skin;
    public @Nullable Identifier markings;

    public abstract void setAppearance(QuadrupedArmorStand stand, StandAppearance appearance);
}
