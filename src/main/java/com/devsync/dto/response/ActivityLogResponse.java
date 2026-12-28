package com.devsync.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ActivityLogResponse {
    private String id;
    private String userId;
    private String username;
    private String groupId;
    private String fileName;
    private String filePath;
    private String activityNote;
    private String branchName;
    private Instant loggedAt;
}
