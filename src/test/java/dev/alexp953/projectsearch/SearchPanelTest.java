package dev.alexp953.projectsearch;

import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.util.Disposer;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.PsiTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBTextField;
import com.intellij.ui.treeStructure.Tree;
import com.intellij.util.ui.UIUtil;

import javax.swing.KeyStroke;
import javax.swing.tree.DefaultMutableTreeNode;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class SearchPanelTest extends BasePlatformTestCase {
    private SearchPanel panel;
    private JBTextField query;
    private JBLabel status;
    private Tree results;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        usePanel(new SearchPanel(getProject()));
    }

    private void usePanel(SearchPanel searchPanel) {
        panel = searchPanel;
        Disposer.register(getTestRootDisposable(), panel);
        query = UIUtil.findComponentOfType(panel, JBTextField.class);
        status = UIUtil.findComponentsOfType(panel, JBLabel.class).stream()
                .filter(label -> label.getLabelFor() == null)
                .findFirst().orElseThrow();
        results = UIUtil.findComponentOfType(panel, Tree.class);
        assertNotNull(query);
        assertNotNull(status);
        assertNotNull(results);
    }

    public void testSearchesClosedFilesAndGroupsLiteralMatchesByRelativePath() {
        var first = myFixture.addFileToProject("one/search.txt", "start\nA.B first\naxb\na.b last\n");
        myFixture.addFileToProject("two/search.txt", "a.b other\n");
        var excluded = myFixture.addFileToProject("excluded/search.txt", "A.B excluded\n");
        PsiTestUtil.addExcludedRoot(myFixture.getModule(), excluded.getVirtualFile().getParent());
        assertFalse(FileEditorManager.getInstance(getProject()).isFileOpen(first.getVirtualFile()));

        submit("a.b");
        awaitStatus("3 matches in 2 files");

        assertEquals(2, root().getChildCount());
        var firstGroup = (DefaultMutableTreeNode) root().getChildAt(0);
        assertEquals("one/search.txt", firstGroup.toString());
        assertEquals("two/search.txt", root().getChildAt(1).toString());
        assertEquals(2, firstGroup.getChildCount());
        assertEquals("2: A.B first", firstGroup.getChildAt(0).toString());
        assertEquals("4: a.b last", firstGroup.getChildAt(1).toString());
    }

    public void testShortcutSubmitsLiteralSelectionAndReplacesThePreviousQuery() {
        myFixture.addFileToProject("first.txt", "A.B first\naxb\na.b again\nnext line\n");
        myFixture.addFileToProject("second.txt", "a.b other\n");

        panel.searchFor("a.b");
        assertEquals("a.b", query.getText());
        awaitStatus("3 matches in 2 files");
        assertEquals(2, root().getChildCount());

        String selection = "a.b again\nnext line";
        panel.searchFor(selection);
        assertEquals(selection, query.getText());
        awaitStatus("1 match in 1 file");
        assertEquals(1, root().getChildCount());
        assertEquals("first.txt", root().getChildAt(0).toString());
    }

    public void testDelayedCompletionsCannotReplaceOrAnnounceResultsAfterNewSubmitOrClear() {
        var completions = new ConcurrentLinkedQueue<Runnable>();
        var announcements = new ArrayList<String>();
        usePanel(new SearchPanel(getProject(), (completion, modality) -> completions.add(completion),
                (owner, message) -> announcements.add(message)));
        myFixture.addFileToProject("one.txt", "first");
        myFixture.addFileToProject("two.txt", "second");

        submit("first");
        Runnable oldResult = nextCompletion(completions);
        submit("second");
        nextCompletion(completions).run();
        oldResult.run();
        assertEquals("two.txt", root().getChildAt(0).toString());
        assertEquals(List.of("1 match in 1 file"), announcements);

        submit("first");
        Runnable clearedResult = nextCompletion(completions);
        submit("");
        clearedResult.run();
        assertEquals("Enter text to search the project.", status.getText());
        assertEquals(0, root().getChildCount());
        assertEquals(List.of("1 match in 1 file"), announcements);

        submit("absent");
        nextCompletion(completions).run();
        assertEquals("No matches.", status.getText());
        assertEquals(0, root().getChildCount());
        assertEquals(List.of("1 match in 1 file", "No matches."), announcements);
    }

    public void testQueryKeepsItsVisibleLabelWhileTyping() {
        query.setText("a.b");
        var label = UIUtil.findComponentsOfType(panel, JBLabel.class).stream()
                .filter(candidate -> candidate.getLabelFor() == query)
                .findFirst().orElseThrow();
        assertTrue(label.isVisible());
        assertEquals("Search project files", label.getText());
    }

    public void testAnnouncesWhenAMatchCanNoLongerBeOpened() throws Exception {
        var completions = new ConcurrentLinkedQueue<Runnable>();
        var announcements = new ArrayList<String>();
        usePanel(new SearchPanel(getProject(), (completion, modality) -> completions.add(completion),
                (owner, message) -> announcements.add(message)));
        var file = myFixture.addFileToProject("deleted.txt", "needle").getVirtualFile();
        submit("needle");
        nextCompletion(completions).run();
        WriteAction.run(() -> file.delete(this));

        activateResultWithEnter(1);

        String message = "Match unavailable. Search again to refresh results.";
        assertEquals(message, status.getText());
        assertEquals(List.of("1 match in 1 file", message), announcements);
    }

    public void testCapsCommonQueriesAndMarksResultsPartial() {
        for (int i = 0; i < 4; i++) {
            myFixture.addFileToProject("many-" + i + ".txt", "needle\n".repeat(500));
        }

        submit("needle");
        awaitStatus("Partial results · 1000 matches shown.");

        int visibleMatches = 0;
        for (int file = 0; file < root().getChildCount(); file++) {
            visibleMatches += root().getChildAt(file).getChildCount();
        }
        assertEquals(1000, visibleMatches);
    }

    public void testExactlyAtTheLimitIsNotPartial() {
        myFixture.addFileToProject("exact.txt", "needle\n".repeat(1000));

        submit("needle");
        awaitStatus("1000 matches in 1 file");
        assertEquals(1000, root().getChildAt(0).getChildCount());
    }

    public void testOpensClosedFileAndMovesCaretToEachActivatedResult() {
        var file = myFixture.addFileToProject("closed.txt", "intro\nfirst needle\nblank\nneedle again\n").getVirtualFile();
        var editors = FileEditorManager.getInstance(getProject());
        assertFalse(editors.isFileOpen(file));
        submit("needle");
        awaitStatus("2 matches in 1 file");

        activateResultWithEnter(1);
        assertTrue(editors.isFileOpen(file));
        assertEquals(1, editors.getSelectedTextEditor().getCaretModel().getLogicalPosition().line);
        assertEquals(6, editors.getSelectedTextEditor().getCaretModel().getLogicalPosition().column);

        var secondHit = results.getRowBounds(2);
        assertNotNull(secondHit);
        results.dispatchEvent(new MouseEvent(results, MouseEvent.MOUSE_CLICKED, 0, 0,
                secondHit.x + 1, secondHit.y + 1, 1, false, MouseEvent.BUTTON1));
        assertEquals(3, editors.getSelectedTextEditor().getCaretModel().getLogicalPosition().line);
        assertEquals(0, editors.getSelectedTextEditor().getCaretModel().getLogicalPosition().column);
    }

    private void submit(String text) {
        query.setText(text);
        query.postActionEvent();
    }

    private void activateResultWithEnter(int row) {
        results.setSelectionRow(row);
        var enter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0);
        var actionKey = results.getInputMap().get(enter);
        assertNotNull(actionKey);
        results.getActionMap().get(actionKey).actionPerformed(new ActionEvent(results, ActionEvent.ACTION_PERFORMED, ""));
    }

    private void awaitStatus(String expected) {
        PlatformTestUtil.waitWithEventsDispatching(
                () -> "Expected " + expected + " but saw " + status.getText(),
                () -> expected.equals(status.getText()), 10);
    }

    private static Runnable nextCompletion(ConcurrentLinkedQueue<Runnable> completions) {
        PlatformTestUtil.waitWithEventsDispatching("Search did not finish", () -> !completions.isEmpty(), 10);
        return completions.remove();
    }

    private DefaultMutableTreeNode root() {
        return (DefaultMutableTreeNode) results.getModel().getRoot();
    }
}
