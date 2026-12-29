package dev.twinblade.neoforge;

import dev.twinblade.TwinbladeContent;
import dev.twinblade.weapon.TwinbladeWeaponCategories;
import dev.twinblade.weapon.TwinbladeWeaponDefinitions;
import yesman.epicfight.registry.deferred.ItemPresetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredWeapon;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

public final class TwinbladeWeaponPresets {
    public static final ItemPresetRegister REGISTRY = ItemPresetRegister.create(TwinbladeMod.MOD_ID);

    public static final DeferredWeapon TWINBLADE = REGISTRY.registerWeapon(
            TwinbladeContent.WEAPON_PRESET_ID,
            () -> TwinbladeWeaponDefinitions.create(
                    TwinbladeWeaponCategories.TWINBLADE,
                    TwinbladeMovesets.TWINBLADE,
                    TwinbladeMovesets.TWINBLADE_EXTENDED,
                    TwinbladeMovesets.TWINBLADE_ENDLESS,
                    TwinbladeWeaponPresets::isExtendedComboEnabled,
                    TwinbladeWeaponPresets::isEndlessOnslaughtEnabled
            )
    );

    private TwinbladeWeaponPresets() {
    }

    /**
     * Extended combo requires the passive equipped in a skill slot and not
     * disabled — learning alone ({@code hasLearned}) is not enough. De-equipping
     * in the Skill Edit UI clears the container while leaving the skill learned.
     */
    static boolean isExtendedComboEnabled(PlayerPatch<?> player) {
        return player.getSkillContainerFor(TwinbladeSkills.EXTENDED_COMBO.get())
                .filter(container -> !container.isDisabled())
                .map(SkillContainer::hasSkill)
                .orElse(false);
    }

    /** Same equipped-and-enabled rule as {@link #isExtendedComboEnabled}. */
    static boolean isEndlessOnslaughtEnabled(PlayerPatch<?> player) {
        return player.getSkillContainerFor(TwinbladeSkills.ENDLESS_ONSLAUGHT.get())
                .filter(container -> !container.isDisabled())
                .map(SkillContainer::hasSkill)
                .orElse(false);
    }
}
