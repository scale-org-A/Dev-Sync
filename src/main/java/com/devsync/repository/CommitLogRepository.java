package com.devsync.repository;

import com.devsync.domain.entity.CommitLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CommitLogRepository extends MongoRepository<CommitLog, String> {

    Page<CommitLog> findByGroupId(String groupId, Pageable pageable);

    Page<CommitLog> findByGroupIdAndUserId(String groupId, String userId, Pageable pageable);

    Page<CommitLog> findByGroupIdAndBranchName(
            String groupId, String branchName, Pageable pageable);

    Optional<CommitLog> findByGroupIdAndCommitHash(String groupId, String commitHash);

    boolean existsByGroupIdAndCommitHash(String groupId, String commitHash);
}
