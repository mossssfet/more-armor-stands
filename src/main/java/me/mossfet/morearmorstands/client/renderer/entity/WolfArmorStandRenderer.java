package me.mossfet.morearmorstands.client.renderer.entity;

import me.mossfet.morearmorstands.MoreArmorStands;
import me.mossfet.morearmorstands.client.model.WolfArmorStandModel;
import me.mossfet.morearmorstands.client.model.ModEntityModelLayers;
import me.mossfet.morearmorstands.client.renderer.entity.state.WolfArmorStandRenderState;
import me.mossfet.morearmorstands.entity.WolfArmorStand;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public class WolfArmorStandRenderer extends QuadrupedArmorStandRenderer<WolfArmorStand, WolfArmorStandRenderState, WolfArmorStandModel> {
    private static final Identifier TEXTURE = MoreArmorStands.id("textures/entity/wolf_armor_stand.png");

    public WolfArmorStandRenderer(EntityRendererProvider.Context context) {
        super(context, new WolfArmorStandModel(context.bakeLayer(ModEntityModelLayers.WOLF_ARMOR_STAND)));
        addLayer(new WolfStandArmorLayer(this, context));
    }

    @Override
    public Identifier getTextureLocation(WolfArmorStandRenderState state) {
        return TEXTURE;
    }

    @Override
    public WolfArmorStandRenderState createRenderState() {
        return new WolfArmorStandRenderState();
    }

}
