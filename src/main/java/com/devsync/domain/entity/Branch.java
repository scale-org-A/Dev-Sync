package com.devsync.domain.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * Represents a Git branch tracked within a DevSync group's repository.
 * Synced periodically by the JGit engine and upon on-demand git/sync calls.
 *
 * Compound unique index on (groupId + branchName) ensures one record per branch
 * per group.
 *
 * MongoDB collection: "branches"
 */
@Document(collection = "branches")
@CompoundIndexes({
        @CompoundIndex(name = "idx_branch_group_name", def = "{'group_id': 1, 'branch_name': 1}", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Branch {

    @Id
    private String id;

    @Field("group_id")
    private String groupId;

    @Field("branch_name")
    private String branchName;

    @Field("last_commit_hash")
    private String lastCommitHash;

    /** Primary contributor — user whose email appears most in recent commits */
    @Field("owner_id")
    private String ownerId;

    @Field("owner_username")
    private String ownerUsername;

    @Field("last_updated")
    private Instant lastUpdated;
}
