package com.devsync.domain.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * A cryptographically secure invite token that allows outsiders to request
 * joining a specific DevSync group.
 *
 * Security properties:
 * - token: 256-bit CSPRNG encoded as URL-safe Base64 (not UUID — UUID is
 * predictable)
 * - expiresAt: hard expiry enforced at the service layer
 * - maxUses: -1 means unlimited; > 0 enforces usage cap
 * - revoked: manual revocation by TEAM_LEAD
 *
 * TTL auto-deletion: MongoDB TTL index on expiresAt auto-purges expired tokens
 * from the collection, keeping it clean without scheduled cleanup jobs.
 *
 * MongoDB collection: "invite_tokens"
 */
@Document(collection = "invite_tokens")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InviteToken {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("token")
    private String token;

    @Field("group_id")
    private String groupId;

    @Field("group_name")
    private String groupName;

    @Field("created_by_id")
    private String createdById;

    @Field("created_by_username")
    private String createdByUsername;

    /**
     * MongoDB TTL index automatically deletes this document after expiresAt.
     * The @Indexed(expireAfterSeconds = 0) tells MongoDB to delete at the
     * exact datetime value of the field.
     */
    @Indexed(expireAfterSeconds = 0)
    @Field("expires_at")
    private Instant expiresAt;

    /** -1 = unlimited uses */
    @Field("max_uses")
    @Builder.Default
    private int maxUses = -1;

    @Field("used_count")
    @Builder.Default
    private int usedCount = 0;

    @Field("revoked")
    @Builder.Default
    private boolean revoked = false;

    @Field("created_at")
    private Instant createdAt;
}
