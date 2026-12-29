package me.mossfet.morearmorstands.client.renderer.entity.state;

import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import me.mossfet.morearmorstands.entity.StandAppearance;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class HorseArmorStandRenderState extends QuadrupedArmorStandRenderState {
    public ItemStack saddle = ItemStack.EMPTY;

    @Override
    public void setAppearance(QuadrupedArmorStand stand, StandAppearance appearance) {
        babyStand = appearance.baby();
        skin = appearance.mannequin() ? texture("", appearance.variant()) : null;
        markings = skin != null && !appearance.style().equals("none")
                ? texture("markings_", appearance.style()) : null;
    }

    private Identifier texture(String prefix, String name) {
        // Vanilla omits the internal underscores in darkbrown, whitefield, whitedots and blackdots.
        return Identifier.withDefaultNamespace("textures/entity/horse/horse_" + prefix + name.replace("_", "") + (babyStand ? "_baby.png" : ".png"));
    }
}
