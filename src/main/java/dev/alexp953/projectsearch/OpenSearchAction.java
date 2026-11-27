package dev.alexp953.projectsearch;

import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.KeyboardShortcut;
import com.intellij.openapi.keymap.Keymap;
import com.intellij.openapi.keymap.KeymapManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.wm.ToolWindowManager;
import org.jetbrains.annotations.NotNull;

import javax.swing.KeyStroke;
import java.awt.event.KeyEvent;

public final class OpenSearchAction extends DumbAwareAction {
    private static final String ID = "ProjectSearch.Open";

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent event) {
        event.getPresentation().setEnabled(event.getProject() != null && event.getData(CommonDataKeys.EDITOR) != null
                && !usesOverriddenShortcut(event));
    }

    private static boolean usesOverriddenShortcut(AnActionEvent event) {
        return ActionPlaces.KEYBOARD_SHORTCUT.equals(event.getPlace()) && event.getInputEvent() instanceof KeyEvent key
                && overridesInheritedShortcut(KeymapManager.getInstance().getActiveKeymap(), KeyStroke.getKeyStrokeForEvent(key));
    }

    static boolean overridesInheritedShortcut(Keymap keymap, KeyStroke stroke) {
        var defaults = keymap;
        while (defaults.canModify() && defaults.getParent() != null) {
            defaults = defaults.getParent();
        }
        if (defaults == keymap) {
            return false;
        }

        var shortcut = new KeyboardShortcut(stroke, null);
        var inherited = defaults.getActionIdList(shortcut);
        var active = keymap.getActionIdList(shortcut);
        // Only a new binding on this keystroke can displace the inherited plugin shortcut.
        return inherited.contains(ID) && active.contains(ID) && !inherited.containsAll(active);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        var project = event.getProject();
        if (project == null) {
            return;
        }
        var editor = event.getData(CommonDataKeys.EDITOR);
        String selection = editor == null ? null : editor.getSelectionModel().getSelectedText();
        var window = ToolWindowManager.getInstance(project).getToolWindow(SearchToolWindowFactory.ID);
        if (window == null) {
            return;
        }
        if (selection == null || selection.isEmpty()) {
            window.activate(null);
            return;
        }
        window.activate(() -> {
            if (window.isDisposed()) {
                return;
            }
            var content = window.getContentManager().getSelectedContent();
            if (content != null && content.getComponent() instanceof SearchPanel panel) {
                panel.searchFor(selection);
            }
        });
    }
}
