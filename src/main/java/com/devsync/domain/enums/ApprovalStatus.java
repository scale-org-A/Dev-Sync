package com.devsync.domain.enums;

/**
 * Membership approval state for GroupMember documents.
 * Newly joined members are PENDING until a TEAM_LEAD approves or rejects them.
 */
public enum ApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED
}
