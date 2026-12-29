package dev.twinblade;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.net.URL;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Classpath contract for every twinblade tier: item model + world texture + GUI texture.
 * Uses {@link TwinbladeContent#TWINBLADE_ITEMS} as the single id list so renames/deletes fail CI.
 */
class TwinbladeItemAssetsTest {
    private static final String ASSETS = "assets/" + TwinbladeContent.MOD_ID + "/";

    static Stream<String> twinbladeIds() {
        return Arrays.stream(TwinbladeContent.TWINBLADE_ITEMS).map(TwinbladeContent.Weapon::id);
    }

    @Test
    void allSixTiersAreDefined() {
        assertEquals(
                Arrays.asList(
                        "wooden-twinblades",
                        "stone-twinblades",
                        "gold-twinblades",
                        "iron-twinblades",
                        "diamond-twinblades",
                        "netherite-twinblades"
                ),
                Arrays.stream(TwinbladeContent.TWINBLADE_ITEMS).map(TwinbladeContent.Weapon::id).toList()
        );
    }

    @ParameterizedTest(name = "model {0}")
    @MethodSource("twinbladeIds")
    void itemModelExists(String id) {
        assertResource(ASSETS + "models/item/" + id + ".json");
    }

    @ParameterizedTest(name = "texture {0}")
    @MethodSource("twinbladeIds")
    void itemTextureExists(String id) {
        // models reference twinblade:item/<id> → textures/item/<id>.png
        assertResource(ASSETS + "textures/item/" + id + ".png");
    }

    @ParameterizedTest(name = "gui texture {0}")
    @MethodSource("twinbladeIds")
    void guiTextureExists(String id) {
        // separate_transforms gui/fixed/ground use twinblade:item/<id>-gui
        assertResource(ASSETS + "textures/item/" + id + "-gui.png");
    }

    @Test
    void endlessOnslaughtSkillBookAssetsExist() {
        String id = TwinbladeContent.ENDLESS_ONSLAUGHT_SKILLBOOK_ID;
        assertResource(ASSETS + "models/item/" + id + ".json");
        assertResource(ASSETS + "textures/item/" + id + ".png");
    }

    @Test
    void endlessOnslaughtSkillIconExists() {
        assertResource(ASSETS + "textures/gui/skills/passive/" + TwinbladeContent.ENDLESS_ONSLAUGHT_SKILL_ID + ".png");
    }

    @Test
    void repeat006AnimationExists() {
        assertResource(ASSETS + "animmodels/animations/twinblade.auto.repeat.006.json");
    }

    @Test
    void fallingSpinSkillBookAssetsExist() {
        String id = TwinbladeContent.FALLING_SPIN_SKILLBOOK_ID;
        assertResource(ASSETS + "models/item/" + id + ".json");
        assertResource(ASSETS + "textures/item/" + id + ".png");
    }

    @Test
    void fallingSpinSkillIconExists() {
        assertResource(ASSETS + "textures/gui/skills/mover/" + TwinbladeContent.FALLING_SPIN_SKILL_ID + ".png");
    }

    @Test
    void fallingSpinAnimationAndParametersExist() {
        assertResource(ASSETS + "animmodels/animations/twinblade.skill.falling_spin.json");
        assertResource("data/" + TwinbladeContent.MOD_ID + "/skill_parameters/"
                + TwinbladeContent.FALLING_SPIN_SKILL_ID + ".json");
    }

    private static void assertResource(String path) {
        URL url = TwinbladeItemAssetsTest.class.getClassLoader().getResource(path);
        assertNotNull(url, () -> "Missing classpath resource: " + path);
    }
}
