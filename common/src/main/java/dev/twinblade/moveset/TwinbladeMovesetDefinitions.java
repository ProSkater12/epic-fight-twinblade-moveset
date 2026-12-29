package dev.twinblade.moveset;

import dev.twinblade.TwinbladeContent;
import dev.twinblade.weapon.TwinbladeStyles;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.item.Style;

/**
 * Shared Twinblade moveset definition. Loader adapters only register the result.
 *
 * Locomotion and auto combo use custom Twinblade clips. Dash, air slash, mount,
 * and remaining living motions still fall back to Epic Fight spear animations
 * until those Twinblade assets are wired.
 *
 * Epic Fight's basic-attack skill treats {@code addComboAttacks} as:
 * {@code [auto...], dash, airSlash} — the last two slots are reserved.
 *
 * Base moveset: auto.001–005. Extended moveset: auto.001–011 (unlocked when the
 * player has learned {@code twinblade:extended_combo}). Endless moveset:
 * auto.001–009 + auto.repeat.006, looping back to 006 ({@link TwinbladeEndlessCombo}).
 */
public final class TwinbladeMovesetDefinitions {
    private TwinbladeMovesetDefinitions() {
    }

    public static Moveset.Builder createBase(Holder<Skill> passiveSkill) {
        return livingAndMount(passiveSkill)
                .addComboAttacks(
                        TwinbladeAnimations.AUTO_001,
                        TwinbladeAnimations.AUTO_002,
                        TwinbladeAnimations.AUTO_003,
                        TwinbladeAnimations.AUTO_004,
                        TwinbladeAnimations.AUTO_005,
                        Animations.SPEAR_DASH,
                        Animations.SPEAR_TWOHAND_AIR_SLASH
                );
    }

    public static Moveset.Builder createExtended(Holder<Skill> passiveSkill) {
        return livingAndMount(passiveSkill)
                .addComboAttacks(
                        TwinbladeAnimations.AUTO_001,
                        TwinbladeAnimations.AUTO_002,
                        TwinbladeAnimations.AUTO_003,
                        TwinbladeAnimations.AUTO_004,
                        TwinbladeAnimations.AUTO_005,
                        TwinbladeAnimations.AUTO_006,
                        TwinbladeAnimations.AUTO_007,
                        TwinbladeAnimations.AUTO_008,
                        TwinbladeAnimations.AUTO_009,
                        TwinbladeAnimations.AUTO_010,
                        TwinbladeAnimations.AUTO_011,
                        Animations.SPEAR_DASH,
                        Animations.SPEAR_TWOHAND_AIR_SLASH
                );
    }

    public static Moveset.Builder createEndless(Holder<Skill> passiveSkill) {
        return livingAndMount(passiveSkill)
                .addComboAttacks(
                        TwinbladeAnimations.AUTO_001,
                        TwinbladeAnimations.AUTO_002,
                        TwinbladeAnimations.AUTO_003,
                        TwinbladeAnimations.AUTO_004,
                        TwinbladeAnimations.AUTO_005,
                        TwinbladeAnimations.AUTO_006,
                        TwinbladeAnimations.AUTO_007,
                        TwinbladeAnimations.AUTO_008,
                        TwinbladeAnimations.AUTO_009,
                        TwinbladeAnimations.AUTO_REPEAT_006,
                        Animations.SPEAR_DASH,
                        Animations.SPEAR_TWOHAND_AIR_SLASH
                );
    }

    /** @deprecated use {@link #createBase} */
    @Deprecated
    public static Moveset.Builder create(Holder<Skill> passiveSkill) {
        return createBase(passiveSkill);
    }

    /**
     * Same style-to-moveset mapping the weapon capability registers:
     * {@link TwinbladeStyles#ENDLESS_ONSLAUGHT} uses {@link #createEndless},
     * {@link TwinbladeStyles#EXTENDED_COMBO} uses {@link #createExtended},
     * every other style uses {@link #createBase}.
     */
    public static Moveset.Builder createForStyle(Style style, Holder<Skill> passiveSkill) {
        if (style == TwinbladeStyles.ENDLESS_ONSLAUGHT) {
            return createEndless(passiveSkill);
        }
        if (style == TwinbladeStyles.EXTENDED_COMBO) {
            return createExtended(passiveSkill);
        }
        return createBase(passiveSkill);
    }

    /**
     * Ground combo hits only. Epic Fight {@code ComboAttacks} reserves the last
     * two {@code addComboAttacks} slots for dash and air slash.
     */
    public static int groundComboHitCount(Moveset.Builder builder) {
        Moveset moveset = builder.build(ResourceLocation.fromNamespaceAndPath(
                TwinbladeContent.MOD_ID,
                "ground_combo_count"
        ));
        return moveset.getComboAttackAnimations().size() - 2;
    }

    private static Moveset.Builder livingAndMount(Holder<Skill> passiveSkill) {
        return Moveset.builder()
                .addLivingMotionModifier(LivingMotions.IDLE, TwinbladeAnimations.IDLE)
                .addLivingMotionsRecursive(
                        Animations.BIPED_HOLD_SPEAR,
                        LivingMotions.SWIM, LivingMotions.JUMP,
                        LivingMotions.KNEEL, LivingMotions.SNEAK
                )
                .addLivingMotionsRecursive(
                        TwinbladeAnimations.WALK,
                        LivingMotions.WALK, LivingMotions.CHASE
                )
                .addLivingMotionModifier(LivingMotions.RUN, TwinbladeAnimations.RUN)
                .addLivingMotionModifier(LivingMotions.BLOCK, Animations.SPEAR_GUARD)
                .addMountAttacks(Animations.SPEAR_MOUNT_ATTACK)
                .setPassiveSkill(passiveSkill);
    }
}
