package dev.twinblade.skill;

/** Timing, cooldown and damage of the Falling Spin skill. */
public final class FallingSpinRules {
    public static final int MAX_DURATION_TICKS = 200;
    public static final int SLOW_FALLING_TICKS = 20;
    public static final int SLOW_FALLING_REFRESH_TICKS = 18;
    /** Cooldown after the skill ends. Epic Fight stores it as the skill's consumption. */
    public static final float COOLDOWN_SECONDS = 5.0F;

    /** One full revolution of the blades: 30 frames at 60 fps. */
    public static final float CYCLE_SECONDS = 0.5F;
    /** The single hit window of each cycle, kept clear of the loop seam. */
    public static final float HIT_START = 0.15F;
    public static final float HIT_END = 0.35F;
    public static final float DAMAGE_MULTIPLIER = 0.5F;

    /** Between two 0.05 s ticks, so a running blend-in never sits exactly on its end. */
    public static final float LINK_SECONDS = 0.125F;

    private FallingSpinRules() {
    }

    /**
     * Whether the player has landed or otherwise stopped falling. Fall distance is
     * left out on purpose: Slow Falling resets it to zero every tick.
     */
    public static boolean hasLanded(boolean onGround, boolean inFluid, boolean climbing,
                                    boolean riding, boolean gliding, boolean flying) {
        return onGround || inFluid || climbing || riding || gliding || flying;
    }

    /** Cooldown refills only while the skill is inactive, so it starts when the skill ends. */
    public static float cooldownRate(boolean active, float normalRate) {
        return active ? 0.0F : normalRate;
    }

    /**
     * Epic Fight keeps advancing an animation after stopping it. Holding a stopped
     * blend-in in place keeps it short of its end, which marks it as cancelled.
     */
    public static float linkTime(boolean stopped, float previous, float next) {
        return stopped ? previous : next;
    }

    /** True when the blend-in that just handed over was stopped before finishing. */
    public static boolean linkWasCancelled(boolean linkEnded, float elapsed, float total) {
        return linkEnded && elapsed < total;
    }

    public static boolean shouldRefreshSlowFalling(int maxDuration, int remaining) {
        int elapsed = maxDuration - remaining;
        return remaining > 0 && elapsed > 0 && elapsed % SLOW_FALLING_REFRESH_TICKS == 0;
    }
}
