package dev.alexp953.projectsearch;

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

public final class SearchPanelTest extends BasePlatformTestCase {
    private SearchPanel panel;
    private JBTextField query;
    private JBLabel status;
    private Tree results;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        panel = new SearchPanel(getProject());
        Disposer.register(getTestRootDisposable(), panel);
        query = UIUtil.findComponentOfType(panel, JBTextField.class);
        status = UIUtil.findComponentOfType(panel, JBLabel.class);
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

    public void testNewSubmissionsReplaceResultsAndEmptySubmissionResets() {
        myFixture.addFileToProject("one.txt", "first");
        myFixture.addFileToProject("two.txt", "second");

        submit("first");
        awaitStatus("1 match in 1 file");
        assertEquals("one.txt", root().getChildAt(0).toString());

        submit("first");
        submit("second");
        awaitStatus("1 match in 1 file");
        assertEquals("two.txt", root().getChildAt(0).toString());

        submit("first");
        submit("");
        assertEquals("Enter text to search the project.", status.getText());
        assertEquals(0, root().getChildCount());

        submit("absent");
        awaitStatus("No matches.");
        assertEquals(0, root().getChildCount());
    }

    public void testCapsCommonQueriesAndMarksResultsPartial() {
        for (int i = 0; i < 4; i++) {
            myFixture.addFileToProject("many-" + i + ".txt", "needle\n".repeat(500));
        }

        submit("needle");
        awaitStatus("1000 matches shown · Results are partial.");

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

        results.setSelectionRow(1);
        var enter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0);
        var actionKey = results.getInputMap().get(enter);
        assertNotNull(actionKey);
        results.getActionMap().get(actionKey).actionPerformed(new ActionEvent(results, ActionEvent.ACTION_PERFORMED, ""));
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

    private void awaitStatus(String expected) {
        PlatformTestUtil.waitWithEventsDispatching(
                () -> "Expected " + expected + " but saw " + status.getText(),
                () -> expected.equals(status.getText()), 10);
    }

    private DefaultMutableTreeNode root() {
        return (DefaultMutableTreeNode) results.getModel().getRoot();
    }
}
