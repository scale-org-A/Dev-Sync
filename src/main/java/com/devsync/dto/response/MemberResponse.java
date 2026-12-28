package com.devsync.dto.response;

import com.devsync.domain.enums.ApprovalStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class MemberResponse {
    private String id; // GroupMember document ID
    private String userId;
    private String username;
    private String groupId;
    private ApprovalStatus approvalStatus;
    private int permissions;
    private Instant joinedAt;
}
