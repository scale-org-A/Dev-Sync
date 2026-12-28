package com.devsync.git;

import com.devsync.domain.entity.MergeConflictPrediction;
import com.devsync.domain.enums.ConflictSeverity;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.lib.Repository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Core "Smart Merge Conflict Predictor" algorithm.
 *
 * Scoring model:
 * rawScore = Σ (overlapPercent[i] × fileWeight[i])
 * normalized = rawScore / maxPossibleScore (0.0–1.0)
 * finalScore = clamp(normalized, 0.0, 1.0)
 *
 * File weights reflect architectural blast radius:
 * pom.xml / build files → 3.0 (dependency changes affect all code)
 * Config files (.yml) → 2.5
 * Service classes → 2.0
 * Controller classes → 1.8
 * Repository classes → 1.5
 * Generic Java files → 1.0
 * Other → 0.8
 *
 * Severity bands:
 * CRITICAL ≥ 0.75 | HIGH ≥ 0.50 | MEDIUM ≥ 0.25 | LOW < 0.25
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MergeConflictPredictor {

    private final BranchAnalyzer branchAnalyzer;

    private static final Map<String, Double> FILE_WEIGHTS = Map.of(
            "pom.xml", 3.0,
            "build.gradle", 3.0,
            ".yml", 2.5,
            ".yaml", 2.5,
            "Service.java", 2.0,
            "Config.java", 2.5,
            "Controller.java", 1.8,
            "Repository.java", 1.5,
            ".sql", 2.0);

    public PredictionResult predict(Repository repo, String sourceBranch, String targetBranch) {
        BranchAnalyzer.BranchOverlapReport report = branchAnalyzer.analyze(repo, sourceBranch, targetBranch);

        if (report.getOverlappingFileCount() == 0) {
            return PredictionResult.builder()
                    .conflictProbability(BigDecimal.ZERO)
                    .severity(ConflictSeverity.LOW)
                    .recommendation("No overlapping modifications detected. Safe to merge.")
                    .fileOverlaps(List.of())
                    .build();
        }

        double rawScore = 0.0;
        double maxScore = 0.0;

        for (BranchAnalyzer.FileOverlap fo : report.getFileOverlaps()) {
            double weight = getWeight(fo.getFilePath());
            rawScore += fo.getOverlapPercent() * weight;
            maxScore += weight;
        }

        double normalizedScore = maxScore > 0 ? rawScore / maxScore : 0.0;
        double finalScore = Math.min(1.0, normalizedScore);

        ConflictSeverity severity = toSeverity(finalScore);
        String recommendation = buildRecommendation(finalScore, report.getFileOverlaps());

        List<MergeConflictPrediction.FileOverlap> domainOverlaps = report.getFileOverlaps().stream()
                .map(fo -> MergeConflictPrediction.FileOverlap.builder()
                        .filePath(fo.getFilePath())
                        .overlapPercent(fo.getOverlapPercent())
                        .build())
                .collect(Collectors.toList());

        log.info("Conflict prediction [{} → {}]: score={:.4f} severity={}",
                sourceBranch, targetBranch, finalScore, severity);

        return PredictionResult.builder()
                .conflictProbability(BigDecimal.valueOf(finalScore).setScale(4, RoundingMode.HALF_UP))
                .severity(severity)
                .recommendation(recommendation)
                .fileOverlaps(domainOverlaps)
                .build();
    }

    private double getWeight(String filePath) {
        return FILE_WEIGHTS.entrySet().stream()
                .filter(e -> filePath.endsWith(e.getKey()) || filePath.contains(e.getKey()))
                .mapToDouble(Map.Entry::getValue)
                .max()
                .orElse(filePath.endsWith(".java") ? 1.0 : 0.8);
    }

    private ConflictSeverity toSeverity(double score) {
        if (score >= 0.75)
            return ConflictSeverity.CRITICAL;
        if (score >= 0.50)
            return ConflictSeverity.HIGH;
        if (score >= 0.25)
            return ConflictSeverity.MEDIUM;
        return ConflictSeverity.LOW;
    }

    private String buildRecommendation(double score, List<BranchAnalyzer.FileOverlap> overlaps) {
        String topFiles = overlaps.stream().limit(3)
                .map(fo -> fo.getFilePath() + String.format(" (%.0f%% overlap)", fo.getOverlapPercent() * 100))
                .collect(Collectors.joining(", "));

        if (score >= 0.75)
            return "CRITICAL: High conflict probability. Immediate team sync required. Affected: " + topFiles;
        if (score >= 0.50)
            return "HIGH: Significant overlap in " + topFiles + ". Rebase source onto target before merging.";
        if (score >= 0.25)
            return "MEDIUM: Review shared files before merging: " + topFiles;
        return "LOW: Minor overlap detected. Proceed with care.";
    }

    @Data
    @Builder
    public static class PredictionResult {
        private BigDecimal conflictProbability;
        private ConflictSeverity severity;
        private String recommendation;
        private List<MergeConflictPrediction.FileOverlap> fileOverlaps;
    }
}
