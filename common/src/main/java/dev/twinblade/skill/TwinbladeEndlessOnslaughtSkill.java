package dev.twinblade.skill;

import yesman.epicfight.skill.SkillBuilder;
import yesman.epicfight.skill.passive.PassiveSkill;

/**
 * Learnable passive. Equipping it in a passive skill slot (and leaving it
 * enabled) switches twinblades to auto.001–005 followed by an endless loop of
 * auto.006–009 and {@code auto.repeat.006}. The skill itself has no runtime tick
 * effect: style selection picks the moveset and
 * {@code TwinbladeEndlessCombo} rewinds the combo counter.
 */
public final class TwinbladeEndlessOnslaughtSkill extends PassiveSkill {
    public TwinbladeEndlessOnslaughtSkill(SkillBuilder<?> builder) {
        super(builder);
    }
}
