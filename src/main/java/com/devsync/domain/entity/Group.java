package com.devsync.domain.entity;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * A DevSync collaboration group corresponds to a single Git repository.
 *
 * Design decisions:
 * - createdById stores the owner's user ID (string reference rather than @DBRef
 * to avoid lazy-loading complexity in MongoDB).
 * - createdByUsername is denormalized for display purposes (avoids extra user
 * lookup).
 * - repositoryUrl stores the remote Git URL; localRepoPath is the cloned disk
 * location.
 *
 * MongoDB collection: "groups"
 */
@Document(collection = "groups")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Group {

    @Id
    private String id;

    @Field("name")
    private String name;

    @Field("description")
    private String description;

    /** Remote Git repository URL (HTTPS or SSH) */
    @Field("repository_url")
    private String repositoryUrl;

    /**
     * Absolute path on the server where this repo is cloned.
     * For multi-node deployments, mount a shared NFS/EFS volume at this path.
     */
    @Field("local_repo_path")
    private String localRepoPath;

    /** ID of the TEAM_LEAD who created this group */
    @Indexed
    @Field("created_by_id")
    private String createdById;

    /** Denormalized username for display — avoids extra user lookup */
    @Field("created_by_username")
    private String createdByUsername;

    @CreatedDate
    @Field("created_at")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updated_at")
    private Instant updatedAt;
}
