package me.mossfet.morearmorstands.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import me.mossfet.morearmorstands.client.model.WolfArmorStandModel;
import me.mossfet.morearmorstands.client.renderer.entity.state.WolfArmorStandRenderState;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;

final class WolfStandCollarLayer extends RenderLayer<WolfArmorStandRenderState, WolfArmorStandModel> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/wolf/wolf_collar.png");
    private static final Identifier BABY_TEXTURE = Identifier.withDefaultNamespace("textures/entity/wolf/wolf_collar_baby.png");
    private final WolfArmorStandModel collar;
    private final WolfArmorStandModel babyCollar;

    WolfStandCollarLayer(WolfArmorStandRenderer renderer, EntityRendererProvider.Context context) {
        super(renderer);
        babyCollar = renderer.baby;
        // The collar texture uses the adult wolf's UVs, which differ from the wooden model's.
        collar = renderer.getModel().equipmentModel(context.bakeLayer(ModelLayers.WOLF));
    }

    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light, WolfArmorStandRenderState state,
                       float yRot, float xRot) {
        if (state.collarColor == null || state.isInvisible) {
            return;
        }
        int color = CommonColors.TEXTURE_TINT_COLORS.pick(state.collarColor);
        WolfArmorStandModel model = state.babyStand ? babyCollar : collar;
        Identifier texture = state.babyStand ? BABY_TEXTURE : TEXTURE;
        collector.order(1).submitModel(model, state, stack, RenderTypes.entityCutout(texture),
                light, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
    }
}
