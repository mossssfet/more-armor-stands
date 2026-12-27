package me.mossfet.morearmorstands.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import me.mossfet.morearmorstands.client.renderer.entity.state.QuadrupedArmorStandRenderState;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import org.jspecify.annotations.Nullable;

public abstract class QuadrupedArmorStandRenderer<T extends QuadrupedArmorStand,
        S extends QuadrupedArmorStandRenderState, M extends EntityModel<S>> extends LivingEntityRenderer<T, S, M> {
    protected QuadrupedArmorStandRenderer(EntityRendererProvider.Context context, M model) {
        super(context, model, 0);
    }

    @Override
    public void extractRenderState(T entity, S state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.bodyRot = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
        state.scale *= state.ageScale;
        state.bodyArmor = entity.getItemBySlot(EquipmentSlot.BODY).copy();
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
