package me.mossfet.morearmorstands.entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Stable variant and marking/coat keys. The empty pair is the original wooden stand. */
public record StandAppearance(String variant, String style, boolean baby) {
    public StandAppearance(String variant, String style) {
        this(variant, style, false);
    }

    public static final StandAppearance WOOD = new StandAppearance("", "");
    public static final StreamCodec<ByteBuf, StandAppearance> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(512), StandAppearance::variant,
            ByteBufCodecs.stringUtf8(64), StandAppearance::style,
            ByteBufCodecs.BOOL, StandAppearance::baby, StandAppearance::new);

    public static StandAppearance wood(boolean baby) {
        return baby ? new StandAppearance("", "", true) : WOOD;
    }

    public boolean mannequin() {
        return !variant.isEmpty();
    }

    public void save(ValueOutput output) {
        if (mannequin()) {
            ValueOutput appearance = output.child("Mannequin");
            appearance.putString("Variant", variant);
            appearance.putString("Style", style);
            appearance.putBoolean("Baby", baby);
        } else if (baby) {
            output.putBoolean("Baby", true);
        }
    }

    public static StandAppearance read(ValueInput input) {
        ValueInput appearance = input.childOrEmpty("Mannequin");
        String variant = appearance.getStringOr("Variant", "");
        if (variant.isEmpty()) {
            return wood(input.getBooleanOr("Baby", false));
        }
        return new StandAppearance(variant, appearance.getStringOr("Style", ""),
                appearance.getBooleanOr("Baby", false));
    }
}
