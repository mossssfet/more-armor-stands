package me.mossfet.morearmorstands.entity;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Predicate;
import me.mossfet.morearmorstands.network.PoseEditor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public abstract class QuadrupedArmorStand extends LivingEntity {
    public static final int WOBBLE_TIME = 5;
    private static final EntityDimensions MARKER_DIMENSIONS = EntityDimensions.fixed(0, 0);
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(QuadrupedArmorStand.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> HIDDEN = SynchedEntityData.defineId(QuadrupedArmorStand.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> VARIANT = SynchedEntityData.defineId(QuadrupedArmorStand.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(QuadrupedArmorStand.class, EntityDataSerializers.STRING);
    private static final int SMALL = 1;
    private static final int NO_BASE_PLATE = 8;
    private static final int MARKER = 16;
    private static final Rotations ZERO = new Rotations(0, 0, 0);

    public enum Part {
        BODY("Body"), NECK("Neck"), HEAD("Head"),
        LEFT_FRONT_LEG("LeftFrontLeg"), RIGHT_FRONT_LEG("RightFrontLeg"),
        LEFT_HIND_LEG("LeftHindLeg"), RIGHT_HIND_LEG("RightHindLeg"),
        EARS("Ears"), TAIL("Tail");

        private final String key;

        Part(String key) {
            this.key = key;
        }

        public int mask() {
            return 1 << ordinal();
        }

        public boolean hiddenByDefault(StandAppearance appearance) {
            return !appearance.mannequin() && (DEFAULT_HIDDEN & mask()) != 0;
        }
    }

    private static final EntityDataAccessor<Boolean> BABY_STAND =
            SynchedEntityData.defineId(QuadrupedArmorStand.class, EntityDataSerializers.BOOLEAN);
    public static final int DEFAULT_HIDDEN = Part.EARS.mask() | Part.TAIL.mask();
    private static final Part[] PARTS = Part.values();
    private static final EnumMap<Part, EntityDataAccessor<Rotations>> ROTATIONS = new EnumMap<>(Part.class);

    static {
        for (Part part : PARTS) {
            ROTATIONS.put(part, SynchedEntityData.defineId(QuadrupedArmorStand.class, EntityDataSerializers.ROTATIONS));
        }
    }

    private static final Predicate<Entity> RIDABLE_MINECARTS = entity -> entity instanceof AbstractMinecart minecart && minecart.isRideable();
    private @Nullable Vec3 editorOrigin;
    private boolean invisible = false;
    public long lastHit = -WOBBLE_TIME - 1;
    private int disabledSlots = 0;

    private final ResourceKey<EntityType<?>> equipmentTarget;

    protected QuadrupedArmorStand(EntityType<? extends QuadrupedArmorStand> type, Level level,
                                  ResourceKey<EntityType<?>> equipmentTarget) {
        super(type, level);
        this.equipmentTarget = equipmentTarget;
    }

    protected abstract Item standItem();

    protected boolean supportsSlot(EquipmentSlot slot) {
        return slot == EquipmentSlot.BODY;
    }

    protected EquipmentSlot clickedSlot(Vec3 location) {
        return EquipmentSlot.BODY;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createLivingAttributes().add(Attributes.STEP_HEIGHT, 0.0);
    }

    @Override
    public void refreshDimensions() {
        double oldX = this.getX();
        double oldY = this.getY();
        double oldZ = this.getZ();
        super.refreshDimensions();
        this.setPos(oldX, oldY, oldZ);
    }

    private boolean hasPhysics() {
        return !this.isMarker() && !this.isNoGravity();
    }

    @Override
    public boolean isEffectiveAi() {
        return super.isEffectiveAi() && this.hasPhysics();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(FLAGS, (byte) 0);
        entityData.define(HIDDEN, DEFAULT_HIDDEN);
        entityData.define(VARIANT, "");
        entityData.define(STYLE, "");
        entityData.define(BABY_STAND, false);
        for (Part part : PARTS) {
            entityData.define(ROTATIONS.get(part), ZERO);
        }
    }

    public abstract List<String> mannequinVariants();

    public abstract List<String> mannequinStyles();

    public StandAppearance appearance() {
        return new StandAppearance(entityData.get(VARIANT), entityData.get(STYLE), entityData.get(BABY_STAND));
    }

    public boolean supportsAppearance(StandAppearance appearance) {
        return appearance.mannequin()
                ? mannequinVariants().contains(appearance.variant()) && mannequinStyles().contains(appearance.style())
                : appearance.style().isEmpty();
    }

    public boolean hasDisplayEquipment() {
        return hasItemInSlot(EquipmentSlot.BODY) || hasItemInSlot(EquipmentSlot.SADDLE);
    }

    public void setAppearance(StandAppearance appearance) {
        // Preserve equipment when a command or saved entity supplies conflicting data.
        entityData.set(BABY_STAND, appearance.baby() && !hasDisplayEquipment());
        entityData.set(VARIANT, appearance.variant());
        entityData.set(STYLE, appearance.style());
    }

    public int hiddenParts() {
        return entityData.get(HIDDEN);
    }

    public void setHiddenParts(int mask) {
        entityData.set(HIDDEN, mask & ((1 << PARTS.length) - 1));
    }

    public Vec3 editorOrigin() {
        return editorOrigin == null ? position() : editorOrigin;
    }

    public void setEditorOrigin(Vec3 origin) {
        editorOrigin = origin;
    }

    public Rotations getPartPose(Part part) {
        return entityData.get(ROTATIONS.get(part));
    }

    public void setPartPose(Part part, Rotations rotation) {
        entityData.set(ROTATIONS.get(part), rotation);
    }

    @Override
    public boolean canUseSlot(EquipmentSlot slot) {
        return !entityData.get(BABY_STAND) && supportsSlot(slot)
                && (disabledSlots & (1 << slot.getFilterBit(0))) == 0;
    }

    @Override
    public boolean isEquippableInSlot(ItemStack stack, EquipmentSlot slot) {
        // Wolf armor and some modded items list the animal directly instead of using entity tags.
        Equippable equipment = stack.get(DataComponents.EQUIPPABLE);
        return equipment != null && equipment.slot() == slot && canUseSlot(slot)
                && (equipment.canBeEquippedBy(typeHolder()) || equipment.canBeEquippedBy(registryAccess().getOrThrow(equipmentTarget)));
    }

    @Override
    protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
        return !entityData.get(BABY_STAND) && !isMarker() && (disabledSlots & (1 << slot.getFilterBit(16))) == 0;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        StandAppearance appearance = appearance();
        appearance.save(output);
        output.putBoolean("Invisible", this.isInvisible());
        output.putBoolean("Small", this.isSmall());
        output.putInt("DisabledSlots", this.disabledSlots);
        output.putBoolean("NoBasePlate", !this.showBasePlate());
        if (this.isMarker()) {
            output.putBoolean("Marker", this.isMarker());
        }

        if (editorOrigin != null) {
            output.store("EditorOrigin", Vec3.CODEC, editorOrigin);
        }
        ValueOutput hidden = output.child("HiddenParts");
        for (Part part : PARTS) {
            boolean isHidden = (hiddenParts() & part.mask()) != 0;
            if (isHidden != part.hiddenByDefault(appearance)) {
                hidden.putBoolean(part.key, isHidden);
            }
        }

        ValueOutput pose = output.child("Pose");
        for (Part part : PARTS) {
            Rotations rotation = getPartPose(part);
            if (!rotation.equals(ZERO)) {
                pose.store(part.key, Rotations.CODEC, rotation);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        StandAppearance appearance = StandAppearance.read(input);
        if (appearance.mannequin() && appearance.style().isEmpty()) {
            appearance = new StandAppearance(appearance.variant(), mannequinStyles().getFirst(), appearance.baby());
        }
        // A world may have lost the data pack that supplied this variant.
        if (!supportsAppearance(appearance)) {
            appearance = StandAppearance.wood(appearance.baby());
        }
        setAppearance(appearance);
        this.setInvisible(input.getBooleanOr("Invisible", false));
        this.setSmall(input.getBooleanOr("Small", false));
        this.disabledSlots = input.getIntOr("DisabledSlots", 0);
        this.setNoBasePlate(input.getBooleanOr("NoBasePlate", false));
        this.setMarker(input.getBooleanOr("Marker", false));
        this.noPhysics = !this.hasPhysics();
        editorOrigin = input.read("EditorOrigin", Vec3.CODEC).orElse(null);
        ValueInput hidden = input.childOrEmpty("HiddenParts");
        int mask = 0;
        for (Part part : PARTS) {
            if (hidden.getBooleanOr(part.key, part.hiddenByDefault(appearance))) {
                mask |= part.mask();
            }
        }
        setHiddenParts(mask);
        ValueInput pose = input.childOrEmpty("Pose");
        for (Part part : PARTS) {
            setPartPose(part, pose.read(part.key, Rotations.CODEC).orElse(ZERO));
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected void pushEntities() {
        for (Entity entity : this.level().getEntities(this, this.getBoundingBox(), RIDABLE_MINECARTS)) {
            if (this.distanceToSqr(entity) <= 0.2) {
                entity.push(this);
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (this.isMarker() || itemStack.is(Items.NAME_TAG)) {
            return super.interact(player, hand, location);
        }

        if (player.isSpectator()) {
            return InteractionResult.SUCCESS;
        }

        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS_SERVER;
        }

        if (hand == InteractionHand.MAIN_HAND && itemStack.isEmpty() && player.isSecondaryUseActive()
                && player instanceof ServerPlayer serverPlayer) {
            PoseEditor.open(serverPlayer, this);
            return InteractionResult.SUCCESS_SERVER;
        }

        EquipmentSlot slot;
        if (itemStack.isEmpty()) {
            slot = clickedSlot(location);
            if (!hasItemInSlot(slot) || !canUseSlot(slot)) {
                return super.interact(player, hand, location);
            }
        } else {
            slot = getEquipmentSlotForItem(itemStack);
            if (!isEquippableInSlot(itemStack, slot)) {
                return InteractionResult.FAIL;
            }
        }
        return swapItem(player, slot, itemStack, hand) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
    }

    private boolean swapItem(Player player, EquipmentSlot slot, ItemStack playerItemStack, InteractionHand hand) {
        ItemStack itemStack = this.getItemBySlot(slot);
        if (!itemStack.isEmpty() && (this.disabledSlots & 1 << slot.getFilterBit(8)) != 0) {
            return false;
        }

        if (itemStack.isEmpty() && (this.disabledSlots & 1 << slot.getFilterBit(16)) != 0) {
            return false;
        }

        if (player.hasInfiniteMaterials() && itemStack.isEmpty() && !playerItemStack.isEmpty()) {
            this.setItemSlot(slot, playerItemStack.copyWithCount(1));
            return true;
        }

        if (playerItemStack.isEmpty() || playerItemStack.getCount() <= 1) {
            this.setItemSlot(slot, playerItemStack);
            player.setItemInHand(hand, itemStack);
            return true;
        }

        if (!itemStack.isEmpty()) {
            return false;
        }

        this.setItemSlot(slot, playerItemStack.split(1));
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isRemoved()) {
            return false;
        }

        if (!level.getGameRules().get(GameRules.MOB_GRIEFING) && source.getEntity() instanceof Mob) {
            return false;
        }

        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.kill(level, source);
            return false;
        }

        if (this.isInvulnerableTo(level, source) || this.invisible || this.isMarker()) {
            return false;
        }

        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            this.brokenByAnything(level, source);
            this.kill(level, source);
            return false;
        }

        if (source.is(DamageTypeTags.IGNITES_ARMOR_STANDS)) {
            if (this.isOnFire()) {
                this.causeDamage(level, source, 0.15F);
            } else {
                this.igniteForSeconds(5.0F);
            }

            return false;
        } else if (source.is(DamageTypeTags.BURNS_ARMOR_STANDS) && this.getHealth() > 0.5F) {
            this.causeDamage(level, source, 4.0F);
            return false;
        } else {
            boolean allowIncrementalBreaking = source.is(DamageTypeTags.CAN_BREAK_ARMOR_STAND);
            boolean shouldKill = source.is(DamageTypeTags.ALWAYS_KILLS_ARMOR_STANDS);
            if (!allowIncrementalBreaking && !shouldKill) {
                return false;
            } else if (source.getEntity() instanceof Player player && !player.getAbilities().mayBuild) {
                return false;
            } else {
                if (source.isCreativePlayer()) {
                    this.playBrokenSound();
                    this.showBreakingParticles();
                    this.kill(level, source);
                    return true;
                }

                long time = level.getGameTime();
                if (time - this.lastHit > WOBBLE_TIME && !shouldKill) {
                    level.broadcastEntityEvent(this, EntityEvent.ARMORSTAND_WOBBLE);
                    this.gameEvent(GameEvent.ENTITY_DAMAGE, source.getEntity());
                    this.lastHit = time;
                } else {
                    this.brokenByPlayer(level, source);
                    this.showBreakingParticles();
                    this.kill(level, source);
                }

                return true;
            }
        }
    }

    @Override
    public void handleEntityEvent(@EntityEvent.Value byte id) {
        if (id == EntityEvent.ARMORSTAND_WOBBLE) {
            if (this.level().isClientSide()) {
                this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_STAND_HIT, this.getSoundSource(), 0.3F, 1.0F, false);
                this.lastHit = this.level().getGameTime();
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double size = this.getBoundingBox().getSize() * 4.0;
        if (Double.isNaN(size) || size == 0.0) {
            size = 4.0;
        }

        size *= 64.0;
        return distance < size * size;
    }

    private void showBreakingParticles() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState()),
                    this.getX(),
                    this.getY(0.6666666666666666),
                    this.getZ(),
                    10,
                    this.getBbWidth() / 4.0F,
                    this.getBbHeight() / 4.0F,
                    this.getBbWidth() / 4.0F,
                    0.05
                );
        }
    }

    private void causeDamage(ServerLevel level, DamageSource source, float dmg) {
        float health = this.getHealth();
        health -= dmg;
        if (health <= 0.5F) {
            this.brokenByAnything(level, source);
            this.kill(level, source);
        } else {
            this.setHealth(health);
            this.gameEvent(GameEvent.ENTITY_DAMAGE, source.getEntity());
        }
    }

    private void brokenByPlayer(ServerLevel level, DamageSource source) {
        ItemStack result = getPickResult();
        result.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        Block.popResource(this.level(), this.blockPosition(), result);
        this.brokenByAnything(level, source);
    }

    private void brokenByAnything(ServerLevel level, DamageSource source) {
        this.playBrokenSound();
        this.dropAllDeathLoot(level, source);

        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack itemStack = this.equipment.set(slot, ItemStack.EMPTY);
            if (!itemStack.isEmpty() && !EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                Block.popResource(this.level(), this.blockPosition().above(), itemStack);
            }
        }
    }

    private void playBrokenSound() {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_STAND_BREAK, this.getSoundSource());
    }

    @Override
    protected void tickHeadTurn(float yBodyRotT) {
        this.yBodyRotO = this.yRotO;
        this.yBodyRot = this.getYRot();
    }

    @Override
    public void travel(Vec3 input) {
        if (this.hasPhysics()) {
            super.travel(input);
        }
    }

    private void snapToYRot(float yRot) {
        this.yBodyRotO = this.yBodyRot = yRot;
        this.yHeadRotO = this.yHeadRot = yRot;
    }

    @Override
    public void setYBodyRot(float yBodyRot) {
        this.snapToYRot(yBodyRot);
    }

    @Override
    public void setYHeadRot(float yHeadRot) {
        this.snapToYRot(yHeadRot);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        this.snapToYRot(this.getYRot());
    }

    @Override
    protected void updateInvisibilityStatus() {
        this.setInvisible(this.invisible);
    }

    @Override
    public void setInvisible(boolean invisible) {
        this.invisible = invisible;
        super.setInvisible(invisible);
    }

    @Override
    public boolean isBaby() {
        return this.isSmall();
    }

    protected void kill(ServerLevel level, DamageSource source) {
        this.setLastDamageSource(source);
        this.kill(level);
    }

    @Override
    public void kill(ServerLevel level) {
        this.remove(Entity.RemovalReason.KILLED);
        this.gameEvent(GameEvent.ENTITY_DIE);
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return !explosion.shouldAffectBlocklikeEntities() || isInvisible();
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return this.isMarker() ? PushReaction.IGNORE_ENTITY : super.getPistonPushReaction();
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return this.isMarker();
    }

    private void setFlag(int flag, boolean value) {
        byte flags = entityData.get(FLAGS);
        entityData.set(FLAGS, (byte) (value ? flags | flag : flags & ~flag));
    }

    public void setSmall(boolean value) {
        setFlag(SMALL, value);
    }

    public boolean isSmall() {
        return (entityData.get(FLAGS) & SMALL) != 0;
    }

    public void setNoBasePlate(boolean value) {
        setFlag(NO_BASE_PLATE, value);
    }

    public boolean showBasePlate() {
        return (entityData.get(FLAGS) & NO_BASE_PLATE) == 0;
    }

    public void setMarker(boolean value) {
        setFlag(MARKER, value);
    }

    public boolean isMarker() {
        return (entityData.get(FLAGS) & MARKER) != 0;
    }

    @Override
    public void setNoGravity(boolean value) {
        super.setNoGravity(value);
        noPhysics = !hasPhysics();
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !this.isMarker();
    }

    @Override
    public boolean skipAttackInteraction(Entity source) {
        return source instanceof Player playerSource && !this.level().mayInteract(playerSource, this.blockPosition());
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public LivingEntity.Fallsounds getFallSounds() {
        return new LivingEntity.Fallsounds(SoundEvents.ARMOR_STAND_FALL, SoundEvents.ARMOR_STAND_FALL);
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_STAND_HIT;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return SoundEvents.ARMOR_STAND_BREAK;
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        if (FLAGS.equals(accessor)) {
            this.noPhysics = !hasPhysics();
            this.refreshDimensions();
            this.blocksBuilding = !this.isMarker();
        }

        super.onSyncedDataUpdated(accessor);
    }

    @Override
    public boolean attackable() {
        return false;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return this.getDimensionsMarker(this.isMarker());
    }

    private EntityDimensions getDimensionsMarker(boolean isMarker) {
        if (isMarker) {
            return MARKER_DIMENSIONS;
        } else {
            return this.getType().getDimensions().scale(getAgeScale());
        }
    }

    @Override
    public Vec3 getLightProbePosition(float partialTickTime) {
        if (this.isMarker()) {
            AABB box = this.getDimensionsMarker(false).makeBoundingBox(this.position());
            BlockPos probePos = this.blockPosition();
            int brightestLight = Integer.MIN_VALUE;

            for (BlockPos pos : BlockPos.betweenClosed(box)) {
                int blockBrightness = Math.max(this.level().getBrightness(LightLayer.BLOCK, pos), this.level().getBrightness(LightLayer.SKY, pos));
                if (blockBrightness == 15) {
                    return Vec3.atCenterOf(pos);
                }

                if (blockBrightness > brightestLight) {
                    brightestLight = blockBrightness;
                    probePos = pos.immutable();
                }
            }

            return Vec3.atCenterOf(probePos);
        } else {
            return super.getLightProbePosition(partialTickTime);
        }
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(standItem());
    }

    @Override
    public boolean canBeSeenByAnyone() {
        return !this.isInvisible() && !this.isMarker();
    }
}
