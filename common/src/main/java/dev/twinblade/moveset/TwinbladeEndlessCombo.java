package dev.twinblade.moveset;

import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.types.player.ModifyComboCounter;
import yesman.epicfight.api.event.types.player.ModifyComboCounter.ComboCounterHandler;

import java.util.List;

/**
 * Endless loop for {@link TwinbladeMovesetDefinitions#createEndless}.
 *
 * Epic Fight's {@code ComboAttacks} advances the counter with
 * {@code (counter + 1) % groundHits} and then starts the animation, which calls the
 * weapon's {@link ComboCounterHandler}. When {@code auto.repeat.006} starts, the
 * counter has just wrapped to 0 and is moved to auto.006 instead. Timeouts, dash,
 * air slash and other actions keep Epic Fight's default reset.
 */
public final class TwinbladeEndlessCombo {
    /** Index of auto.006 in the endless moveset. */
    public static final int LOOP_START = 5;

    public static final ComboCounterHandler HANDLER = (capability, causal, player, nextAnimation, counter) -> {
        int result = ComboCounterHandler.DEFAULT_COMBO_HANDLER
                .handleComboCounter(capability, causal, player, nextAnimation, counter);
        if (causal != ModifyComboCounter.Causal.ANOTHER_ACTION_ANIMATION
                || nextAnimation == null
                || !nextAnimation.equals(TwinbladeAnimations.AUTO_REPEAT_006)) {
            return result;
        }
        List<AnimationAccessor<? extends AttackAnimation>> combo = capability.getAutoAttackMotion(player);
        if (combo == null || combo.size() < 3) {
            return result;
        }
        int lastGroundHit = combo.size() - 3;
        return lastGroundHit > LOOP_START && nextAnimation.equals(combo.get(lastGroundHit))
                ? LOOP_START
                : result;
    };

    private TwinbladeEndlessCombo() {
    }
}
