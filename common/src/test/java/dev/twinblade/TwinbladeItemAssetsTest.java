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

    private static void assertResource(String path) {
        URL url = TwinbladeItemAssetsTest.class.getClassLoader().getResource(path);
        assertNotNull(url, () -> "Missing classpath resource: " + path);
    }
}
