package com.devsync.domain.entity;

import com.devsync.domain.enums.ApprovalStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * Represents the association between a User and a Group.
 * Tracks approval workflow state and optional per-member permissions.
 *
 * Compound unique index on (groupId + userId) prevents duplicate memberships.
 *
 * permissions bitmask:
 * bit 0 = CAN_VIEW_COMMITS
 * bit 1 = CAN_LOG_ACTIVITY
 * bit 2 = CAN_VIEW_PREDICTIONS
 * Default (0b111) grants all permissions to new approved members.
 *
 * MongoDB collection: "group_members"
 */
@Document(collection = "group_members")
@CompoundIndexes({
        @CompoundIndex(name = "idx_gm_group_user", def = "{'group_id': 1, 'user_id': 1}", unique = true),
        @CompoundIndex(name = "idx_gm_group_status", def = "{'group_id': 1, 'approval_status': 1}")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupMember {

    @Id
    private String id;

    @Indexed
    @Field("group_id")
    private String groupId;

    @Indexed
    @Field("user_id")
    private String userId;

    /** Denormalized for display in member lists */
    @Field("username")
    private String username;

    @Field("approval_status")
    @Builder.Default
    private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;

    /** Bitmask of permissions. Default: 0b111 (all permissions). */
    @Field("permissions")
    @Builder.Default
    private int permissions = 0b111;

    @Field("joined_at")
    private Instant joinedAt;
}
