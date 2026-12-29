package me.mossfet.morearmorstands.entity;

import java.util.List;
import me.mossfet.morearmorstands.registry.ModItems;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypeIds;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class WolfArmorStand extends QuadrupedArmorStand {
    private static final EntityDataAccessor<Boolean> SITTING =
            SynchedEntityData.defineId(WolfArmorStand.class, EntityDataSerializers.BOOLEAN);
    private static final int NO_COLLAR = -1;
    private static final EntityDataAccessor<Integer> COLLAR_COLOR =
            SynchedEntityData.defineId(WolfArmorStand.class, EntityDataSerializers.INT);

    @Override
    public List<String> mannequinVariants() {
        return registryAccess().lookupOrThrow(Registries.WOLF_VARIANT).keySet().stream()
                .map(Object::toString).sorted().toList();
    }

    @Override
    public List<String> mannequinStyles() {
        return List.of("wild", "tame", "angry");
    }

    public WolfArmorStand(EntityType<? extends WolfArmorStand> type, Level level) {
        super(type, level, EntityTypeIds.WOLF);
    }

    @Override
    protected Item standItem() {
        return ModItems.WOLF_ARMOR_STAND;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COLLAR_COLOR, NO_COLLAR);
        builder.define(SITTING, false);
    }

    public boolean isSitting() {
        return entityData.get(SITTING);
    }

    public void setSitting(boolean sitting) {
        entityData.set(SITTING, sitting);
    }

    public @Nullable DyeColor getCollarColor() {
        int id = entityData.get(COLLAR_COLOR);
        return id == NO_COLLAR ? null : DyeColor.byId(id);
    }

    public void setCollarColor(@Nullable DyeColor color) {
        entityData.set(COLLAR_COLOR, color == null ? NO_COLLAR : color.getId());
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack stack = player.getItemInHand(hand);
        DyeColor dye = stack.is(ItemTags.WOLF_COLLAR_DYES) ? stack.get(DataComponents.DYE) : null;
        boolean remove = stack.is(Items.SHEARS) && getCollarColor() != null;
        if (isMarker() || player.isSpectator() || (dye == null && !remove)) {
            return super.interact(player, hand, location);
        }
        if (!player.mayBuild() || !level().mayInteract(player, blockPosition())) {
            return InteractionResult.FAIL;
        }
        if (!level().isClientSide() && dye != getCollarColor()) {
            setCollarColor(dye);
            if (remove) {
                playSound(SoundEvents.SHEARS_SNIP);
                stack.hurtAndBreak(1, player, hand);
            } else {
                playSound(SoundEvents.DYE_USE);
                stack.consume(1, player);
            }
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Sitting", isSitting());
        DyeColor color = getCollarColor();
        if (color != null) {
            output.putByte("CollarColor", (byte) color.getId());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setSitting(input.getBooleanOr("Sitting", false));
        int color = input.getByteOr("CollarColor", (byte) NO_COLLAR);
        setCollarColor(color == NO_COLLAR ? null : DyeColor.byId(color));
    }

    @Override
    public ItemStack getPickResult() {
        ItemStack result = super.getPickResult();
        DyeColor color = getCollarColor();
        if (color != null) {
            result.set(DataComponents.WOLF_COLLAR, color);
        }
        return result;
    }

    @Override
    public <T> @Nullable T get(DataComponentType<? extends T> type) {
        return type == DataComponents.WOLF_COLLAR ? castComponentValue(type, getCollarColor()) : super.get(type);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        applyImplicitComponentIfPresent(components, DataComponents.WOLF_COLLAR);
    }

    @Override
    protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
        if (type == DataComponents.WOLF_COLLAR) {
            setCollarColor(castComponentValue(DataComponents.WOLF_COLLAR, value));
            return true;
        }
        return super.applyImplicitComponent(type, value);
    }
}
