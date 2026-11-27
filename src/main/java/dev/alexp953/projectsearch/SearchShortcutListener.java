package dev.alexp953.projectsearch;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.Shortcut;
import com.intellij.openapi.actionSystem.ex.AnActionListener;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class SearchShortcutListener implements AnActionListener {
    @Override
    public void beforeShortcutTriggered(@NotNull Shortcut shortcut, @NotNull List<AnAction> actions,
                                        @NotNull DataContext dataContext) {
        // The dispatcher reports the complete shortcut before promotion and action updates.
        for (var action : actions) {
            if (action instanceof OpenSearchAction search) {
                search.shortcutTriggered(shortcut);
            }
        }
    }
}
