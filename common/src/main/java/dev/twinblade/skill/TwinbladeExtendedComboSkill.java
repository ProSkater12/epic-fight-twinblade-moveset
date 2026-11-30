package dev.twinblade.skill;

import yesman.epicfight.skill.SkillBuilder;
import yesman.epicfight.skill.passive.PassiveSkill;

/**
 * Learnable passive. Equipping it in a passive skill slot (and leaving it
 * enabled) unlocks twinblade auto hits {@code auto.006}–{@code auto.011}. Learning
 * alone is not enough — style resolution requires an equipped, non-disabled
 * skill container. The skill itself has no runtime tick effect.
 */
public final class TwinbladeExtendedComboSkill extends PassiveSkill {
    public TwinbladeExtendedComboSkill(SkillBuilder<?> builder) {
        super(builder);
    }
}
