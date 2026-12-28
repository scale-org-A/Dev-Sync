package com.devsync.domain.entity;

import com.devsync.domain.enums.ConflictSeverity;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Result of a merge conflict risk analysis between two branches.
 *
 * overlappingFiles is stored as an embedded list of FileOverlap objects
 * (not a separate collection) because predictions are always read as a whole.
 *
 * conflictProbability: 0.0 (no risk) to 1.0 (certain conflict)
 *
 * MongoDB collection: "merge_conflict_predictions"
 */
@Document(collection = "merge_conflict_predictions")
@CompoundIndexes({
        @CompoundIndex(name = "idx_mcp_group_date", def = "{'group_id': 1, 'predicted_at': -1}"),
        @CompoundIndex(name = "idx_mcp_branches", def = "{'group_id': 1, 'source_branch': 1, 'target_branch': 1}")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MergeConflictPrediction {

    @Id
    private String id;

    @Indexed
    @Field("group_id")
    private String groupId;

    @Field("source_branch")
    private String sourceBranch;

    @Field("target_branch")
    private String targetBranch;

    /** Embedded overlap details for each file. No extra query needed. */
    @Field("overlapping_files")
    private List<FileOverlap> overlappingFiles;

    /** Weighted conflict probability score: 0.0 – 1.0 */
    @Field("conflict_probability")
    private BigDecimal conflictProbability;

    @Field("severity")
    private ConflictSeverity severity;

    @Field("recommendation")
    private String recommendation;

    @Field("predicted_at")
    private Instant predictedAt;

    /**
     * Embedded class representing per-file overlap analysis.
     * Stored inline within the prediction document.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FileOverlap {
        @Field("file_path")
        private String filePath;

        /** Jaccard similarity: 0.0 (no shared lines) – 1.0 (identical changes) */
        @Field("overlap_percent")
        private double overlapPercent;
    }
}
