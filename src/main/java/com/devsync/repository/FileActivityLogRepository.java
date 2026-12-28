package com.devsync.repository;

import com.devsync.domain.entity.FileActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface FileActivityLogRepository extends MongoRepository<FileActivityLog, String> {

    /**
     * Flexible filter query supporting optional parameters.
     * MongoDB: null values in @Query behave as "match any" when using $or tricks;
     * we use MongoTemplate in the service for truly dynamic queries instead.
     */
    Page<FileActivityLog> findByGroupId(String groupId, Pageable pageable);

    Page<FileActivityLog> findByGroupIdAndUserId(String groupId, String userId, Pageable pageable);

    Page<FileActivityLog> findByGroupIdAndBranchName(
            String groupId, String branchName, Pageable pageable);

    @Query("{ 'group_id': ?0, 'logged_at': { $gte: ?1, $lte: ?2 } }")
    Page<FileActivityLog> findByGroupIdAndLoggedAtBetween(
            String groupId, Instant from, Instant to, Pageable pageable);

    long countByGroupId(String groupId);

    long countByGroupIdAndUserId(String groupId, String userId);
}
