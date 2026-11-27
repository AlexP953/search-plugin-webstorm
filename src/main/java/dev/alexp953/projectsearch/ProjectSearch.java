package dev.alexp953.projectsearch;

import com.intellij.find.FindModel;
import com.intellij.find.impl.FindInProjectUtil;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectUtil;
import com.intellij.openapi.roots.ProjectFileIndex;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.usageView.UsageInfo;
import com.intellij.usages.FindUsagesProcessPresentation;
import com.intellij.usages.UsageViewPresentation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

final class ProjectSearch {
    private static final int RESULT_LIMIT = 1000;
    private static final int SNIPPET_CONTEXT = 60;

    static Results find(Project project, String query, ProgressIndicator indicator) {
        indicator.checkCanceled();

        FindModel model = new FindModel();
        model.setStringToFind(query);
        model.setProjectScope(true);
        model.setCaseSensitive(false);
        model.setRegularExpressions(false);
        var presentation = new FindUsagesProcessPresentation(new UsageViewPresentation());
        var projectDir = ReadAction.nonBlocking(() -> ProjectUtil.guessProjectDir(project)).executeSynchronously();
        var fileIndex = ProjectFileIndex.getInstance(project);
        Map<VirtualFile, FileHits> files = new ConcurrentHashMap<>();
        var matchesSeen = new AtomicInteger();

        FindInProjectUtil.findUsages(model, project, indicator, presentation, Set.of(), usage -> {
            indicator.checkCanceled();
            if (matchesSeen.get() > RESULT_LIMIT) {
                return false;
            }
            var file = usage.getVirtualFile();
            if (file != null && fileIndex.isInContent(file) && !fileIndex.isExcluded(file)) {
                var hit = snapshot(file, usage);
                if (hit != null) {
                    // The extra match confirms that results are partial without retaining it.
                    int slot = matchesSeen.updateAndGet(count -> Math.min(count + 1, RESULT_LIMIT + 1));
                    if (slot > RESULT_LIMIT) {
                        return false;
                    }
                    files.computeIfAbsent(file, key -> new FileHits(relativePath(projectDir, key))).hits.add(hit);
                }
            }
            return true;
        });

        indicator.checkCanceled();
        if (presentation.isCanceled()) {
            throw new ProcessCanceledException();
        }

        var groups = new ArrayList<FileGroup>(files.size());
        for (var entry : files.entrySet()) {
            indicator.checkCanceled();
            var file = entry.getKey();
            var collected = entry.getValue();
            var hits = new ArrayList<>(collected.hits);
            hits.sort(Comparator.comparingInt(Hit::offset));
            groups.add(new FileGroup(file, collected.path, hits));
        }
        groups.sort(Comparator.comparing(FileGroup::path).thenComparing(group -> group.file().getUrl()));
        return new Results(groups, presentation.getLargeFiles().size(), matchesSeen.get() > RESULT_LIMIT);
    }

    private static String relativePath(VirtualFile projectDir, VirtualFile file) {
        String relative = projectDir == null ? null : VfsUtilCore.findRelativePath(projectDir, file, '/');
        return relative == null ? file.getPresentableUrl() : relative;
    }

    private static Hit snapshot(VirtualFile file, UsageInfo usage) {
        var range = usage.getSegment();
        var document = FileDocumentManager.getInstance().getCachedDocument(file);
        if (range == null || document == null || range.getEndOffset() > document.getTextLength()) {
            return null;
        }

        int offset = range.getStartOffset();
        int line = document.getLineNumber(offset);
        int lineStart = document.getLineStartOffset(line);
        int lineEnd = document.getLineEndOffset(line);
        int start = Math.max(lineStart, offset - SNIPPET_CONTEXT);
        int end = Math.min(lineEnd, start + 2 * SNIPPET_CONTEXT);
        var text = document.getCharsSequence().subSequence(start, end).toString().strip();
        String snippet = (start > lineStart ? "…" : "") + text + (end < lineEnd ? "…" : "");
        return new Hit(usage, offset, line + 1, snippet);
    }

    record Hit(UsageInfo usage, int offset, int line, String snippet) {
        @Override
        public String toString() {
            return line + ": " + snippet;
        }
    }

    record FileGroup(VirtualFile file, String path, List<Hit> hits) {}

    record Results(List<FileGroup> groups, int skippedFiles, boolean truncated) {
        int matchCount() {
            return groups.stream().mapToInt(group -> group.hits.size()).sum();
        }
    }

    private static final class FileHits {
        final String path;
        final ConcurrentLinkedQueue<Hit> hits = new ConcurrentLinkedQueue<>();

        FileHits(String path) {
            this.path = path;
        }
    }
}
