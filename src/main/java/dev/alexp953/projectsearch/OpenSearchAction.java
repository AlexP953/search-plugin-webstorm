package dev.alexp953.projectsearch;

import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.KeyboardShortcut;
import com.intellij.openapi.actionSystem.Shortcut;
import com.intellij.openapi.keymap.Keymap;
import com.intellij.openapi.keymap.KeymapManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.wm.ToolWindowManager;
import org.jetbrains.annotations.NotNull;

import javax.swing.KeyStroke;
import java.awt.event.KeyEvent;
import java.util.List;

public final class OpenSearchAction extends DumbAwareAction {
    private static final String ID = "ProjectSearch.Open";

    // The listener records the full shortcut before the dispatcher updates or promotes this action.
    private volatile Shortcut dispatchedShortcut;

    void shortcutTriggered(Shortcut shortcut) {
        dispatchedShortcut = shortcut;
    }

    boolean isDefaultShortcutDispatch() {
        var shortcut = dispatchedShortcut;
        return shortcut != null && List.of(defaultsFor(KeymapManager.getInstance().getActiveKeymap())
                .getShortcuts(ID)).contains(shortcut);
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent event) {
        event.getPresentation().setEnabled(event.getProject() != null && event.getData(CommonDataKeys.EDITOR) != null
                && !usesOverriddenShortcut(event));
    }

    private boolean usesOverriddenShortcut(AnActionEvent event) {
        if (!ActionPlaces.KEYBOARD_SHORTCUT.equals(event.getPlace()) || !(event.getInputEvent() instanceof KeyEvent)
                || !(dispatchedShortcut instanceof KeyboardShortcut shortcut) || shortcut.getSecondKeyStroke() != null) {
            return false;
        }
        return event.getUpdateSession().compute(this, "project search shortcut", ActionUpdateThread.EDT, () ->
                overridesInheritedShortcut(KeymapManager.getInstance().getActiveKeymap(), shortcut.getFirstKeyStroke()));
    }

    static boolean overridesInheritedShortcut(Keymap keymap, KeyStroke stroke) {
        var defaults = defaultsFor(keymap);
        if (defaults == keymap) {
            return false;
        }

        var shortcut = new KeyboardShortcut(stroke, null);
        if (!List.of(defaults.getShortcuts(ID)).contains(shortcut) || !List.of(keymap.getShortcuts(ID)).contains(shortcut)) {
            return false;
        }

        var inherited = defaults.getConflicts(ID, shortcut);
        return keymap.getConflicts(ID, shortcut).entrySet().stream()
                .anyMatch(binding -> !inherited.getOrDefault(binding.getKey(), List.of()).containsAll(binding.getValue()));
    }

    private static Keymap defaultsFor(Keymap keymap) {
        while (keymap.canModify() && keymap.getParent() != null) {
            keymap = keymap.getParent();
        }
        return keymap;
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
