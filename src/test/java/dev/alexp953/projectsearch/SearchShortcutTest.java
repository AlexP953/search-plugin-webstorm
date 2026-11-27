package dev.alexp953.projectsearch;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUiKind;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.KeyboardShortcut;
import com.intellij.openapi.actionSystem.UpdateSession;
import com.intellij.openapi.actionSystem.ex.AnActionListener;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.keymap.KeymapManager;
import com.intellij.openapi.keymap.ex.KeymapManagerEx;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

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

    public void testNativeFindChordTakesPrecedenceOverTheInheritedFirstStroke() {
        var defaults = KeymapManager.getInstance().getKeymap(KeymapManager.DEFAULT_IDEA_KEYMAP);
        assertNotNull(defaults);
        var custom = defaults.deriveKeymap("Native Find chord test");
        var firstStroke = SHORTCUT.getFirstKeyStroke();
        custom.removeShortcut("FindInPath", SHORTCUT);
        custom.addShortcut("FindInPath", new KeyboardShortcut(firstStroke, KeyStroke.getKeyStroke("F")));

        assertTrue(OpenSearchAction.overridesInheritedShortcut(custom, firstStroke));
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

    public void testFinishingATwoStrokeShortcutKeepsProjectSearchEnabled() {
        var manager = KeymapManagerEx.getInstanceEx();
        var originalMap = manager.getActiveKeymap();
        var defaults = manager.getKeymap(KeymapManager.DEFAULT_IDEA_KEYMAP);
        assertNotNull(defaults);
        var custom = defaults.deriveKeymap("Two-stroke Project Search test");
        custom.addShortcut("Find", SHORTCUT);
        var key = SHORTCUT.getFirstKeyStroke();
        var twoStroke = new KeyboardShortcut(KeyStroke.getKeyStroke("control F12"), key);
        custom.addShortcut("ProjectSearch.Open", twoStroke);

        myFixture.configureByText("example.txt", "example");
        var editor = myFixture.getEditor();
        var context = SimpleDataContext.builder()
                .add(CommonDataKeys.PROJECT, getProject())
                .add(CommonDataKeys.EDITOR, editor)
                .build();
        var action = ActionManager.getInstance().getAction("ProjectSearch.Open");
        var input = new KeyEvent(editor.getContentComponent(), KeyEvent.KEY_PRESSED, 0,
                key.getModifiers() | InputEvent.BUTTON1_DOWN_MASK, key.getKeyCode(), KeyEvent.CHAR_UNDEFINED);
        var listener = ApplicationManager.getApplication().getMessageBus().syncPublisher(AnActionListener.TOPIC);
        manager.setActiveKeymap(custom);
        try {
            listener.beforeShortcutTriggered(SHORTCUT, List.of(action), context);
            var singleStroke = AnActionEvent.createEvent(action, context, null, ActionPlaces.KEYBOARD_SHORTCUT,
                    ActionUiKind.NONE, input);
            singleStroke.setUpdateSession(new UpdateSession() {
                @Override
                public <T> T compute(Object key, String name, ActionUpdateThread thread, Supplier<? extends T> supplier) {
                    assertEquals(ActionUpdateThread.EDT, thread);
                    return supplier.get();
                }
            });
            action.update(singleStroke);
            assertFalse(singleStroke.getPresentation().isEnabled());

            listener.beforeShortcutTriggered(twoStroke, List.of(action), context);
            var secondStroke = AnActionEvent.createEvent(action, context, null, ActionPlaces.KEYBOARD_SHORTCUT,
                    ActionUiKind.NONE, input);
            action.update(secondStroke);
            assertTrue(secondStroke.getPresentation().isEnabled());
        } finally {
            manager.setActiveKeymap(originalMap);
        }
    }

    public void testMacDefaultRegistersCommandForProjectSearchAlongsideNativeFind() {
        var mac = KeymapManager.getInstance().getKeymap(KeymapManager.MAC_OS_X_10_5_PLUS_KEYMAP);
        assertNotNull(mac);
        var command = new KeyboardShortcut(KeyStroke.getKeyStroke("meta shift F"), null);
        assertEquals(List.of(command), Arrays.asList(mac.getShortcuts("ProjectSearch.Open")));
        assertTrue(Arrays.asList(mac.getShortcuts("FindInPath")).contains(command));
    }

    public void testCommandShortcutPromotesProjectSearchInTheMacEditor() {
        var keymaps = KeymapManagerEx.getInstanceEx();
        var originalMap = keymaps.getActiveKeymap();
        var mac = keymaps.getKeymap(KeymapManager.MAC_OS_X_10_5_PLUS_KEYMAP);
        assertNotNull(mac);
        var actions = ActionManager.getInstance();
        var search = actions.getAction("ProjectSearch.Open");
        var command = new KeyboardShortcut(KeyStroke.getKeyStroke("meta shift F"), null);
        var candidates = mac.getActionIdList(command).stream().map(actions::getAction).toList();
        myFixture.configureByText("example.txt", "example");
        var context = SimpleDataContext.builder().add(CommonDataKeys.EDITOR, myFixture.getEditor()).build();
        var listener = ApplicationManager.getApplication().getMessageBus().syncPublisher(AnActionListener.TOPIC);
        keymaps.setActiveKeymap(mac);
        try {
            listener.beforeShortcutTriggered(command, candidates, context);
            assertEquals(List.of(search), new SearchShortcutPromoter().promote(candidates, context));
        } finally {
            keymaps.setActiveKeymap(originalMap);
        }
    }
}
