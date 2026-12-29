package me.mossfet.morearmorstands.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;

/** Transfer the stand's texture coordinates to a separately baked vanilla baby mesh. */
public final class WoodenBabyModel {
    private WoodenBabyModel() {}

    private record Box(String path, int index) {}

    public static void applyWoodTexture(ModelPart adult, ModelPart baby) {
        Map<Box, ModelPart.Cube> wood = new HashMap<>();
        PoseStack stack = new PoseStack();
        adult.visit(stack, (pose, path, index, cube) -> wood.put(new Box(path, index), cube));
        baby.visit(stack, (pose, path, index, cube) -> {
            // Wooden ears share a parent, and the wooden wolf tail belongs to the body.
            Box source = switch (path) {
                case "/head/left_ear", "/head_parts/head/left_ear" -> new Box(path.replace("left_ear", "ears"), 0);
                case "/head/right_ear", "/head_parts/head/right_ear" -> new Box(path.replace("right_ear", "ears"), 1);
                case "/tail/tail_r1" -> new Box("/body/tail", 0);
                default -> new Box(path, index);
            };
            ModelPart.Cube original = wood.get(source);
            if (original != null) {
                copyFaces(original, cube);
            }
        });
    }

    private static void copyFaces(ModelPart.Cube source, ModelPart.Cube target) {
        for (int face = 0; face < target.polygons.length; face++) {
            ModelPart.Vertex[] from = source.polygons[face].vertices();
            ModelPart.Vertex[] to = target.polygons[face].vertices();
            for (int i = 0; i < to.length; i++) {
                to[i] = to[i].remap(from[i].u(), from[i].v());
            }
        }
    }
}
