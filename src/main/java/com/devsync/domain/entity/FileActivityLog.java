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
 * A single file-level activity note logged by a developer via the VS Code
 * extension.
 * This is the core data the extension will generate: "what did this developer
 * change and when?"
 *
 * High-write collection — members log frequently during work sessions.
 * Compound indexes cover the two most common access patterns:
 * 1. "Show all activities in group X" (filtered by date)
 * 2. "Show member Y's activities in group X" (filtered by user)
 *
 * MongoDB collection: "file_activity_logs"
 */
@Document(collection = "file_activity_logs")
@CompoundIndexes({
        @CompoundIndex(name = "idx_fal_group_date", def = "{'group_id': 1, 'logged_at': -1}"),
        @CompoundIndex(name = "idx_fal_user_group", def = "{'user_id': 1, 'group_id': 1}"),
        @CompoundIndex(name = "idx_fal_group_branch", def = "{'group_id': 1, 'branch_name': 1}")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileActivityLog {

    @Id
    private String id;

    @Indexed
    @Field("user_id")
    private String userId;

    /** Denormalized username for read efficiency */
    @Field("username")
    private String username;

    @Indexed
    @Field("group_id")
    private String groupId;

    @Field("file_name")
    private String fileName;

    @Field("file_path")
    private String filePath;

    @Field("activity_note")
    private String activityNote;

    @Field("branch_name")
    private String branchName;

    @Field("logged_at")
    private Instant loggedAt;
}
