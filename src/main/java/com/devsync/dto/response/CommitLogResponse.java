package com.devsync.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class CommitLogResponse {
    private String id;
    private String userId;
    private String groupId;
    private String commitHash;
    private String shortMessage;
    private String authorName;
    private String authorEmail;
    private String branchName;
    private Instant committedAt;
    private Instant syncedAt;
}
