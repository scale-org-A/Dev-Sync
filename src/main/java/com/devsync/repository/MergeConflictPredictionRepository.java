package com.devsync.repository;

import com.devsync.domain.entity.MergeConflictPrediction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MergeConflictPredictionRepository extends MongoRepository<MergeConflictPrediction, String> {

    Page<MergeConflictPrediction> findByGroupId(String groupId, Pageable pageable);

    Optional<MergeConflictPrediction> findTopByGroupIdAndSourceBranchAndTargetBranchOrderByPredictedAtDesc(
            String groupId, String sourceBranch, String targetBranch);
}
