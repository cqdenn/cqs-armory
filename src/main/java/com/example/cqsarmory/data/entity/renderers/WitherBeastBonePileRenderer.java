package com.example.cqsarmory.data.entity.renderers;

import com.example.cqsarmory.data.entity.living.WitherBeastBonePile;
import com.example.cqsarmory.models.WitherBeastBonePileModel;
import io.redspace.ironsspellbooks.render.GeoLivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class WitherBeastBonePileRenderer extends GeoLivingEntityRenderer<WitherBeastBonePile> {
    public WitherBeastBonePileRenderer(EntityRendererProvider.Context context) {
        super(context, new WitherBeastBonePileModel());
    }
}
