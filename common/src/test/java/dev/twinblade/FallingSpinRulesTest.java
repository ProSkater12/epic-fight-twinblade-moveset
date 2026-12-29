package dev.twinblade;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.twinblade.skill.FallingSpinRules;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FallingSpinRulesTest {
    @Test
    void slowFallingRefreshesEveryEighteenTicks() {
        int max = FallingSpinRules.MAX_DURATION_TICKS;
        assertFalse(FallingSpinRules.shouldRefreshSlowFalling(max, max));
        assertFalse(FallingSpinRules.shouldRefreshSlowFalling(max, max - 17));
        assertTrue(FallingSpinRules.shouldRefreshSlowFalling(max, max - 18));
        assertTrue(FallingSpinRules.shouldRefreshSlowFalling(max, max - 36));
        assertFalse(FallingSpinRules.shouldRefreshSlowFalling(max, 0));
    }

    @Test
    void skillParametersMatchRules() throws Exception {
        String path = "data/twinblade/skill_parameters/" + TwinbladeContent.FALLING_SPIN_SKILL_ID + ".json";
        try (var reader = new InputStreamReader(getClass().getClassLoader().getResourceAsStream(path),
                StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            assertEquals(FallingSpinRules.MAX_DURATION_TICKS, json.get("max_duration").getAsInt());
            assertEquals(5.0F, FallingSpinRules.COOLDOWN_SECONDS);
            assertEquals(FallingSpinRules.COOLDOWN_SECONDS, json.get("consumption").getAsFloat());
        }
    }

    @Test
    void landingOrAnyOtherEndOfTheFallEndsTheSkill() {
        assertFalse(FallingSpinRules.hasLanded(false, false, false, false, false, false));
        for (int i = 0; i < 6; i++) {
            boolean[] s = new boolean[6];
            s[i] = true;
            assertTrue(FallingSpinRules.hasLanded(s[0], s[1], s[2], s[3], s[4], s[5]));
        }
    }

    @Test
    void cooldownWaitsUntilTheSkillEnds() {
        assertEquals(0.0F, FallingSpinRules.cooldownRate(true, 1.0F));
        assertEquals(1.0F, FallingSpinRules.cooldownRate(false, 1.0F));
    }

    /** Mirrors Epic Fight's animator, which ticks once more after a stop and then hands over. */
    @Test
    void stoppingOnAnyTickOfTheBlendInCancelsTheSpin() {
        float tick = 0.05F;
        float total = FallingSpinRules.LINK_SECONDS;
        for (float elapsed = tick; elapsed <= total; elapsed += tick) {
            float afterStop = FallingSpinRules.linkTime(true, elapsed, elapsed + tick);
            assertTrue(FallingSpinRules.linkWasCancelled(true, Math.min(afterStop, total), total));
        }
        float elapsed = tick;
        while (elapsed <= total) {
            elapsed = FallingSpinRules.linkTime(false, elapsed, elapsed + tick);
        }
        assertFalse(FallingSpinRules.linkWasCancelled(true, total, total));
    }

    @Test
    void clipLoopsSeamlessly() throws Exception {
        String path = "assets/twinblade/animmodels/animations/twinblade.skill.falling_spin.json";
        try (var reader = new InputStreamReader(getClass().getClassLoader().getResourceAsStream(path),
                StandardCharsets.UTF_8)) {
            for (var joint : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("animation")) {
                var keys = joint.getAsJsonObject().getAsJsonArray("transform");
                JsonObject first = keys.get(0).getAsJsonObject();
                JsonObject last = keys.get(keys.size() - 1).getAsJsonObject();
                for (int i = 0; i < 3; i++) {
                    assertEquals(first.getAsJsonArray("loc").get(i).getAsFloat(),
                            last.getAsJsonArray("loc").get(i).getAsFloat(), 0.001F);
                }
                float dot = 0.0F;
                for (int i = 0; i < 4; i++) {
                    dot += first.getAsJsonArray("rot").get(i).getAsFloat()
                            * last.getAsJsonArray("rot").get(i).getAsFloat();
                }
                assertEquals(1.0F, Math.abs(dot), 0.001F);
            }
        }
    }

    @Test
    void oneHitWindowFitsInsideTheCycle() throws Exception {
        String path = "assets/twinblade/animmodels/animations/twinblade.skill.falling_spin.json";
        try (var reader = new InputStreamReader(getClass().getClassLoader().getResourceAsStream(path),
                StandardCharsets.UTF_8)) {
            var times = JsonParser.parseReader(reader).getAsJsonObject()
                    .getAsJsonArray("animation").get(0).getAsJsonObject().getAsJsonArray("time");
            assertEquals(FallingSpinRules.CYCLE_SECONDS, times.get(times.size() - 1).getAsFloat(), 0.001F);
        }
        // At least one 0.05 s tick outside the window on each side of the loop seam.
        assertTrue(FallingSpinRules.HIT_START >= 0.05F);
        assertTrue(FallingSpinRules.HIT_END - FallingSpinRules.HIT_START > 0.05F);
        assertTrue(FallingSpinRules.CYCLE_SECONDS - FallingSpinRules.HIT_END >= 0.05F);
        assertEquals(0.5F, FallingSpinRules.DAMAGE_MULTIPLIER);
    }
}
