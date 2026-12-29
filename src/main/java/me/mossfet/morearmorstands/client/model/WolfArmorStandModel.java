package me.mossfet.morearmorstands.client.model;

import java.util.List;
import me.mossfet.morearmorstands.client.renderer.entity.state.WolfArmorStandRenderState;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand.Part;
import net.minecraft.client.model.animal.wolf.AdultWolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.wolf.Wolf;

public class WolfArmorStandModel extends QuadrupedArmorStandModel<WolfArmorStandRenderState> {
    public WolfArmorStandModel(ModelPart root) {
        super(root);
        ModelPart head = root.getChild("head");
        joints.put(Part.HEAD, head);
        if (!root.hasChild("upper_body")) {
            joints.put(Part.TAIL, root.getChild("tail"));
            return;
        }
        if (head.hasChild("ears")) {
            bindDetails(head);
        } else {
            // The vanilla armor and collar layers have a separate animated tail.
            root.getChild("tail").visible = false;
        }
        joints.put(Part.NECK, root.getChild("upper_body"));
    }

    public WolfArmorStandModel equipmentModel(ModelPart root) {
        WolfArmorStandModel armor = new WolfArmorStandModel(root);
        alignEquipment(armor);
        return armor;
    }

    @Override
    public void setupAnim(WolfArmorStandRenderState state) {
        super.setupAnim(state);
        if (!joints.containsKey(Part.NECK)) {
            posePup(state);
        } else if (state.sitting) {
            sit();
        } else if (isMannequinModel()) {
            joints.get(Part.TAIL).xRot += state.tailAngle - Wolf.DEFAULT_TAIL_ANGLE;
        }
    }

    private void posePup(WolfArmorStandRenderState state) {
        // The plate is centered at Z=1.5. Sitting shifts the paw-to-rump midpoint forward one pixel.
        root().z += state.sitting ? 2.5F : 1.5F;

        // The pup has no upper_body. Apply neck rotations at the head attachment.
        ModelPart head = joints.get(Part.HEAD);
        rotate(head, state.poses.get(Part.NECK));
        poseBabyEars(state, head);
        ModelPart tail = joints.get(Part.TAIL);
        tail.visible = !hidden(state, Part.TAIL);
        tail.xRot += state.tailAngle - tail.getInitialPose().xRot();
        if (!state.sitting) {
            return;
        }

        // Tilt the horizontal pup torso and keep its lowest corner on the plate.
        ModelPart body = joints.get(Part.BODY);
        body.y += 5 - 6 * Mth.sin(Mth.PI / 4);
        body.z -= 1;
        body.xRot -= Mth.PI / 4;
        tail.y += 3.5F;
        tail.z -= 1;
        tail.xRot += Mth.HALF_PI - state.tailAngle;
        for (Part part : List.of(Part.LEFT_HIND_LEG, Part.RIGHT_HIND_LEG)) {
            ModelPart leg = joints.get(part);
            leg.y += 2;
            leg.z -= 2.5F;
            leg.xRot -= Mth.HALF_PI;
        }
        for (Part part : List.of(Part.LEFT_FRONT_LEG, Part.RIGHT_FRONT_LEG)) {
            ModelPart leg = joints.get(part);
            leg.y += 0.5F;
            leg.xRot -= Mth.PI * 0.15F;
        }
    }

    // AdultWolfModel's sitting offsets, added to the user's joint rotations.
    private void sit() {
        // The seated feet and rump span roughly Z = -8.5 to 7.1. Center them on the plate at Z = 1.5.
        // Move only top-level joints so ears and tail inherit the shift exactly once.
        joints.forEach((part, joint) -> {
            if (part != Part.EARS && part != Part.TAIL) {
                joint.z += 2.25F;
            }
        });
        ModelPart body = joints.get(Part.BODY);
        body.y += 4;
        body.z -= 2;
        body.xRot -= Mth.PI / 4;
        ModelPart neck = joints.get(Part.NECK);
        neck.y += 2;
        neck.xRot -= Mth.PI / 10;
        foldHindLeg(joints.get(Part.LEFT_HIND_LEG));
        foldHindLeg(joints.get(Part.RIGHT_HIND_LEG));
        bendFrontLeg(joints.get(Part.LEFT_FRONT_LEG), -0.01F);
        bendFrontLeg(joints.get(Part.RIGHT_FRONT_LEG), 0.01F);

        // Our tail is a child of the tilted body. Convert the seated attachment
        // point (3 down, 6 back) to body space and keep the tip above the plate.
        ModelPart tail = joints.get(Part.TAIL);
        if (tail != null) {
            float diagonal = Mth.sin(Mth.PI / 4);
            tail.y = 9 * diagonal;
            tail.z = 3 * diagonal;
            tail.xRot += Mth.PI / 4 + 1.35F - (isMannequinModel() ? Wolf.DEFAULT_TAIL_ANGLE : 0);
        }
    }

    private static void foldHindLeg(ModelPart leg) {
        leg.y += 6.7F;
        leg.z -= 5;
        leg.xRot -= Mth.HALF_PI;
    }

    private static void bendFrontLeg(ModelPart leg, float dx) {
        leg.x += dx;
        leg.y += 1;
        leg.xRot -= Mth.PI * 0.15F;
    }

    public static LayerDefinition createMannequinLayer() {
        MeshDefinition mesh = AdultWolfModel.createBodyLayer(CubeDeformation.NONE);
        PartDefinition root = mesh.getRoot();
        // The adult wolf bakes ears into real_head. Separate them for independent visibility and posing.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2, -3, -2, 6, 6, 4)
                .texOffs(0, 10).addBox(-0.5F, -0.001F, -5, 3, 3, 4), PartPose.offset(-1, 13.5F, -7));
        head.clearChild("real_head");
        addEars(head, 16, 14);

        // Keep the vanilla tail cubes and rest angle, parented to the rotated body.
        PartDefinition tail = root.getChild("tail");
        root.getChild("body").addOrReplaceChild("tail", tail.getChild("real_tail").transformed(
                pose -> PartPose.offsetAndRotation(-1, 6, 2, Wolf.DEFAULT_TAIL_ANGLE - Mth.HALF_PI, 0, 0)));
        tail.clearChild("real_tail");
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void addEars(PartDefinition head, int u, int v) {
        head.addOrReplaceChild("ears", CubeListBuilder.create()
                .texOffs(u, v).addBox(1, -2, -0.5F, 2, 2, 1)
                .texOffs(u, v).addBox(-3, -2, -0.5F, 2, 2, 1),
                PartPose.offset(1, -3, 0.5F));
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2, -3, -2, 6, 6, 4)
                .texOffs(0, 23).addBox(-0.5F, -0.02F, -5, 3, 3, 4), PartPose.offset(-1, 13.5F, -7));
        addEars(head, 53, 17);
        root.addOrReplaceChild("upper_body", CubeListBuilder.create().texOffs(34, 0)
                .addBox(-3, -3, -3, 8, 6, 7), PartPose.offsetAndRotation(-1, 14, -3, Mth.HALF_PI, 0, 0));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(34, 15)
                .addBox(-3, -2, -3, 6, 9, 6), PartPose.offsetAndRotation(0, 14, 2, Mth.HALF_PI, 0, 0));

        // Undo the body's resting quarter-turn so the tail hangs straight down.
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(22, 1)
                .addBox(-1, -1, -1, 2, 8, 2), PartPose.offsetAndRotation(0, 8, 1, -Mth.HALF_PI, 0, 0));

        CubeListBuilder rightLeg = CubeListBuilder.create().texOffs(3, 12).mirror().addBox(0, 0, -1, 2, 8, 2);
        CubeListBuilder leftLeg = CubeListBuilder.create().texOffs(3, 12).addBox(0, 0, -1, 2, 8, 2);
        root.addOrReplaceChild("right_hind_leg", rightLeg, PartPose.offset(-2.5F, 16, 7));
        root.addOrReplaceChild("left_hind_leg", leftLeg, PartPose.offset(0.5F, 16, 7));
        root.addOrReplaceChild("right_front_leg", rightLeg, PartPose.offset(-2.5F, 16, -4));
        root.addOrReplaceChild("left_front_leg", leftLeg, PartPose.offset(0.5F, 16, -4));
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 14)
                .addBox(-4, -1, -7, 8, 1, 17), PartPose.offset(0, 24, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
