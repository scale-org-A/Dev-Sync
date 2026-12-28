package com.devsync.dto.response;

import com.devsync.domain.enums.ConflictSeverity;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@Builder
public class MergeConflictResponse {
    private String id;
    private String groupId;
    private String sourceBranch;
    private String targetBranch;
    private BigDecimal conflictProbability;
    private ConflictSeverity severity;
    private List<FileOverlapResponse> overlappingFiles;
    private String recommendation;
    private Instant predictedAt;

    @Data
    @Builder
    public static class FileOverlapResponse {
        private String filePath;
        private double overlapPercent;
    }
}
