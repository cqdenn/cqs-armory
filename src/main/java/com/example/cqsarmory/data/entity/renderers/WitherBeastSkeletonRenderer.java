package com.example.cqsarmory.data.entity.renderers;

import com.example.cqsarmory.models.WitherBeastSkeletonModel;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class WitherBeastSkeletonRenderer extends AbstractSpellCastingMobRenderer {
    public WitherBeastSkeletonRenderer(EntityRendererProvider.Context context) {
        super(context, new WitherBeastSkeletonModel());
        this.withScale(1.2f);
    }
}
