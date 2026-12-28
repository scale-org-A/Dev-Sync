package com.devsync.git;

import com.devsync.exception.GitOperationException;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.lib.Repository;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Analyzes file-level overlap between two branches relative to their common
 * ancestor.
 *
 * Algorithm overview:
 * 1. Retrieve files modified in source vs merge-base
 * 2. Retrieve files modified in target vs merge-base
 * 3. Intersection = files modified in BOTH branches
 * 4. For each overlapping file, approximate line overlap using set-based
 * Jaccard similarity
 *
 * Jaccard coefficient: |A ∩ B| / |A ∪ B| — gives 0.0 (no overlap) to 1.0
 * (identical change set)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BranchAnalyzer {

    private final JGitClient gitClient;

    public BranchOverlapReport analyze(Repository repo, String sourceBranch, String targetBranch) {
        Set<String> sourceFiles = gitClient.getModifiedFiles(repo, sourceBranch, targetBranch);
        Set<String> targetFiles = gitClient.getModifiedFiles(repo, targetBranch, sourceBranch);

        Set<String> overlapping = new HashSet<>(sourceFiles);
        overlapping.retainAll(targetFiles);

        List<FileOverlap> fileOverlaps = new ArrayList<>();
        for (String path : overlapping) {
            // Approximation: use number of files in each set as a proxy for line-level
            // overlap.
            // For production refinement: use DiffFormatter with RawTextComparator for
            // line-level diff.
            double overlap = computeJaccardApproximation(sourceFiles.size(), targetFiles.size(), overlapping.size());
            fileOverlaps.add(FileOverlap.builder().filePath(path).overlapPercent(overlap).build());
        }

        fileOverlaps.sort(Comparator.comparingDouble(FileOverlap::getOverlapPercent).reversed());

        log.debug("Branch overlap [{} → {}]: {}/{} files overlap",
                sourceBranch, targetBranch, overlapping.size(),
                Math.max(sourceFiles.size(), targetFiles.size()));

        return BranchOverlapReport.builder()
                .sourceBranch(sourceBranch)
                .targetBranch(targetBranch)
                .sourceFileCount(sourceFiles.size())
                .targetFileCount(targetFiles.size())
                .overlappingFileCount(overlapping.size())
                .fileOverlaps(fileOverlaps)
                .build();
    }

    private double computeJaccardApproximation(int sourceSize, int targetSize, int intersectionSize) {
        int unionSize = sourceSize + targetSize - intersectionSize;
        return unionSize == 0 ? 0.0 : (double) intersectionSize / unionSize;
    }

    @Data
    @Builder
    public static class FileOverlap {
        private String filePath;
        private double overlapPercent;
    }

    @Data
    @Builder
    public static class BranchOverlapReport {
        private String sourceBranch;
        private String targetBranch;
        private int sourceFileCount;
        private int targetFileCount;
        private int overlappingFileCount;
        private List<FileOverlap> fileOverlaps;
    }
}
