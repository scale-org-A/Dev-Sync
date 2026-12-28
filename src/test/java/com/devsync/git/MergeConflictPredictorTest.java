package com.devsync.git;

import com.devsync.domain.enums.ConflictSeverity;
import org.eclipse.jgit.lib.Repository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for MergeConflictPredictor scoring algorithm.
 *
 * Uses manual stub instead of Mockito to avoid JVM --add-opens issues on Java
 * 23.
 * The stub extends BranchAnalyzer and overrides analyze() directly.
 */
class MergeConflictPredictorTest {

        // --- Manual stub so we don't need Mockito with Java 23 module restrictions ---
        static class StubBranchAnalyzer extends BranchAnalyzer {

                private final BranchOverlapReport stubReport;

                StubBranchAnalyzer(BranchOverlapReport stubReport) {
                        super(null); // JGitClient not needed for stub
                        this.stubReport = stubReport;
                }

                @Override
                public BranchOverlapReport analyze(Repository repo, String source, String target) {
                        return stubReport;
                }
        }

        @Test
        void predict_withNoOverlap_returnsLowSeverity() {
                var report = BranchAnalyzer.BranchOverlapReport.builder()
                                .sourceBranch("feature").targetBranch("main")
                                .overlappingFileCount(0).sourceFileCount(5).targetFileCount(3)
                                .fileOverlaps(List.of())
                                .build();

                MergeConflictPredictor predictor = new MergeConflictPredictor(new StubBranchAnalyzer(report));
                var result = predictor.predict(null, "feature", "main");

                assertThat(result.getSeverity()).isEqualTo(ConflictSeverity.LOW);
                assertThat(result.getConflictProbability().doubleValue()).isEqualTo(0.0);
        }

        @Test
        void predict_withHighOverlapInServiceClass_returnsHighOrCritical() {
                var report = BranchAnalyzer.BranchOverlapReport.builder()
                                .sourceBranch("featureA").targetBranch("featureB")
                                .overlappingFileCount(2).sourceFileCount(3).targetFileCount(3)
                                .fileOverlaps(List.of(
                                                BranchAnalyzer.FileOverlap.builder()
                                                                .filePath("UserService.java").overlapPercent(0.95)
                                                                .build(),
                                                BranchAnalyzer.FileOverlap.builder()
                                                                .filePath("pom.xml").overlapPercent(0.90).build()))
                                .build();

                MergeConflictPredictor predictor = new MergeConflictPredictor(new StubBranchAnalyzer(report));
                var result = predictor.predict(null, "featureA", "featureB");

                assertThat(result.getSeverity()).isIn(ConflictSeverity.HIGH, ConflictSeverity.CRITICAL);
                assertThat(result.getConflictProbability().doubleValue()).isGreaterThan(0.5);
        }

        @Test
        void predict_withMediumOverlap_returnsMediumOrHighSeverity() {
                var report = BranchAnalyzer.BranchOverlapReport.builder()
                                .sourceBranch("a").targetBranch("b")
                                .overlappingFileCount(1).sourceFileCount(4).targetFileCount(4)
                                .fileOverlaps(List.of(
                                                BranchAnalyzer.FileOverlap.builder()
                                                                .filePath("SomeUtil.java").overlapPercent(0.40)
                                                                .build()))
                                .build();

                MergeConflictPredictor predictor = new MergeConflictPredictor(new StubBranchAnalyzer(report));
                var result = predictor.predict(null, "a", "b");

                assertThat(result.getSeverity()).isIn(ConflictSeverity.MEDIUM, ConflictSeverity.HIGH);
        }
}
