package com.devsync.service;

import com.devsync.domain.entity.MergeConflictPrediction;
import com.devsync.dto.response.MergeConflictResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.concurrent.CompletableFuture;

public interface MergeConflictService {
    CompletableFuture<MergeConflictPrediction> predict(String groupId, String sourceBranch, String targetBranch);

    Page<MergeConflictResponse> getPredictions(String groupId, Pageable pageable);

    void syncCommitsForGroup(String groupId);

    MergeConflictResponse toResponse(MergeConflictPrediction p);
}
