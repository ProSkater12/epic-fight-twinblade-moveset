package dev.twinblade.neoforge;

import dev.twinblade.TwinbladeContent;
import dev.twinblade.skill.TwinbladeDisciplineSkill;
import dev.twinblade.skill.TwinbladeEndlessOnslaughtSkill;
import dev.twinblade.skill.TwinbladeExtendedComboSkill;
import dev.twinblade.skill.TwinbladeFallingSpinSkill;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.passive.PassiveSkill;

public final class TwinbladeSkills {
    public static final DeferredRegister<Skill> REGISTRY =
            DeferredRegister.create(EpicFightRegistries.Keys.SKILL, TwinbladeMod.MOD_ID);

    public static final DeferredHolder<Skill, TwinbladeDisciplineSkill> TWINBLADE_DISCIPLINE =
            REGISTRY.register(TwinbladeContent.TWINBLADE_DISCIPLINE.id(), key ->
                    PassiveSkill.createPassiveBuilder(TwinbladeDisciplineSkill::new).build(key)
            );

    /**
     * Learnable PASSIVE. Skill Book teaches it; equipping it in a passive slot
     * (enabled) unlocks auto.006–011. {@code hasLearned} alone is not enough.
     */
    public static final DeferredHolder<Skill, TwinbladeExtendedComboSkill> EXTENDED_COMBO =
            REGISTRY.register(TwinbladeContent.EXTENDED_COMBO_SKILL_ID, key ->
                    PassiveSkill.createPassiveBuilder(TwinbladeExtendedComboSkill::new).build(key)
            );

    /**
     * Learnable PASSIVE. Equipping it (enabled) loops auto.006–009 + auto.repeat.006
     * after auto.001–005.
     */
    public static final DeferredHolder<Skill, TwinbladeEndlessOnslaughtSkill> ENDLESS_ONSLAUGHT =
            REGISTRY.register(TwinbladeContent.ENDLESS_ONSLAUGHT_SKILL_ID, key ->
                    PassiveSkill.createPassiveBuilder(TwinbladeEndlessOnslaughtSkill::new).build(key)
            );

    /** Learnable MOVER. Hold attack while falling; 5 s cooldown after it ends. */
    public static final DeferredHolder<Skill, TwinbladeFallingSpinSkill> FALLING_SPIN =
            REGISTRY.register(TwinbladeContent.FALLING_SPIN_SKILL_ID, key ->
                    TwinbladeFallingSpinSkill.createFallingSpinBuilder().build(key)
            );

    private TwinbladeSkills() {
    }
}
