package dev.twinblade.weapon;

import yesman.epicfight.api.ex_cap.provider.CoreWeaponCapabilityProvider;
import yesman.epicfight.api.ex_cap.provider.ProviderConditional;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.Style;

import java.util.function.Predicate;

/**
 * Production style choice for twinblades: {@link Styles#TWO_HAND} by default,
 * {@link TwinbladeStyles#EXTENDED_COMBO} when the extended-combo predicate is true,
 * {@link TwinbladeStyles#ENDLESS_ONSLAUGHT} when the endless-onslaught predicate is true
 * (it takes precedence over extended combo).
 * Weapon registration and unit tests share these conditionals.
 */
public final class TwinbladeStyleSelection {
    private TwinbladeStyleSelection() {
    }

    public static ProviderConditional.Builder extendedComboConditional(
            Predicate<PlayerPatch<?>> useExtendedCombo
    ) {
        return ProviderConditional.createCustom(
                TwinbladeStyles.EXTENDED_COMBO,
                patch -> extendedComboActive(patch, useExtendedCombo),
                false
        );
    }

    /**
     * Production conditionals. Both CUSTOM conditionals share a priority, so the
     * extended-combo gate yields to endless onslaught explicitly.
     */
    public static ProviderConditional.Builder[] conditionals(
            Predicate<PlayerPatch<?>> useExtendedCombo,
            Predicate<PlayerPatch<?>> useEndlessOnslaught
    ) {
        return gatedConditionals(
                patch -> extendedComboActive(patch, useExtendedCombo),
                patch -> extendedComboActive(patch, useEndlessOnslaught)
        );
    }

    private static ProviderConditional.Builder[] gatedConditionals(
            Predicate<LivingEntityPatch<?>> extended,
            Predicate<LivingEntityPatch<?>> endless
    ) {
        return new ProviderConditional.Builder[] {
                ProviderConditional.createCustom(TwinbladeStyles.ENDLESS_ONSLAUGHT, endless, false),
                ProviderConditional.createCustom(
                        TwinbladeStyles.EXTENDED_COMBO,
                        patch -> !endless.test(patch) && extended.test(patch),
                        false
                ),
                twoHandDefaultConditional()
        };
    }

    public static ProviderConditional.Builder twoHandDefaultConditional() {
        return ProviderConditional.createDefault(Styles.TWO_HAND, false);
    }

    /**
     * Same conditionals and priority Epic Fight uses at runtime.
     * A {@code null} patch cannot satisfy the player gate, so the result is {@link Styles#TWO_HAND}.
     */
    public static Style resolve(
            LivingEntityPatch<?> patch,
            Predicate<PlayerPatch<?>> useExtendedCombo
    ) {
        CoreWeaponCapabilityProvider provider = new CoreWeaponCapabilityProvider();
        provider.addConditional(
                extendedComboConditional(useExtendedCombo).build(),
                twoHandDefaultConditional().build()
        );
        return provider.getStyle(patch);
    }

    /**
     * Style chosen when the extended-combo gate has already been evaluated.
     * Uses the same CUSTOM-then-DEFAULT conditionals as {@link #resolve}.
     * Does not inspect skill slots.
     */
    public static Style resolveFromGate(boolean extendedComboEnabled) {
        CoreWeaponCapabilityProvider provider = new CoreWeaponCapabilityProvider();
        provider.addConditional(
                ProviderConditional.createCustom(
                        TwinbladeStyles.EXTENDED_COMBO,
                        patch -> extendedComboEnabled,
                        false
                ).build(),
                twoHandDefaultConditional().build()
        );
        return provider.getStyle(null);
    }

    /** Style chosen when both gates have already been evaluated. */
    public static Style resolveFromGates(boolean extendedComboEnabled, boolean endlessOnslaughtEnabled) {
        CoreWeaponCapabilityProvider provider = new CoreWeaponCapabilityProvider();
        for (ProviderConditional.Builder conditional : gatedConditionals(
                patch -> extendedComboEnabled,
                patch -> endlessOnslaughtEnabled
        )) {
            provider.addConditional(conditional.build());
        }
        return provider.getStyle(null);
    }

    private static boolean extendedComboActive(
            LivingEntityPatch<?> patch,
            Predicate<PlayerPatch<?>> useExtendedCombo
    ) {
        return patch instanceof PlayerPatch<?> player && useExtendedCombo.test(player);
    }
}