package com.example.cqsarmory.models;

import com.example.cqsarmory.CqsArmory;
import com.example.cqsarmory.data.entity.living.WitherBeast;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob;
import io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMobModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3d;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.dataticket.DataTicket;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class WitherBeastModel extends AbstractSpellCastingMobModel {
    private static final Set<String> PILOT_PARENTS = Set.of("mech_root", "mech_hips", "mech_torso");
    private static final double BLEND_TICKS = 4;
    private static final DataTicket<ClipBlend> CLIP_BLEND = new DataTicket<>("clip_blend", ClipBlend.class);

    @Override
    public ResourceLocation getTextureResource(AbstractSpellCastingMob beast) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "textures/entity/wither_beast.png");
    }

    @Override
    public ResourceLocation getModelResource(AbstractSpellCastingMob beast) {
        return ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "geo/wither_beast.geo.json");
    }

    @Override
    public ResourceLocation[] getAnimationResourceFallbacks(AbstractSpellCastingMob beast) {
        return new ResourceLocation[]{
                ResourceLocation.fromNamespaceAndPath(CqsArmory.MODID, "animations/wither_beast.animation.json")
        };
    }

    @Override
    public void setCustomAnimations(AbstractSpellCastingMob mob, long instanceId, AnimationState<AbstractSpellCastingMob> state) {
        super.setCustomAnimations(mob, instanceId, state);
        WitherBeast beast = (WitherBeast) mob;
        boolean caster = beast.getStage() == WitherBeast.Stage.CASTER;
        if (!caster) {
            this.blendClips(beast, instanceId);
        }
        for (GeoBone bone : this.getAnimationProcessor().getRegisteredBones()) {
            String name = bone.getName();
            if (name.startsWith("mech_")) {
                bone.setHidden(caster);
                bone.setChildrenHidden(caster && !PILOT_PARENTS.contains(name));
            } else if (name.startsWith("lost_")) {
                int mark = Integer.parseInt(name.split("_")[1]);
                bone.setHidden(caster || mark >= beast.lowestLostMark());
            }
        }
    }

    private void blendClips(WitherBeast beast, long instanceId) {
        AnimatableManager<WitherBeast> manager = beast.getAnimatableInstanceCache().getManagerForId(instanceId);
        ClipBlend blend = manager.getData(CLIP_BLEND);
        if (blend == null) {
            blend = new ClipBlend();
            manager.setData(CLIP_BLEND, blend);
        }
        blend.apply(beast.playingClip(), manager.getLastUpdateTime(), this.getAnimationProcessor().getRegisteredBones());
    }

    private record BonePose(Vector3d rotation, Vector3d position) {
    }

    // a controller's own transition holds the clip back until it ends, so his hits would come late
    private static class ClipBlend {
        @Nullable
        private RawAnimation clip;
        private double changedAt;
        private Map<String, BonePose> leaving = Map.of();
        private Map<String, BonePose> drawn = Map.of();

        private void apply(@Nullable RawAnimation playing, double time, Collection<GeoBone> bones) {
            if (!Objects.equals(playing, this.clip)) {
                this.clip = playing;
                this.changedAt = time;
                this.leaving = this.drawn;
            }
            double share = Mth.smoothstep(Mth.clamp((time - this.changedAt) / BLEND_TICKS, 0, 1));
            this.drawn = new HashMap<>();
            for (GeoBone bone : bones) {
                BonePose from = this.leaving.get(bone.getName());
                if (from != null && share < 1) {
                    bone.updateRotation(turned(share, from.rotation.x, bone.getRotX()), turned(share, from.rotation.y, bone.getRotY()),
                            turned(share, from.rotation.z, bone.getRotZ()));
                    bone.updatePosition((float) Mth.lerp(share, from.position.x, bone.getPosX()), (float) Mth.lerp(share, from.position.y, bone.getPosY()),
                            (float) Mth.lerp(share, from.position.z, bone.getPosZ()));
                    // else GeckoLib takes this pose for a clip's own in the next frame
                    bone.resetStateChanges();
                }
                this.drawn.put(bone.getName(), new BonePose(bone.getRotationVector(), bone.getPositionVector()));
            }
        }

        private static float turned(double share, double from, double to) {
            double shortWay = to - from - Mth.TWO_PI * Math.round((to - from) / Mth.TWO_PI);
            return (float) (from + share * shortWay);
        }
    }
}
