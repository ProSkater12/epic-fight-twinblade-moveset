package dev.twinblade.moveset;

import dev.twinblade.TwinbladeContent;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.AnimationManager.AnimationRegistryEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.MovementAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Armatures;

/**
 * Twinblade animation accessors. JSON clips live under
 * {@code assets/twinblade/animmodels/animations/} and are keyed by the
 * accessor path (for example {@code twinblade.idle.json}).
 */
public final class TwinbladeAnimations {

    private static final float AUTO_001_004_BASIS_ATTACK_SPEED = 1.1F;
    private static final float AUTO_006_009_BASIS_ATTACK_SPEED = 1.0F;

    private static final float AUTO_001_004_DAMAGE_MULTIPLIER = 0.5F;
    private static final float AUTO_005_DAMAGE_MULTIPLIER = 1.5F;

    /** Last keyframe time in {@code twinblade.auto.011.json} (116 frames @ 60fps). */
    private static final float AUTO_011_END = 1.93F;

    public static AnimationAccessor<StaticAnimation> IDLE;
    public static AnimationAccessor<MovementAnimation> WALK;
    public static AnimationAccessor<MovementAnimation> RUN;

    public static AnimationAccessor<ComboAttackAnimation> AUTO_001;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_002;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_003;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_004;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_005;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_006;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_007;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_008;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_009;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_010;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_011;
    public static AnimationAccessor<ComboAttackAnimation> AUTO_REPEAT_006;
    public static AnimationAccessor<FallingSpinAnimation> FALLING_SPIN;

    private TwinbladeAnimations() {
    }

    public static void register(AnimationRegistryEvent event) {
        event.newBuilder(TwinbladeContent.MOD_ID, TwinbladeAnimations::build);
    }

    private static void build(AnimationBuilder builder) {
        IDLE = builder.nextAccessor("twinblade.idle", accessor ->
                new StaticAnimation(true, accessor, Armatures.BIPED));
        WALK = builder.nextAccessor("twinblade.walk", accessor ->
                new MovementAnimation(true, accessor, Armatures.BIPED));
        RUN = builder.nextAccessor("twinblade.run", accessor ->
                new MovementAnimation(true, accessor, Armatures.BIPED));

        // Times are authored clip seconds (frame / 60) and scale with playback speed.
        // antic..contact covers the frames where the blade crosses a target ahead.
        // recovery sits 1-2 game ticks before the last keyframe: the next hit is requested
        // once recovery has passed and starts 1-2 ticks later, i.e. on the matching end pose.
        // A recovery past the end of the clip drops the player into idle between hits.
        AUTO_001 = builder.nextAccessor("twinblade.auto.001", accessor ->
                fastAuto(accessor, 0.20F, 0.24F, 0.24F));
        AUTO_002 = builder.nextAccessor("twinblade.auto.002", accessor ->
                fastAuto(accessor, 0.15F, 0.24F, 0.24F));
        AUTO_003 = builder.nextAccessor("twinblade.auto.003", accessor ->
                fastAuto(accessor, 0.15F, 0.24F, 0.24F));
        AUTO_004 = builder.nextAccessor("twinblade.auto.004", accessor ->
                fastAuto(accessor, 0.20F, 0.30F, 0.30F));
        AUTO_005 = builder.nextAccessor("twinblade.auto.005", accessor ->
                withDamage(combo(accessor, 0.20F, 0.40F, 0.65F), AUTO_005_DAMAGE_MULTIPLIER));
        AUTO_006 = builder.nextAccessor("twinblade.auto.006", accessor ->
                spin(accessor, 0.23F, 0.29F, 0.29F));
        AUTO_007 = builder.nextAccessor("twinblade.auto.007", accessor ->
                spin(accessor, 0.15F, 0.30F, 0.48F));
        AUTO_008 = builder.nextAccessor("twinblade.auto.008", accessor ->
                spin(accessor, 0.16F, 0.29F, 0.29F));
        AUTO_009 = builder.nextAccessor("twinblade.auto.009", accessor ->
                spin(accessor, 0.15F, 0.30F, 0.52F));
        AUTO_010 = builder.nextAccessor("twinblade.auto.010", accessor ->
                combo(accessor, 0.22F, 0.65F, 0.76F));
        AUTO_011 = builder.nextAccessor("twinblade.auto.011", TwinbladeAnimations::finisher011);
        // 0.6 s (36 frames) from the end of 009 back to the start of 006, with one full turn
        // of the blades; the hit covers the fastest part of that turn.
        AUTO_REPEAT_006 = builder.nextAccessor("twinblade.auto.repeat.006", accessor ->
                spin(accessor, 0.18F, 0.36F, 0.48F));
        // One 0.5 s revolution of the blades above the raised hands, looped while the skill is active.
        FALLING_SPIN = builder.nextAccessor("twinblade.skill.falling_spin", accessor ->
                new FallingSpinAnimation(accessor, Armatures.BIPED));
    }

    private static ComboAttackAnimation fastAuto(
            AnimationAccessor<? extends ComboAttackAnimation> accessor,
            float antic,
            float contact,
            float recovery
    ) {
        return withDamage(
                combo(accessor, antic, contact, recovery, AUTO_001_004_BASIS_ATTACK_SPEED),
                AUTO_001_004_DAMAGE_MULTIPLIER
        );
    }

    /** Multiplies the damage of a single-phase attack. */
    private static ComboAttackAnimation withDamage(ComboAttackAnimation animation, float multiplier) {
        return animation.addProperty(AttackPhaseProperty.DAMAGE_MODIFIER, ValueModifier.multiplier(multiplier));
    }

    private static ComboAttackAnimation spin(
            AnimationAccessor<? extends ComboAttackAnimation> accessor,
            float antic,
            float contact,
            float recovery
    ) {
        return combo(accessor, antic, contact, recovery, AUTO_006_009_BASIS_ATTACK_SPEED);
    }

    private static ComboAttackAnimation combo(
            AnimationAccessor<? extends ComboAttackAnimation> accessor,
            float antic,
            float contact,
            float recovery
    ) {
        return combo(accessor, antic, contact, recovery, 1.2F);
    }

    private static ComboAttackAnimation combo(
            AnimationAccessor<? extends ComboAttackAnimation> accessor,
            float antic,
            float contact,
            float recovery,
            float basisAttackSpeed
    ) {
        return new ComboAttackAnimation(
                0.05F,
                antic,
                contact,
                recovery,
                null,
                Armatures.BIPED.get().toolR,
                accessor,
                Armatures.BIPED
        ).addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, basisAttackSpeed);
    }

    /**
     * Multi-phase finisher: take-off sweep, two hits of the aerial twist, landing hit.
     * Every phase but the last has {@code recovery == end}: combo input is allowed between
     * recovery and end, so any gap there would let spam cut the finisher short.
     */
    private static ComboAttackAnimation finisher011(
            AnimationAccessor<? extends ComboAttackAnimation> accessor
    ) {
        var toolR = Armatures.BIPED.get().toolR;
        return new ComboAttackAnimation(
                0.05F,
                accessor,
                Armatures.BIPED,
                // start, antic, contact, recovery, end
                new Phase(0.00F, 0.42F, 0.55F, 0.58F, 0.58F, toolR, null),
                new Phase(0.58F, 0.61F, 0.76F, 0.79F, 0.79F, toolR, null),
                new Phase(0.79F, 0.82F, 0.98F, 1.04F, 1.04F, toolR, null),
                new Phase(1.04F, 1.10F, 1.25F, 1.83F, AUTO_011_END, toolR, null)
        ).addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, 1.0F);
    }
}
