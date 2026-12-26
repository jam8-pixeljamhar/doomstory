package com.doomstory;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** The story villain. Has no AI: the scene director moves him. */
public class DoomVillain extends Mob implements GeoEntity {
    public static final int IDLE = 0, FLY = 1, LAND = 2, TALK = 3, POINT = 4, BLAST = 5,
            FALL = 6, LAUNCHED = 7, WALK = 8;

    private static final EntityDataAccessor<Integer> ANIM =
            SynchedEntityData.defineId(DoomVillain.class, EntityDataSerializers.INT);

    private static final RawAnimation[] ANIMS = {
            RawAnimation.begin().thenLoop("idle"),
            RawAnimation.begin().thenLoop("fly"),
            RawAnimation.begin().thenPlayAndHold("land"),
            RawAnimation.begin().thenLoop("talk"),
            RawAnimation.begin().thenPlayAndHold("point"),
            RawAnimation.begin().thenPlayAndHold("blast"),
            RawAnimation.begin().thenLoop("fall"),
            RawAnimation.begin().thenLoop("launched"),
            RawAnimation.begin().thenLoop("walk")
    };

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DoomVillain(EntityType<? extends DoomVillain> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ANIM, IDLE);
    }

    public void setAnim(int anim) {
        entityData.set(ANIM, anim);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    // Never saved to the world, so no leftover villains after a crash or quit
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5,
                state -> state.setAndContinue(ANIMS[entityData.get(ANIM)])));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
