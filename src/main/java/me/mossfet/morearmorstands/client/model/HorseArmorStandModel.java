package me.mossfet.morearmorstands.client.model;

import java.util.ArrayList;
import java.util.List;
import me.mossfet.morearmorstands.client.renderer.entity.state.HorseArmorStandRenderState;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand.Part;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.core.Rotations;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class HorseArmorStandModel extends QuadrupedArmorStandModel<HorseArmorStandRenderState> {
    private final List<ModelPart> vanillaEars;
    private final List<ModelPart> headParts = new ArrayList<>();

    public HorseArmorStandModel(ModelPart root) {
        super(root);
        ModelPart neck = root.getChild("head_parts");
        joints.put(Part.NECK, neck);
        ModelPart head = neck.getChild("head");
        if (!neck.hasChild("mane")) {
            // The foal has a single pivoted skull and no separate muzzle or mane.
            joints.put(Part.HEAD, head);
            joints.put(Part.TAIL, joints.get(Part.BODY).getChild("tail"));
            vanillaEars = List.of();
            return;
        }
        if (head.hasChild("ears")) {
            bindDetails(head);
            vanillaEars = List.of();
        } else {
            // Center the vanilla horse on the plate. Its hooves already reach y=24.
            PartPose pose = root.getInitialPose();
            root.setInitialPose(pose.translated(0, 0, pose.zScale()));
            vanillaEars = List.of(head.getChild("left_ear"), head.getChild("right_ear"));
            joints.put(Part.TAIL, joints.get(Part.BODY).getChild("tail"));
        }
        for (String name : List.of("head", "upper_mouth", "head_saddle", "mouth_saddle_wrap",
                "left_saddle_mouth", "right_saddle_mouth")) {
            if (neck.hasChild(name)) {
                headParts.add(neck.getChild(name));
            }
        }
        // Vanilla only shows the reins while a horse is ridden.
        if (neck.hasChild("left_saddle_line")) {
            neck.getChild("left_saddle_line").visible = false;
            neck.getChild("right_saddle_line").visible = false;
        }
    }

    public HorseArmorStandModel equipmentModel(ModelPart root) {
        HorseArmorStandModel equipment = new HorseArmorStandModel(root);
        alignEquipment(equipment);
        return equipment;
    }

    @Override
    public void setupAnim(HorseArmorStandRenderState state) {
        super.setupAnim(state);
        if (joints.containsKey(Part.HEAD)) {
            poseBabyEars(state, joints.get(Part.HEAD));
            // The foal is unscaled but shares the adult horse's 1.1-pixel plate.
            if (state.showBasePlate) {
                root().y -= 0.1F;
            }
            return;
        }
        ModelPart neck = joints.get(Part.NECK);
        neck.getChild("mane").skipDraw = neck.skipDraw;

        // The muzzle and bridle are siblings of the skull, sharing the same pivot.
        rotateAround(headParts, state.poses.get(Part.HEAD), 6, 0, hidden(state, Part.HEAD));
        if (!vanillaEars.isEmpty()) {
            rotateAround(vanillaEars, state.poses.get(Part.EARS), 11, -4.5F,
                    state.skin == null || hidden(state, Part.EARS));
            joints.get(Part.TAIL).visible = state.skin != null;
        }
    }

    // Vanilla defines these cubes relative to the neck origin. Offset by p - R(p).
    private static void rotateAround(List<ModelPart> parts, Rotations pose, float dy, float dz, boolean hidden) {
        float x = pose.x() * Mth.DEG_TO_RAD;
        float y = pose.y() * Mth.DEG_TO_RAD;
        float z = pose.z() * Mth.DEG_TO_RAD;
        Vector3f offset = new Quaternionf().rotationZYX(z, y, x).transform(new Vector3f(0, dy, dz));
        for (ModelPart part : parts) {
            part.skipDraw = hidden;
            part.setPos(offset.x, offset.y - dy, offset.z - dz);
            part.setRotation(x, y, z);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition neck = root.addOrReplaceChild("head_parts",
                CubeListBuilder.create().texOffs(0, 35).addBox(-2.05F, -6, -2, 4, 12, 7, new CubeDeformation(-0.01F)),
                PartPose.offsetAndRotation(0, 4, -11, Mth.PI / 6, 0, 0));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 14)
                .addBox(-3, -11, -2, 6, 5, 7), PartPose.ZERO);
        head.addOrReplaceChild("ears", CubeListBuilder.create()
                .texOffs(46, 32).addBox(0.55F, -3, -0.5F, 2, 3, 1)
                .texOffs(46, 32).addBox(-2.55F, -3, -0.5F, 2, 3, 1),
                PartPose.offset(0, -11, 4.5F));
        neck.addOrReplaceChild("upper_mouth", CubeListBuilder.create().texOffs(3, 2).addBox(-2, -11, -7, 4, 5, 5), PartPose.ZERO);
        neck.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(60, 31).addBox(-1, -11, 5.01F, 2, 16, 2), PartPose.ZERO);

        // Keep the wood just inside the vanilla armor surface to avoid coplanar faces.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-5, -8, -17, 10, 10, 22, new CubeDeformation(0.04F)), PartPose.offset(0, 11, 6));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(57, 6)
                .addBox(-1.5F, -1, 0, 3, 14, 4), PartPose.offset(0, -7, 5));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().texOffs(42, 39).mirror()
                .addBox(-3, -1.01F, -1.9F, 4, 11, 4), PartPose.offset(4, 14, -9));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create().texOffs(42, 39)
                .addBox(-1, -1.01F, -1.9F, 4, 11, 4), PartPose.offset(-4, 14, -9));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().texOffs(42, 39).mirror()
                .addBox(-3, -1.01F, -1, 4, 11, 4), PartPose.offset(4, 14, 8));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create().texOffs(42, 39)
                .addBox(-1, -1.01F, -1, 4, 11, 4), PartPose.offset(-4, 14, 8));
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-7, -1, -13, 14, 1, 26), PartPose.offset(0, 24, 0));
        // Match the scale baked into vanilla's horse, armor and saddle layers.
        return LayerDefinition.create(mesh, 128, 64).apply(MeshTransformer.scaling(1.1F));
    }
}
