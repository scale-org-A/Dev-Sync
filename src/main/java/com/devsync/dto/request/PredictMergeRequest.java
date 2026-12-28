package com.devsync.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PredictMergeRequest {

    @NotBlank(message = "Source branch is required")
    private String sourceBranch;

    @NotBlank(message = "Target branch is required")
    private String targetBranch;
}
