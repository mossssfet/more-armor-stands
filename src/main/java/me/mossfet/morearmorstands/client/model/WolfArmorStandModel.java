package me.mossfet.morearmorstands.client.model;

import me.mossfet.morearmorstands.client.renderer.entity.state.WolfArmorStandRenderState;
import me.mossfet.morearmorstands.entity.QuadrupedArmorStand.Part;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class WolfArmorStandModel extends QuadrupedArmorStandModel<WolfArmorStandRenderState> {
    public WolfArmorStandModel(ModelPart root) {
        super(root);
        joints.put(Part.HEAD, root.getChild("head"));
        joints.put(Part.NECK, root.getChild("upper_body"));
    }

    public WolfArmorStandModel equipmentModel(ModelPart root) {
        WolfArmorStandModel armor = new WolfArmorStandModel(root);
        alignEquipment(armor);
        // Only the living wolf has a tail.
        root.getChild("tail").visible = false;
        return armor;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2, -3, -2, 6, 6, 4)
                .texOffs(0, 23).addBox(-0.5F, -0.02F, -5, 3, 3, 4), PartPose.offset(-1, 12.5F, -7));
        root.addOrReplaceChild("upper_body", CubeListBuilder.create().texOffs(34, 0)
                .addBox(-3, -3, -3, 8, 6, 7), PartPose.offsetAndRotation(-1, 13, -3, Mth.HALF_PI, 0, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(34, 15)
                .addBox(-3, -2, -3, 6, 9, 6), PartPose.offsetAndRotation(0, 13, 2, Mth.HALF_PI, 0, 0));

        CubeListBuilder leg = CubeListBuilder.create().texOffs(3, 12).addBox(0, 0, -1, 2, 8, 2);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.5F, 15, 7));
        root.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(0.5F, 15, 7));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.5F, 15, -4));
        root.addOrReplaceChild("left_front_leg", leg, PartPose.offset(0.5F, 15, -4));
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 14)
                .addBox(-4, -1, -7, 8, 1, 17), PartPose.offset(0, 24, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
