import com.intellij.diagnostic.LoadingState;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.openapi.actionSystem.KeyboardShortcut;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.keymap.ex.KeymapManagerEx;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.util.ui.UIUtil;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import javax.swing.RootPaneContainer;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.EventQueue;
import java.awt.KeyboardFocusManager;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class ShortcutUiTest {
    private static final String FIND_IN_FILES = "Find in Files";

    public static void premain(String fixturePath) {
        var worker = new Thread(() -> run(Path.of(fixturePath)), "Project Search shortcut UI test");
        worker.setDaemon(true);
        worker.start();
    }

    private static void run(Path fixture) {
        Path report = fixture.resolveSibling("report");
        try {
            try (var output = new PrintWriter(Files.newBufferedWriter(report))) {
                try {
                    verify(fixture, output);
                    output.println("PASS");
                } catch (Throwable failure) {
                    failure.printStackTrace(output);
                }
            }
            Files.move(report, fixture.resolveSibling("result"), StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception failure) {
            failure.printStackTrace();
        }
    }

    private static void verify(Path fixture, PrintWriter output) throws Exception {
        await("IDE components", Duration.ofSeconds(45), LoadingState.COMPONENTS_LOADED::isOccurred);
        await("fixture to open (check for a licensing prompt)", Duration.ofSeconds(35), () -> onEdt(() -> {
            trustFixture();
            var project = fixtureProject(fixture);
            return project != null && project.isInitialized();
        }));
        var project = onEdt(() -> fixtureProject(fixture));
        await("fixture indexing", Duration.ofSeconds(25), () -> !DumbService.isDumb(project));
        var robot = new Robot();
        robot.setAutoDelay(50);

        var file = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(fixture.resolve("one/search.txt"));
        require(file != null, "The fixture file could not be loaded");
        var editors = FileEditorManager.getInstance(project);
        onEdt(() -> {
            editors.requestOpenFile(file);
            return null;
        });
        await("fixture editor", Duration.ofSeconds(15), () -> onEdt(() -> editors.getSelectedTextEditor() != null));
        var editor = onEdt(editors::getSelectedTextEditor);
        var panel = onEdt(() -> ToolWindowManager.getInstance(project).getToolWindow("Project Search"));
        require(panel != null, "Project Search tool window is missing");
        await("editor focus", Duration.ofSeconds(12), () -> onEdt(() -> {
            editor.getContentComponent().requestFocusInWindow();
            return focusOwner() == editor.getContentComponent();
        }));
        require(!onEdt(panel::isVisible), "Project Search should start closed");

        chord(robot, KeyEvent.VK_CONTROL, KeyEvent.VK_SHIFT, KeyEvent.VK_F);
        await("empty query with focus", Duration.ofSeconds(8), () -> onEdt(() -> queryHasFocus(panel, "")));
        require(onEdt(() -> hasVisibleLabel(panel.getComponent(), "Enter text to search the project.")),
                "The empty shortcut should leave the search idle");
        output.println("Without a selection, Ctrl+Shift+F focuses the empty Project Search field.");

        onEdt(() -> {
            panel.hide(null);
            int offset = editor.getDocument().getText().indexOf("a.b");
            editor.getSelectionModel().setSelection(offset, offset + 3);
            editor.getContentComponent().requestFocusInWindow();
            return null;
        });
        await("editor focus with selection", Duration.ofSeconds(8),
                () -> onEdt(() -> focusOwner() == editor.getContentComponent()));
        chord(robot, KeyEvent.VK_CONTROL, KeyEvent.VK_SHIFT, KeyEvent.VK_F);
        await("selected query and immediate results", Duration.ofSeconds(12), () -> onEdt(() ->
                queryHasFocus(panel, "a.b") && hasVisibleLabel(panel.getComponent(), "3 matches in 2 files")));
        output.println("With a selection, Ctrl+Shift+F searches a.b and reports 3 matches in 2 files.");

        onEdt(() -> {
            panel.hide(null);
            editor.getSelectionModel().removeSelection();
            editor.getContentComponent().requestFocusInWindow();
            var keymaps = KeymapManagerEx.getInstanceEx();
            var custom = keymaps.getActiveKeymap().deriveKeymap("Find in Files chord test");
            var first = KeyStroke.getKeyStroke("control shift F");
            custom.removeShortcut(IdeActions.ACTION_FIND_IN_PATH, new KeyboardShortcut(first, null));
            custom.addShortcut(IdeActions.ACTION_FIND_IN_PATH, new KeyboardShortcut(first, KeyStroke.getKeyStroke("F")));
            keymaps.setActiveKeymap(custom);
            return null;
        });
        await("editor focus with custom keymap", Duration.ofSeconds(8),
                () -> onEdt(() -> focusOwner() == editor.getContentComponent()));
        chord(robot, KeyEvent.VK_CONTROL, KeyEvent.VK_SHIFT, KeyEvent.VK_F);
        require(onEdt(() -> !panel.isVisible() && !nativeFindIsVisible()),
                "The first keystroke should wait for the native shortcut to finish");
        chord(robot, KeyEvent.VK_F);
        await("native Find in Files dialog", Duration.ofSeconds(8), () -> onEdt(ShortcutUiTest::nativeFindIsVisible));
        output.println("Ctrl+Shift+F, F opens native Find in Files after the second stroke.");
    }

    private static Project fixtureProject(Path fixture) {
        return Arrays.stream(ProjectManager.getInstance().getOpenProjects())
                .filter(project -> fixture.toString().equals(project.getBasePath()))
                .findFirst().orElse(null);
    }

    private static void trustFixture() {
        for (var root : visibleRoots()) {
            for (var button : UIUtil.findComponentsOfType(root, JButton.class)) {
                if (button.isShowing() && "Trust Project".equals(button.getText())) {
                    button.doClick();
                }
            }
        }
    }

    private static Component focusOwner() {
        return KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    }

    private static boolean queryHasFocus(ToolWindow panel, String expected) {
        if (!panel.isVisible()) {
            return false;
        }
        var content = panel.getContentManager().getSelectedContent();
        return content != null && focusOwner() == content.getPreferredFocusableComponent()
                && focusOwner() instanceof JTextComponent query && expected.equals(query.getText());
    }

    private static boolean nativeFindIsVisible() {
        return visibleRoots().stream().anyMatch(root -> hasVisibleLabel(root, FIND_IN_FILES));
    }

    private static List<JComponent> visibleRoots() {
        return Arrays.stream(Window.getWindows())
                .filter(Window::isShowing)
                .filter(RootPaneContainer.class::isInstance)
                .<JComponent>map(window -> ((RootPaneContainer) window).getRootPane())
                .toList();
    }

    private static boolean hasVisibleLabel(JComponent container, String text) {
        return UIUtil.findComponentsOfType(container, JLabel.class).stream()
                .anyMatch(label -> label.isShowing() && text.equals(label.getText()));
    }

    private static void chord(Robot robot, int... keys) {
        for (int key : keys) {
            robot.keyPress(key);
        }
        for (int i = keys.length - 1; i >= 0; i--) {
            robot.keyRelease(keys[i]);
        }
        robot.waitForIdle();
    }

    private static void await(String condition, Duration timeout, Callable<Boolean> ready) throws Exception {
        long deadline = System.nanoTime() + timeout.toNanos();
        do {
            if (ready.call()) {
                return;
            }
            Thread.sleep(100);
        } while (System.nanoTime() < deadline);
        throw new AssertionError("Timed out waiting for " + condition);
    }

    private static <T> T onEdt(Callable<T> work) throws Exception {
        var task = new FutureTask<>(work);
        EventQueue.invokeLater(task);
        try {
            return task.get(15, TimeUnit.SECONDS);
        } catch (TimeoutException failure) {
            Thread.getAllStackTraces().forEach((thread, stack) -> {
                if (thread.getName().startsWith("AWT-EventQueue")) {
                    var details = new IllegalStateException("Event thread while the test waited");
                    details.setStackTrace(stack);
                    failure.addSuppressed(details);
                }
            });
            throw failure;
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
