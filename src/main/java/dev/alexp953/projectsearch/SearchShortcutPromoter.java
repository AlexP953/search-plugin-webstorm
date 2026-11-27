package dev.alexp953.projectsearch;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPromoter;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.openapi.keymap.KeymapManager;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class SearchShortcutPromoter implements ActionPromoter {
    @Override
    public @NotNull List<AnAction> promote(@NotNull List<? extends AnAction> actions, @NotNull DataContext context) {
        if (actions.size() < 2 || actions.size() > 3) {
            return List.of();
        }

        OpenSearchAction search = null;
        boolean nativeFind = false;
        var manager = ActionManager.getInstance();
        for (var action : actions) {
            if (action instanceof OpenSearchAction openSearch) {
                search = openSearch;
            } else {
                String id = manager.getId(action);
                if (IdeActions.ACTION_FIND_IN_PATH.equals(id)) {
                    nativeFind = true;
                } else if (!"FindSelectionInPath".equals(id)) {
                    return List.of();
                }
            }
        }
        if (search != null && nativeFind && isDefaultKeymap()
                && CommonDataKeys.EDITOR.getData(context) != null) {
            return List.of(search);
        }
        return List.of();
    }

    private static boolean isDefaultKeymap() {
        return switch (KeymapManager.getInstance().getActiveKeymap().getName()) {
            case KeymapManager.DEFAULT_IDEA_KEYMAP, KeymapManager.X_WINDOW_KEYMAP, KeymapManager.GNOME_KEYMAP,
                 KeymapManager.KDE_KEYMAP, KeymapManager.MAC_OS_X_10_5_PLUS_KEYMAP -> true;
            default -> false;
        };
    }
}
