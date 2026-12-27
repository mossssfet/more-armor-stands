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
    private final List<ModelPart> headParts = new ArrayList<>();

    public HorseArmorStandModel(ModelPart root) {
        super(root);
        ModelPart neck = root.getChild("head_parts");
        joints.put(Part.NECK, neck);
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
        // Vanilla's muzzle and bridle are siblings of the skull. Rotate all around
        // the neck joint at (0, -6, 0) by translating each origin by p - R(p).
        Rotations head = state.poses.get(Part.HEAD);
        float x = head.x() * Mth.DEG_TO_RAD;
        float y = head.y() * Mth.DEG_TO_RAD;
        float z = head.z() * Mth.DEG_TO_RAD;
        Vector3f offset = new Quaternionf().rotationZYX(z, y, x).transform(new Vector3f(0, 6, 0));
        for (ModelPart part : headParts) {
            part.setPos(offset.x, offset.y - 6, offset.z);
            part.setRotation(x, y, z);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition neck = root.addOrReplaceChild("head_parts",
                CubeListBuilder.create().texOffs(0, 35).addBox(-2.05F, -6, -2, 4, 12, 7, new CubeDeformation(-0.01F)),
                PartPose.offsetAndRotation(0, 1, -9, 0.48F, 0, 0));
        neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 19).addBox(-3, -11, -2, 6, 5, 7), PartPose.ZERO);
        neck.addOrReplaceChild("upper_mouth", CubeListBuilder.create().texOffs(7, 9).addBox(-2, -11, -7, 4, 5, 5), PartPose.ZERO);
        neck.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(54, 13).addBox(-1, -11, 5.01F, 2, 16, 2), PartPose.ZERO);

        // Keep the wood just inside the vanilla armor surface to avoid coplanar faces.
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-5, -8, -17, 10, 10, 22, new CubeDeformation(0.04F)), PartPose.offset(0, 10, 6));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().texOffs(42, 39).mirror()
                .addBox(-3, -1, -1.9F, 4, 11, 4), PartPose.offset(4, 13, -9));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create().texOffs(42, 39)
                .addBox(-1, -1, -1.9F, 4, 11, 4), PartPose.offset(-4, 13, -9));
        root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create().texOffs(42, 39).mirror()
                .addBox(-3, -1, -1, 4, 11, 4), PartPose.offset(4, 13, 8));
        root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create().texOffs(42, 39)
                .addBox(-1, -1, -1, 4, 11, 4), PartPose.offset(-4, 13, 8));
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 5)
                .addBox(-7, -1, -13, 14, 1, 26), PartPose.offset(0, 24, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
