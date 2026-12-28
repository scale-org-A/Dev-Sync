package com.devsync.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class GroupResponse {
    private String id;
    private String name;
    private String description;
    private String repositoryUrl;
    private String createdById;
    private String createdByUsername;
    private int memberCount;
    private Instant createdAt;
}
