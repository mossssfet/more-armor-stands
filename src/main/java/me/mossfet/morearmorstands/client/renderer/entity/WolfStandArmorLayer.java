package me.mossfet.morearmorstands.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import me.mossfet.morearmorstands.client.model.WolfArmorStandModel;
import me.mossfet.morearmorstands.client.renderer.entity.state.WolfArmorStandRenderState;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.item.equipment.Equippable;

// WolfArmorLayer owns an animated AdultWolfModel, so submit the same layers on the posed stand instead.
final class WolfStandArmorLayer extends RenderLayer<WolfArmorStandRenderState, WolfArmorStandModel> {
    private static final int ARMOR_ORDER = 1;
    private static final Map<Crackiness.Level, Identifier> CRACKS = Map.of(
            Crackiness.Level.LOW, Identifier.withDefaultNamespace("textures/entity/wolf/wolf_armor_crackiness_low.png"),
            Crackiness.Level.MEDIUM, Identifier.withDefaultNamespace("textures/entity/wolf/wolf_armor_crackiness_medium.png"),
            Crackiness.Level.HIGH, Identifier.withDefaultNamespace("textures/entity/wolf/wolf_armor_crackiness_high.png")
    );

    private final WolfArmorStandModel armor;
    private final EquipmentLayerRenderer equipment;

    WolfStandArmorLayer(WolfArmorStandRenderer renderer, EntityRendererProvider.Context context) {
        super(renderer);
        armor = renderer.getModel().equipmentModel(context.bakeLayer(ModelLayers.WOLF_ARMOR));
        equipment = context.getEquipmentRenderer();
    }

    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light, WolfArmorStandRenderState state,
                       float yRot, float xRot) {
        Equippable equippable = state.bodyArmor.get(DataComponents.EQUIPPABLE);
        if (state.babyStand || equippable == null || equippable.assetId().isEmpty()) {
            return;
        }

        int nextOrder = equipment.renderLayers(LayerType.WOLF_BODY, equippable.assetId().get(), armor, state,
                state.bodyArmor, stack, collector, light, null, state.outlineColor, ARMOR_ORDER);
        Identifier cracks = CRACKS.get(Crackiness.WOLF_ARMOR.byDamage(state.bodyArmor));
        if (nextOrder > ARMOR_ORDER && cracks != null) {
            collector.order(nextOrder).submitModel(armor, state, stack, RenderTypes.wolfArmorCracks(cracks),
                    light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        }
    }
}
