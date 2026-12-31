package com.example.cqsarmory.items.armor;

import com.example.cqsarmory.data.entity.renderers.MarksmanArmorRenderer;
import com.example.cqsarmory.items.ExtendedArmorItem;
import com.example.cqsarmory.registry.ArmorMaterialsRegistry;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

import java.util.function.Consumer;

public class MarksmanArmorItem extends ExtendedArmorItem {
    public MarksmanArmorItem(Type type, Properties properties, AttributeContainer extraAttribute) {
        super(ArmorMaterialsRegistry.MARKSMAN, type, properties, genericArcherArmorAttributes(0f, 0f, 5, 0, 0.00f, 0.025f, extraAttribute));
    }
    public MarksmanArmorItem(Type type, Properties properties) {
        super(ArmorMaterialsRegistry.MARKSMAN, type, properties, genericArcherArmorAttributes(0f, 0f, 5, 0, 0.00f, 0.025f));
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private MarksmanArmorRenderer renderer;

            @Override
            public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(@Nullable T livingEntity, ItemStack itemStack, @Nullable EquipmentSlot equipmentSlot, @Nullable HumanoidModel<T> original) {
                if (this.renderer == null) {
                    this.renderer = new MarksmanArmorRenderer();
                }
                return this.renderer;
            }
        });
    }
}
