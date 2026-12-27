package me.mossfet.morearmorstands.client.model;

import java.util.EnumMap;
import me.mossfet.morearmorstands.client.renderer.entity.state.QuadrupedArmorStandRenderState;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand.Part;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Rotations;
import net.minecraft.util.Mth;

public abstract class QuadrupedArmorStandModel<S extends QuadrupedArmorStandRenderState> extends EntityModel<S> {
    protected final EnumMap<Part, ModelPart> joints = new EnumMap<>(Part.class);
    private final ModelPart base;

    protected QuadrupedArmorStandModel(ModelPart root) {
        super(root);
        joints.put(Part.BODY, root.getChild("body"));
        joints.put(Part.LEFT_FRONT_LEG, root.getChild("left_front_leg"));
        joints.put(Part.RIGHT_FRONT_LEG, root.getChild("right_front_leg"));
        joints.put(Part.LEFT_HIND_LEG, root.getChild("left_hind_leg"));
        joints.put(Part.RIGHT_HIND_LEG, root.getChild("right_hind_leg"));
        base = root.hasChild("base") ? root.getChild("base") : null;
    }

    protected void alignEquipment(QuadrupedArmorStandModel<S> equipment) {
        // Use the stand's rest pose instead of the living animal's scale and pivots.
        equipment.root().setInitialPose(PartPose.ZERO);
        joints.forEach((part, joint) -> equipment.joints.get(part).setInitialPose(joint.getInitialPose()));
    }

    @Override
    public void setupAnim(S state) {
        super.setupAnim(state);
        joints.forEach((part, joint) -> {
            Rotations pose = state.poses.get(part);
            joint.xRot += pose.x() * Mth.DEG_TO_RAD;
            joint.yRot += pose.y() * Mth.DEG_TO_RAD;
            joint.zRot += pose.z() * Mth.DEG_TO_RAD;
        });

        if (base != null) {
            base.visible = state.showBasePlate;
        }
    }

}
