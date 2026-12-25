package dev.twinblade;

import dev.twinblade.moveset.TwinbladeMovesetDefinitions;
import dev.twinblade.weapon.TwinbladeStyleSelection;
import org.junit.jupiter.api.Test;
import yesman.epicfight.world.capabilities.item.Style;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ground combo length through the same style selection and moveset builders
 * production uses. Base combo is 5 ground hits; extended combo is 11.
 *
 * Covers: ProviderConditional style choice from a gate result, style-to-moveset
 * mapping, and ground-hit count after dropping dash and air-slash slots.
 * Does not cover: SkillContainer equipped+enabled checks in TwinbladeWeaponPresets
 * ({@code isExtendedComboEnabled}).
 */
class TwinbladeComboLengthTest {
    @Test
    void passiveOffHasFiveGroundComboHits() {
        assertEquals(5, groundHits(false));
    }

    @Test
    void extendedComboOnHasElevenGroundComboHits() {
        assertEquals(11, groundHits(true));
    }

    private static int groundHits(boolean extendedComboEnabled) {
        Style style = TwinbladeStyleSelection.resolveFromGate(extendedComboEnabled);
        return TwinbladeMovesetDefinitions.groundComboHitCount(
                TwinbladeMovesetDefinitions.createForStyle(style, null)
        );
    }
}