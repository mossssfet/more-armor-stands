package me.mossfet.morearmorstands.client.renderer.entity;

import me.mossfet.morearmorstands.MoreArmorStands;
import me.mossfet.morearmorstands.client.model.HorseArmorStandModel;
import me.mossfet.morearmorstands.client.model.ModEntityModelLayers;
import me.mossfet.morearmorstands.client.renderer.entity.state.HorseArmorStandRenderState;
import me.mossfet.morearmorstands.entity.HorseArmorStand;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.SimpleEquipmentLayer;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class HorseArmorStandRenderer extends QuadrupedArmorStandRenderer<HorseArmorStand, HorseArmorStandRenderState, HorseArmorStandModel> {
    private static final Identifier TEXTURE = MoreArmorStands.id("textures/entity/horse_armor_stand.png");

    public HorseArmorStandRenderer(EntityRendererProvider.Context context) {
        super(context, new HorseArmorStandModel(context.bakeLayer(ModEntityModelLayers.HORSE_ARMOR_STAND)),
                new HorseArmorStandModel(context.bakeLayer(ModelLayers.HORSE)),
                new HorseArmorStandModel(context.bakeLayer(ModelLayers.HORSE_BABY)),
                new HorseArmorStandModel(context.bakeLayer(ModelLayers.HORSE_BABY)), TEXTURE);
        HorseArmorStandModel armor = model.equipmentModel(context.bakeLayer(ModelLayers.HORSE_ARMOR));
        HorseArmorStandModel saddle = model.equipmentModel(context.bakeLayer(ModelLayers.HORSE_SADDLE));
        // Small stands use the same proportions, scaled together with their equipment.
        addLayer(new SimpleEquipmentLayer<>(this, context.getEquipmentRenderer(), LayerType.HORSE_BODY,
                state -> state.babyStand ? ItemStack.EMPTY : state.bodyArmor, armor, armor, 2));
        addLayer(new SimpleEquipmentLayer<>(this, context.getEquipmentRenderer(), LayerType.HORSE_SADDLE,
                state -> state.babyStand ? ItemStack.EMPTY : state.saddle, saddle, saddle, 2));
    }

    @Override
    public HorseArmorStandRenderState createRenderState() {
        return new HorseArmorStandRenderState();
    }

    @Override
    public void extractRenderState(HorseArmorStand entity, HorseArmorStandRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.saddle = entity.getItemBySlot(EquipmentSlot.SADDLE).copy();
    }
}
