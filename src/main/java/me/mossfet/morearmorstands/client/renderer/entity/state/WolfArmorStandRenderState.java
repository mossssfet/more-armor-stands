package me.mossfet.morearmorstands.client.renderer.entity.state;

import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import me.mossfet.morearmorstands.entity.StandAppearance;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.wolf.WolfVariant;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

public class WolfArmorStandRenderState extends QuadrupedArmorStandRenderState {
    public @Nullable DyeColor collarColor;
    public boolean sitting;
    public float tailAngle = Wolf.DEFAULT_TAIL_ANGLE;

    @Override
    public void setAppearance(QuadrupedArmorStand stand, StandAppearance appearance) {
        babyStand = appearance.baby();
        skin = null;
        tailAngle = Wolf.DEFAULT_TAIL_ANGLE;
        if (!appearance.mannequin()) {
            return;
        }
        WolfVariant variant = stand.registryAccess().lookupOrThrow(Registries.WOLF_VARIANT)
                .getValue(Identifier.parse(appearance.variant()));
        if (variant != null) {
            WolfVariant.AssetInfo assets = babyStand ? variant.babyInfo() : variant.adultInfo();
            tailAngle = switch (appearance.style()) {
                case "angry" -> 1.5393804F;
                case "tame" -> 0.55F * Mth.PI;
                default -> Wolf.DEFAULT_TAIL_ANGLE;
            };
            skin = switch (appearance.style()) {
                case "angry" -> assets.angry().texturePath();
                case "tame" -> assets.tame().texturePath();
                default -> assets.wild().texturePath();
            };
        }
    }
}
