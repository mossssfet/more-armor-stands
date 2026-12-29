package me.mossfet.morearmorstands.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.mossfet.morearmorstands.client.model.WoodenBabyModel;
import me.mossfet.morearmorstands.client.renderer.entity.state.QuadrupedArmorStandRenderState;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import org.jspecify.annotations.Nullable;

public abstract class QuadrupedArmorStandRenderer<T extends QuadrupedArmorStand,
        S extends QuadrupedArmorStandRenderState, M extends EntityModel<S>> extends LivingEntityRenderer<T, S, M> {
    private final M wooden;
    private final M mannequin;
    private final M woodenBaby;
    protected final M baby;
    private final Identifier woodTexture;

    protected QuadrupedArmorStandRenderer(EntityRendererProvider.Context context, M wooden, M mannequin,
                                             M woodenBaby, M baby, Identifier woodTexture) {
        super(context, wooden, 0);
        this.wooden = wooden;
        this.mannequin = mannequin;
        this.baby = baby;
        this.woodenBaby = woodenBaby;
        WoodenBabyModel.applyWoodTexture(wooden.root(), woodenBaby.root());
        this.woodTexture = woodTexture;
        addLayer(new RenderLayer<S, M>(this) {
            @Override
            public void submit(PoseStack stack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
                if (state.isInvisible || (state.skin == null && !state.babyStand)) {
                    return;
                }
                int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
                if (state.showBasePlate) {
                    collector.submitModel(wooden, state, stack, RenderTypes.entityCutout(woodTexture),
                            light, overlay, state.outlineColor);
                }
                if (state.markings != null) {
                    collector.order(1).submitModel(getParentModel(), state, stack, RenderTypes.entityTranslucent(state.markings),
                            light, overlay, state.outlineColor);
                }
            }
        });
    }

    @Override
    public Identifier getTextureLocation(S state) {
        return state.skin == null ? woodTexture : state.skin;
    }

    @Override
    public void submit(S state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.babyStand) {
            model = state.skin == null ? woodenBaby : baby;
        } else {
            model = state.skin == null ? wooden : mannequin;
        }
        super.submit(state, stack, collector, camera);
    }

    @Override
    public void extractRenderState(T entity, S state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.setAppearance(entity, entity.appearance());
        state.bodyRot = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
        state.scale *= state.ageScale;
        state.bodyArmor = entity.getItemBySlot(EquipmentSlot.BODY).copy();
        state.hiddenParts = entity.hiddenParts();
        state.showBasePlate = entity.showBasePlate();
        state.marker = entity.isMarker();
        state.wiggle = entity.level().getGameTime() - entity.lastHit + partialTicks;
        for (QuadrupedArmorStand.Part part : QuadrupedArmorStand.Part.values()) {
            state.poses.put(part, entity.getPartPose(part));
        }
    }

    @Override
    protected void setupRotations(S state, PoseStack stack, float bodyRot, float scale) {
        stack.rotateDegrees(Axis.YP, 180 - bodyRot);
        if (state.wiggle < QuadrupedArmorStand.WOBBLE_TIME) {
            stack.rotateDegrees(Axis.YP, Mth.sin(state.wiggle / 1.5F * Mth.PI) * 3);
        }
    }

    @Override
    protected boolean shouldShowName(T entity, double distanceToCameraSq) {
        return entity.isCustomNameVisible();
    }

    @Override
    protected @Nullable RenderType getRenderType(S state, boolean visible, boolean transparent, boolean glowing) {
        if (!state.marker) {
            return super.getRenderType(state, visible, transparent, glowing);
        }
        if (transparent) {
            return RenderTypes.entityTranslucent(getTextureLocation(state), false);
        }
        return visible ? RenderTypes.entityCutout(getTextureLocation(state), false) : null;
    }
}
