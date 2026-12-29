package dev.twinblade.weapon;

import dev.twinblade.TwinbladeContent;
import dev.twinblade.moveset.TwinbladeEndlessCombo;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.registry.deferred.holders.DeferredMoveset;
import yesman.epicfight.registry.entries.EpicFightAttributes;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.WeaponCapability;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

import java.util.function.Predicate;

/**
 * Shared Twinblade weapon capability definition. Loader adapters only register it.
 */
public final class TwinbladeWeaponDefinitions {
    /**
     * Centered on Tool_R so both blades hit. Spear-style offsets push the OBB only
     * forward (−Z); twinblade needs ±Z coverage around the grip.
     * Half-extents 0.75×0.75×2.0 with center (0,0,0) → hit volume from z=-2 to z=+2,
     * slightly wider on X/Y than the previous 0.6×0.6 for side-swipe AOE.
     */
    public static final MultiOBBCollider TWINBLADE_COLLIDER =
            new MultiOBBCollider(3, 0.75D, 0.75D, 2.0D, 0.0D, 0.0D, 0.0D);

    private TwinbladeWeaponDefinitions() {
    }

    /**
     * @param useExtendedCombo when true for the player (skill equipped and
     *                         enabled in a passive slot), selects the extended
     *                         moveset (auto.001–011); otherwise base (001–005)
     * @param useEndlessOnslaught same gate for the looping moveset; wins over
     *                         {@code useExtendedCombo} when both are true
     */
    public static WeaponCapability.Builder create(
            WeaponCategory category,
            DeferredMoveset baseMoveset,
            DeferredMoveset extendedMoveset,
            DeferredMoveset endlessMoveset,
            Predicate<PlayerPatch<?>> useExtendedCombo,
            Predicate<PlayerPatch<?>> useEndlessOnslaught
    ) {
        return WeaponCapability.builder()
                .category(category)
                .collider(TWINBLADE_COLLIDER)
                .swingSound(EpicFightSounds.WHOOSH_ROD)
                .hitSound(EpicFightSounds.BLADE_HIT)
                .canBePlacedOffhand(false)
                .reach(TwinbladeContent.TWINBLADE_REACH)
                // COMMON so max_strikes applies for every twinblade style.
                // Style-keyed attrs only land when getStyle() matches that key; sword uses common.
                .addStyleAttibutes(
                        Styles.COMMON,
                        EpicFightAttributes.MAX_STRIKES,
                        EpicFightAttributes.getMaxStrikesModifier(5)
                )
                // Replaces deprecated styleProvider: CUSTOM (priority 7) before DEFAULT (0).
                .addConditionals(TwinbladeStyleSelection.conditionals(useExtendedCombo, useEndlessOnslaught))
                .comboCounterHandler(TwinbladeEndlessCombo.HANDLER)
                .addMoveset(Styles.TWO_HAND, baseMoveset)
                .addMoveset(TwinbladeStyles.EXTENDED_COMBO, extendedMoveset)
                .addMoveset(TwinbladeStyles.ENDLESS_ONSLAUGHT, endlessMoveset);
    }
}