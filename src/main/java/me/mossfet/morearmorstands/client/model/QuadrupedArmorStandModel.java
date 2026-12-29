package me.mossfet.morearmorstands.client.model;

import java.util.EnumMap;
import java.util.List;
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
    private PartPose woodenRoot = PartPose.ZERO;
    private final EnumMap<Part, PartPose> woodenPivots = new EnumMap<>(Part.class);

    protected QuadrupedArmorStandModel(ModelPart root) {
        super(root);
        joints.put(Part.BODY, root.getChild("body"));
        joints.put(Part.LEFT_FRONT_LEG, root.getChild("left_front_leg"));
        joints.put(Part.RIGHT_FRONT_LEG, root.getChild("right_front_leg"));
        joints.put(Part.LEFT_HIND_LEG, root.getChild("left_hind_leg"));
        joints.put(Part.RIGHT_HIND_LEG, root.getChild("right_hind_leg"));
        base = root.hasChild("base") ? root.getChild("base") : null;
    }

    protected final void bindDetails(ModelPart head) {
        joints.put(Part.EARS, head.getChild("ears"));
        joints.put(Part.TAIL, joints.get(Part.BODY).getChild("tail"));
    }

    protected final boolean isMannequinModel() {
        return base == null && woodenPivots.isEmpty();
    }

    protected boolean hidden(S state, Part part) {
        // The adult wooden model also supplies the plate for all other appearances.
        if (base != null && (state.skin != null || state.babyStand)) {
            return true;
        }
        return woodenPivots.isEmpty() && (state.hiddenParts & part.mask()) != 0;
    }

    protected void alignEquipment(QuadrupedArmorStandModel<S> equipment) {
        // Equipment follows the wooden layer's scale and pivots only in wooden mode.
        equipment.woodenRoot = root().getInitialPose();
        equipment.joints.forEach((part, joint) -> equipment.woodenPivots.put(part, joints.get(part).getInitialPose()));
    }

    protected final void poseBabyEars(S state, ModelPart head) {
        for (String name : List.of("left_ear", "right_ear")) {
            ModelPart ear = head.getChild(name);
            ear.skipDraw = hidden(state, Part.EARS);
            rotate(ear, state.poses.get(Part.EARS));
        }
    }

    protected static void rotate(ModelPart joint, Rotations pose) {
        joint.xRot += pose.x() * Mth.DEG_TO_RAD;
        joint.yRot += pose.y() * Mth.DEG_TO_RAD;
        joint.zRot += pose.z() * Mth.DEG_TO_RAD;
    }

    @Override
    public void setupAnim(S state) {
        super.setupAnim(state);
        if (state.skin == null && !woodenPivots.isEmpty()) {
            root().loadPose(woodenRoot);
            woodenPivots.forEach((part, pose) -> joints.get(part).loadPose(pose));
        }
        // Both appearances use vanilla ground-level pivots. Lift the model and
        // equipment together, keeping the plate itself at ground level.
        if (state.showBasePlate) {
            root().y -= root().yScale;
            if (base != null) {
                base.y += 1;
            }
        }
        joints.forEach((part, joint) -> {
            // Keep child transforms and visibility independent of the parent surface.
            joint.skipDraw = hidden(state, part);
            rotate(joint, state.poses.get(part));
        });

        if (base != null) {
            base.visible = state.showBasePlate;
        }
    }

}
