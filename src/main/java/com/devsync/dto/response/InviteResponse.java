package com.devsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
@AllArgsConstructor
public class InviteResponse {
    private String token;
    private String inviteUrl;
    private String groupId;
    private String groupName;
    private Instant expiresAt;
    private int maxUses;
    private int usedCount;
    private boolean valid;
}
