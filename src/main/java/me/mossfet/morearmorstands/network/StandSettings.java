package me.mossfet.morearmorstands.network;

import io.netty.buffer.ByteBuf;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import me.mossfet.morearmorstands.entity.StandAppearance;
import me.mossfet.morearmorstands.entity.WolfArmorStand;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

public record StandSettings(int hidden, boolean base, boolean gravity, boolean sitting, Offset offset, StandAppearance appearance) {
    static final StreamCodec<ByteBuf, StandSettings> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StandSettings::hidden,
            ByteBufCodecs.BOOL, StandSettings::base,
            ByteBufCodecs.BOOL, StandSettings::gravity,
            ByteBufCodecs.BOOL, StandSettings::sitting,
            Offset.CODEC, StandSettings::offset,
            StandAppearance.STREAM_CODEC, StandSettings::appearance, StandSettings::new);

    static StandSettings capture(QuadrupedArmorStand stand, Vec3 origin) {
        Vec3 delta = stand.position().subtract(origin).scale(Offset.UNITS);
        return new StandSettings(stand.hiddenParts(), stand.showBasePlate(), !stand.isNoGravity(),
                stand instanceof WolfArmorStand wolf && wolf.isSitting(),
                new Offset((int) Math.round(delta.x), (int) Math.round(delta.y), (int) Math.round(delta.z)), stand.appearance());
    }

    // The client can only request offsets in hundredths of a block, never world coordinates.
    public record Offset(int x, int y, int z) {
        public static final int UNITS = 100;
        public static final int LIMIT = UNITS / 2;
        private static final StreamCodec<ByteBuf, Offset> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Offset::x, ByteBufCodecs.VAR_INT, Offset::y,
                ByteBufCodecs.VAR_INT, Offset::z, Offset::new);

        boolean valid() {
            return x >= -LIMIT && x <= LIMIT && y >= -LIMIT && y <= LIMIT && z >= -LIMIT && z <= LIMIT;
        }

        public Vec3 blocks() {
            return new Vec3(x, y, z).scale(1.0 / UNITS);
        }
    }
}
