package com.devsync.domain.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * A Git commit record synced from the repository via JGit.
 * Commits are pulled (not pushed) — DevSync reads commit history but never
 * writes to Git.
 *
 * userId may be null if the commit author email doesn't match any registered
 * user.
 *
 * MongoDB collection: "commit_logs"
 */
@Document(collection = "commit_logs")
@CompoundIndexes({
        @CompoundIndex(name = "idx_cl_group_date", def = "{'group_id': 1, 'committed_at': -1}"),
        @CompoundIndex(name = "idx_cl_user_group", def = "{'user_id': 1, 'group_id': 1}"),
        @CompoundIndex(name = "idx_cl_group_hash", def = "{'group_id': 1, 'commit_hash': 1}", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommitLog {

    @Id
    private String id;

    /** May be null if author email not found in DevSync users */
    @Indexed
    @Field("user_id")
    private String userId;

    @Indexed
    @Field("group_id")
    private String groupId;

    @Field("commit_hash")
    private String commitHash;

    @Field("short_message")
    private String shortMessage;

    @Field("author_name")
    private String authorName;

    @Field("author_email")
    private String authorEmail;

    @Field("branch_name")
    private String branchName;

    @Field("committed_at")
    private Instant committedAt;

    /** When this commit was synced into DevSync */
    @Field("synced_at")
    private Instant syncedAt;
}
