package dev.alexp953.projectsearch;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.KeyboardShortcut;
import com.intellij.openapi.keymap.KeymapManager;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import javax.swing.KeyStroke;
import java.util.Arrays;
import java.util.List;

public final class SearchShortcutTest extends BasePlatformTestCase {
    private static final KeyboardShortcut SHORTCUT = new KeyboardShortcut(KeyStroke.getKeyStroke("control shift F"), null);

    public void testDefaultKeymapRegistersProjectSearchAlongsideNativeFind() {
        var manager = ActionManager.getInstance();
        assertNotNull(manager.getAction("ProjectSearch.Open"));
        assertNotNull(manager.getAction("FindInPath"));
        var keymap = KeymapManager.getInstance().getKeymap(KeymapManager.DEFAULT_IDEA_KEYMAP);
        assertNotNull(keymap);
        assertTrue(Arrays.asList(keymap.getShortcuts("ProjectSearch.Open")).contains(SHORTCUT));
        assertTrue(Arrays.asList(keymap.getShortcuts("FindInPath")).contains(SHORTCUT));
    }

    public void testCustomKeymapTakesPrecedenceOverAnInheritedShortcut() {
        var defaults = KeymapManager.getInstance().getKeymap(KeymapManager.DEFAULT_IDEA_KEYMAP);
        assertNotNull(defaults);
        var custom = defaults.deriveKeymap("Project Search test");
        assertFalse(OpenSearchAction.overridesInheritedShortcut(custom, SHORTCUT.getFirstKeyStroke()));

        custom.addShortcut("Find", SHORTCUT);
        assertTrue(OpenSearchAction.overridesInheritedShortcut(custom, SHORTCUT.getFirstKeyStroke()));
    }

    public void testRemovingNativeFindKeepsTheInheritedProjectSearchShortcut() {
        var defaults = KeymapManager.getInstance().getKeymap(KeymapManager.DEFAULT_IDEA_KEYMAP);
        assertNotNull(defaults);
        var custom = defaults.deriveKeymap("Project Search test");
        custom.removeShortcut("FindInPath", SHORTCUT);

        assertFalse(OpenSearchAction.overridesInheritedShortcut(custom, SHORTCUT.getFirstKeyStroke()));
    }

    public void testAddingAnotherProjectSearchShortcutDoesNotOverrideTheConflict() {
        var defaults = KeymapManager.getInstance().getKeymap(KeymapManager.DEFAULT_IDEA_KEYMAP);
        assertNotNull(defaults);
        var custom = defaults.deriveKeymap("Project Search test");
        var alternative = new KeyboardShortcut(KeyStroke.getKeyStroke("alt F"), null);
        custom.addShortcut("Find", SHORTCUT);
        custom.addShortcut("ProjectSearch.Open", alternative);

        assertTrue(OpenSearchAction.overridesInheritedShortcut(custom, SHORTCUT.getFirstKeyStroke()));
        assertFalse(OpenSearchAction.overridesInheritedShortcut(custom, alternative.getFirstKeyStroke()));
    }

    public void testMacDefaultKeepsControlForProjectSearchAndCommandForNativeFind() {
        var mac = KeymapManager.getInstance().getKeymap(KeymapManager.MAC_OS_X_10_5_PLUS_KEYMAP);
        assertNotNull(mac);
        var command = new KeyboardShortcut(KeyStroke.getKeyStroke("meta shift F"), null);
        assertEquals(List.of(SHORTCUT), Arrays.asList(mac.getShortcuts("ProjectSearch.Open")));
        assertTrue(Arrays.asList(mac.getShortcuts("FindInPath")).contains(command));
    }
}
