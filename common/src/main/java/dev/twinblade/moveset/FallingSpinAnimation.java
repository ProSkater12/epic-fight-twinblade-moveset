package dev.twinblade.moveset;

import com.mojang.datafixers.util.Pair;
import dev.twinblade.TwinbladeContent;
import dev.twinblade.skill.FallingSpinRules;
import dev.twinblade.skill.TwinbladeFallingSpinSkill;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.LinkAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.OBBCollider;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Loops one revolution of the overhead blades, with one hit each, until the skill stops it.
 * Movement and turning stay free and the clip adds no root motion, so vanilla
 * gravity and Slow Falling drive the descent.
 */
public final class FallingSpinAnimation extends AttackAnimation {
    /**
     * Box around the player at the height of the overhead blades (about 2.2 blocks
     * above the feet). Horizontal reach matches the twinblade; the vertical span
     * 1.0 to 3.0 also catches targets at the same height as the falling player.
     */
    private static final Collider OVERHEAD_COLLIDER = new OBBCollider(
            TwinbladeContent.TWINBLADE_REACH, 1.0D, TwinbladeContent.TWINBLADE_REACH,
            0.0D, 2.0D, 0.0D);

    public FallingSpinAnimation(
            AnimationAccessor<? extends AttackAnimation> accessor,
            AssetAccessor<? extends Armature> armature
    ) {
        super(0.15F, FallingSpinRules.HIT_START, FallingSpinRules.HIT_START, FallingSpinRules.HIT_END,
                FallingSpinRules.CYCLE_SECONDS, OVERHEAD_COLLIDER, armature.get().rootJoint, accessor, armature);
        this.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER,
                ValueModifier.multiplier(FallingSpinRules.DAMAGE_MULTIPLIER));

        // Drop the target tracking and momentum stop that attack animations add.
        this.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        this.removeProperty(ActionAnimationProperty.COORD_SET_TICK);
        this.removeProperty(ActionAnimationProperty.DEST_LOCATION_PROVIDER);
        this.removeProperty(ActionAnimationProperty.ENTITY_YROT_PROVIDER);
        this.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        this.addProperty(StaticAnimationProperty.ELAPSED_TIME_MODIFIER,
                (animation, entitypatch, speed, previous, next) -> {
                    if (!animation.isLinkAnimation()) {
                        return Pair.of(previous, next);
                    }
                    boolean stopped = entitypatch.getAnimator().getPlayerFor(null).isEnd();
                    return Pair.of(previous, FallingSpinRules.linkTime(stopped, previous, next));
                });

        this.stateSpectrumBlueprint.clear()
                .newTimePair(0.0F, Float.MAX_VALUE)
                .addState(EntityState.UPDATE_LIVING_MOTION, false)
                .addState(EntityState.COMBO_ATTACKS_DOABLE, false)
                .addState(EntityState.SKILL_EXECUTABLE, false)
                .addState(EntityState.INACTION, true)
                // Entering this window each cycle clears the hit list.
                .newTimePair(FallingSpinRules.HIT_START, FallingSpinRules.HIT_END)
                .addState(EntityState.ATTACKING, true)
                .addState(EntityState.PHASE_LEVEL, 2);
    }

    @Override
    public boolean isRepeat() {
        return true;
    }

    /** On the tick that wraps the loop, interpolated time starts below zero. */
    @Override
    public Pose getPoseByTime(LivingEntityPatch<?> entitypatch, float time, float partialTicks) {
        float total = this.getTotalTime();
        return super.getPoseByTime(entitypatch, time < 0.0F && total > 0.0F ? time + total : time, partialTicks);
    }

    /** Fixed cycle length regardless of the weapon's attack speed. */
    @Override
    public float getPlaySpeed(LivingEntityPatch<?> entitypatch, DynamicAnimation animation) {
        return 1.0F;
    }

    @Override
    protected boolean shouldMove(float currentTime) {
        return false;
    }

    @Override
    public void setLinkAnimation(
            AssetAccessor<? extends DynamicAnimation> fromAnimation,
            Pose startPose,
            boolean isOnSameLayer,
            float transitionTimeModifier,
            LivingEntityPatch<?> entitypatch,
            LinkAnimation dest
    ) {
        super.setLinkAnimation(fromAnimation, startPose, isOnSameLayer, transitionTimeModifier, entitypatch, dest);
        dest.resetNextStartTime();
        dest.setTotalTime(FallingSpinRules.LINK_SECONDS);
    }

    /**
     * Epic Fight still starts the queued animation when it is stopped during the
     * link, which would leave this loop running forever. End it right away instead.
     */
    @Override
    public void putOnPlayer(AnimationPlayer animationPlayer, LivingEntityPatch<?> entitypatch) {
        DynamicAnimation previous = animationPlayer.getAnimation().get();
        boolean cancelled = previous.isLinkAnimation()
                && previous.getRealAnimation().get() == this
                && FallingSpinRules.linkWasCancelled(
                        animationPlayer.isEnd(), animationPlayer.getElapsedTime(), previous.getTotalTime());
        super.putOnPlayer(animationPlayer, entitypatch);
        if (cancelled && !animationPlayer.isEnd()) {
            animationPlayer.terminate(entitypatch);
        }
    }

    /** Safety net: the loop never outlives the skill, whatever ended it. */
    @Override
    public void tick(LivingEntityPatch<?> entitypatch) {
        if (isOrphaned(entitypatch)) {
            AnimationPlayer player = entitypatch.getAnimator().getPlayerFor(null);
            if (!player.isEnd()) {
                player.terminate(entitypatch);
            }
            return;
        }
        super.tick(entitypatch);
    }

    /** Only the server and the local player know whether the skill is active. */
    private static boolean isOrphaned(LivingEntityPatch<?> entitypatch) {
        if (!(entitypatch instanceof PlayerPatch<?> player)
                || (player.isLogicalClient() && !player.getOriginal().isLocalPlayer())) {
            return false;
        }
        SkillContainer container = player.getSkill(SkillSlots.MOVER);
        return container == null
                || !(container.getSkill() instanceof TwinbladeFallingSpinSkill)
                || !container.isActivated();
    }
}
