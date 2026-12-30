package com.example.cqsarmory.data.entity.renderers;

import com.example.cqsarmory.data.entity.living.ScorchedBlazeRod;
import com.example.cqsarmory.models.ScorchedBlazeRodModel;
import io.redspace.ironsspellbooks.render.GeoLivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ScorchedBlazeRodRenderer extends GeoLivingEntityRenderer<ScorchedBlazeRod> {
    public ScorchedBlazeRodRenderer(EntityRendererProvider.Context context) {
        super(context, new ScorchedBlazeRodModel());
    }
}
