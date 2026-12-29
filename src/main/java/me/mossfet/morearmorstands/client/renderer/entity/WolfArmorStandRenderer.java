package me.mossfet.morearmorstands.client.renderer.entity;

import me.mossfet.morearmorstands.MoreArmorStands;
import me.mossfet.morearmorstands.client.model.WolfArmorStandModel;
import me.mossfet.morearmorstands.client.model.ModEntityModelLayers;
import me.mossfet.morearmorstands.client.renderer.entity.state.WolfArmorStandRenderState;
import me.mossfet.morearmorstands.entity.WolfArmorStand;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public class WolfArmorStandRenderer extends QuadrupedArmorStandRenderer<WolfArmorStand, WolfArmorStandRenderState, WolfArmorStandModel> {
    private static final Identifier TEXTURE = MoreArmorStands.id("textures/entity/wolf_armor_stand.png");

    public WolfArmorStandRenderer(EntityRendererProvider.Context context) {
        super(context, new WolfArmorStandModel(context.bakeLayer(ModEntityModelLayers.WOLF_ARMOR_STAND)),
                new WolfArmorStandModel(context.bakeLayer(ModEntityModelLayers.WOLF_MANNEQUIN)),
                new WolfArmorStandModel(context.bakeLayer(ModelLayers.WOLF_BABY)),
                new WolfArmorStandModel(context.bakeLayer(ModelLayers.WOLF_BABY)), TEXTURE);
        addLayer(new WolfStandArmorLayer(this, context));
        addLayer(new WolfStandCollarLayer(this, context));
    }

    @Override
    public void extractRenderState(WolfArmorStand entity, WolfArmorStandRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.sitting = entity.isSitting();
        state.collarColor = entity.getCollarColor();
    }

    @Override
    public WolfArmorStandRenderState createRenderState() {
        return new WolfArmorStandRenderState();
    }

}
