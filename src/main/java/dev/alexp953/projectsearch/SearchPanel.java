package dev.alexp953.projectsearch;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.progress.EmptyProgressIndicator;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.ui.ColoredTreeCellRenderer;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextField;
import com.intellij.ui.treeStructure.Tree;
import com.intellij.usages.UsageInfo2UsageAdapter;
import com.intellij.util.ui.JBUI;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

final class SearchPanel extends JPanel implements Disposable {
    private static final Logger LOG = Logger.getInstance(SearchPanel.class);
    private static final String PROMPT = "Enter text to search the project.";

    private final Project project;
    private final JBTextField query = new JBTextField();
    private final JBLabel status = new JBLabel(PROMPT);
    private final DefaultTreeModel model = new DefaultTreeModel(new DefaultMutableTreeNode());
    private final Tree tree = new Tree(model);
    private EmptyProgressIndicator currentSearch;

    SearchPanel(Project project) {
        super(new BorderLayout(0, JBUI.scale(8)));
        this.project = project;

        setBorder(JBUI.Borders.empty(8));
        query.getEmptyText().setText("Search project files");
        query.getAccessibleContext().setAccessibleName("Search project files");
        query.addActionListener(event -> submit());

        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.setRowHeight(tree.getFontMetrics(tree.getFont()).getHeight() + JBUI.scale(6));
        tree.setLargeModel(true);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.getAccessibleContext().setAccessibleName("Search results");
        tree.setCellRenderer(new ColoredTreeCellRenderer() {
            @Override
            public void customizeCellRenderer(JTree tree, Object value, boolean selected,
                                              boolean expanded, boolean leaf, int row, boolean hasFocus) {
                append(value.toString());
            }
        });
        tree.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "openMatch");
        tree.getActionMap().put("openMatch", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                openMatch(tree.getSelectionPath());
            }
        });
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 1 && SwingUtilities.isLeftMouseButton(event)) {
                    openMatch(tree.getPathForLocation(event.getX(), event.getY()));
                }
            }
        });

        JPanel header = new JPanel(new BorderLayout(0, JBUI.scale(6)));
        header.add(query, BorderLayout.NORTH);
        header.add(status, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        add(new JBScrollPane(tree), BorderLayout.CENTER);
    }

    JBTextField queryField() {
        return query;
    }

    private void openMatch(TreePath path) {
        if (path == null || project.isDisposed()) {
            return;
        }
        var node = (DefaultMutableTreeNode) path.getLastPathComponent();
        if (node.getUserObject() instanceof ProjectSearch.Hit hit) {
            var usage = hit.usage();
            if (!usage.isValid() || new UsageInfo2UsageAdapter(usage).openTextEditor(true) == null) {
                status.setText("Match unavailable. Search again to refresh results.");
            }
        }
    }

    private void submit() {
        cancelCurrentSearch();
        model.setRoot(new DefaultMutableTreeNode());
        String text = query.getText();
        if (text.isEmpty()) {
            status.setText(PROMPT);
            return;
        }

        status.setText("Searching…");
        var indicator = new EmptyProgressIndicator();
        currentSearch = indicator;
        var application = ApplicationManager.getApplication();
        var modality = ModalityState.defaultModalityState();
        application.executeOnPooledThread(() -> {
            DefaultMutableTreeNode root;
            String summary;
            try {
                var results = ProjectSearch.find(project, text, indicator);
                root = buildTree(results, indicator);
                summary = summarize(results);
            } catch (ProcessCanceledException canceled) {
                application.invokeLater(() -> finish(indicator, null, "Search canceled."), modality, project.getDisposed());
                return;
            } catch (RuntimeException failure) {
                LOG.warn("Project search failed", failure);
                application.invokeLater(() -> finish(indicator, null, "Search failed."), modality, project.getDisposed());
                return;
            }

            application.invokeLater(() -> finish(indicator, root, summary), modality, project.getDisposed());
        });
    }

    private void finish(EmptyProgressIndicator indicator, DefaultMutableTreeNode root, String message) {
        if (currentSearch != indicator) {
            return;
        }
        currentSearch = null;
        if (root != null) {
            model.setRoot(root);
            tree.expandRow(0);
        }
        status.setText(message);
    }

    private static DefaultMutableTreeNode buildTree(ProjectSearch.Results results, EmptyProgressIndicator indicator) {
        var root = new DefaultMutableTreeNode();
        for (var group : results.groups()) {
            var groupNode = new DefaultMutableTreeNode(group.path());
            for (var hit : group.hits()) {
                indicator.checkCanceled();
                groupNode.add(new DefaultMutableTreeNode(hit, false));
            }
            root.add(groupNode);
        }
        return root;
    }

    private static String summarize(ProjectSearch.Results results) {
        int matches = results.matchCount();
        int files = results.groups().size();
        String summary = matches == 0 ? "No matches."
                : matches + (matches == 1 ? " match in " : " matches in ") + files + (files == 1 ? " file" : " files");
        if (results.truncated()) {
            summary = matches + " matches shown · Results are partial.";
        }
        if (results.skippedFiles() > 0) {
            summary += " · Large files skipped: " + results.skippedFiles();
        }
        return summary;
    }

    private void cancelCurrentSearch() {
        if (currentSearch != null) {
            currentSearch.cancel();
            currentSearch = null;
        }
    }

    @Override
    public void dispose() {
        cancelCurrentSearch();
    }
}
