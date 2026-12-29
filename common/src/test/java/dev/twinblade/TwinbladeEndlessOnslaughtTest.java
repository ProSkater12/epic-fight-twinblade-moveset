package dev.twinblade;

import dev.twinblade.moveset.TwinbladeAnimations;
import dev.twinblade.moveset.TwinbladeEndlessCombo;
import dev.twinblade.moveset.TwinbladeMovesetDefinitions;
import dev.twinblade.weapon.TwinbladeStyleSelection;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.event.types.player.ModifyComboCounter.Causal;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.Style;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Endless Onslaught combo: 10 distinct ground hits (001–009 + repeat.006), with
 * the 5-hit cycle 006–009 + repeat.006 repeating without limit. Drives the
 * production combo counter handler the way Epic Fight's {@code ComboAttacks} does.
 */
class TwinbladeEndlessOnslaughtTest {
    private final Map<Field, Object> originalAccessors = new LinkedHashMap<>();

    @BeforeEach
    void installStubAccessors() throws ReflectiveOperationException {
        int id = 0;
        for (Field field : TwinbladeAnimations.class.getFields()) {
            if (field.getName().startsWith("AUTO_")) {
                originalAccessors.put(field, field.get(null));
                field.set(null, new StubAccessor<>(field.getName(), id++));
            }
        }
    }

    @AfterEach
    void restoreAccessors() throws ReflectiveOperationException {
        for (Map.Entry<Field, Object> entry : originalAccessors.entrySet()) {
            entry.getKey().set(null, entry.getValue());
        }
    }

    @Test
    void endlessMovesetHasTenGroundComboHits() {
        Style style = TwinbladeStyleSelection.resolveFromGates(false, true);
        assertEquals(10, TwinbladeMovesetDefinitions.groundComboHitCount(
                TwinbladeMovesetDefinitions.createForStyle(style, null)
        ));
    }

    @Test
    void endlessOnslaughtOffKeepsBaseAndExtendedLengths() {
        assertEquals(5, groundHits(false, false));
        assertEquals(11, groundHits(true, false));
    }

    @Test
    void endlessOnslaughtWinsOverExtendedCombo() {
        assertEquals(10, groundHits(true, true));
    }

    @Test
    void introPlaysOnceThenCycleRepeats() {
        List<String> expected = new ArrayList<>(List.of("AUTO_001", "AUTO_002", "AUTO_003", "AUTO_004", "AUTO_005"));
        for (int cycle = 0; cycle < 50; cycle++) {
            expected.addAll(List.of("AUTO_006", "AUTO_007", "AUTO_008", "AUTO_009", "AUTO_REPEAT_006"));
        }
        assertEquals(expected, play(combo(false, true), expected.size()));
    }

    @Test
    void baseAndExtendedStillWrapToFirstHit() {
        assertEquals("AUTO_001", play(combo(false, false), 6).get(5));
        assertEquals("AUTO_001", play(combo(true, false), 12).get(11));
    }

    @Test
    void timeoutAndInterruptionResetToFirstHit() {
        CapabilityItem weapon = new StubWeapon(combo(false, true));
        assertEquals(0, TwinbladeEndlessCombo.HANDLER.handleComboCounter(weapon, Causal.TIME_EXPIRED, null, null, 7));
        assertEquals(0, TwinbladeEndlessCombo.HANDLER.handleComboCounter(
                weapon, Causal.ANOTHER_ACTION_ANIMATION, null, new StubAccessor<>("OTHER", 99), 7));
    }

    /** Mirrors ComboAttacks: pick, advance with wrap-around, then run the handler on start. */
    private static List<String> play(List<AnimationAccessor<? extends AttackAnimation>> combo, int hits) {
        CapabilityItem weapon = new StubWeapon(combo);
        List<String> played = new ArrayList<>();
        int counter = 0;
        for (int i = 0; i < hits; i++) {
            AnimationAccessor<? extends AttackAnimation> next = combo.get(counter);
            played.add(next.toString());
            counter = (counter + 1) % (combo.size() - 2);
            counter = TwinbladeEndlessCombo.HANDLER.handleComboCounter(
                    weapon, Causal.ANOTHER_ACTION_ANIMATION, null, next, counter);
        }
        return played;
    }

    private static int groundHits(boolean extended, boolean endless) {
        return combo(extended, endless).size() - 2;
    }

    private static List<AnimationAccessor<? extends AttackAnimation>> combo(boolean extended, boolean endless) {
        Style style = TwinbladeStyleSelection.resolveFromGates(extended, endless);
        Moveset moveset = TwinbladeMovesetDefinitions.createForStyle(style, null)
                .build(ResourceLocation.fromNamespaceAndPath(TwinbladeContent.MOD_ID, "test"));
        List<AnimationAccessor<? extends AttackAnimation>> combo = new ArrayList<>(moveset.getComboAttackAnimations());
        // Epic Fight's own dash and air slash accessors are not registered in unit tests.
        combo.set(combo.size() - 2, new StubAccessor<>("DASH", 100));
        combo.set(combo.size() - 1, new StubAccessor<>("AIR", 101));
        return combo;
    }

    private record StubAccessor<A extends ComboAttackAnimation>(String name, int id) implements AnimationAccessor<A> {
        @Override
        public A get() {
            return null;
        }

        @Override
        public ResourceLocation registryName() {
            return ResourceLocation.fromNamespaceAndPath(TwinbladeContent.MOD_ID, name.toLowerCase());
        }

        @Override
        public boolean inRegistry() {
            return true;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static final class StubWeapon extends CapabilityItem {
        private final List<AnimationAccessor<? extends AttackAnimation>> combo;

        StubWeapon(List<AnimationAccessor<? extends AttackAnimation>> combo) {
            super(CapabilityItem.builder());
            this.combo = combo;
        }

        @Override
        public List<AnimationAccessor<? extends AttackAnimation>> getAutoAttackMotion(PlayerPatch<?> playerpatch) {
            return combo;
        }
    }
}
