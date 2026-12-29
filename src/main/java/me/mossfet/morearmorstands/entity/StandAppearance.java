package me.mossfet.morearmorstands.entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Stable variant and marking/coat keys. The empty pair is the original wooden stand. */
public record StandAppearance(String variant, String style) {
    public static final StandAppearance WOOD = new StandAppearance("", "");
    public static final StreamCodec<ByteBuf, StandAppearance> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(512), StandAppearance::variant,
            ByteBufCodecs.stringUtf8(64), StandAppearance::style, StandAppearance::new);

    public boolean mannequin() {
        return !variant.isEmpty();
    }

    public void save(ValueOutput output) {
        if (mannequin()) {
            ValueOutput appearance = output.child("Mannequin");
            appearance.putString("Variant", variant);
            appearance.putString("Style", style);
        }
    }

    public static StandAppearance read(ValueInput input) {
        ValueInput appearance = input.childOrEmpty("Mannequin");
        return new StandAppearance(appearance.getStringOr("Variant", ""), appearance.getStringOr("Style", ""));
    }
}
