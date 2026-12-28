package com.devsync.dto.response;

import com.devsync.domain.enums.TaskStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class TaskResponse {
    private String id;
    private String groupId;
    private String assignedToId;
    private String assignedToUsername;
    private String assignedById;
    private String assignedByUsername;
    private String title;
    private String description;
    private TaskStatus status;
    private Instant dueDate;
    private List<TaskItemResponse> items;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    public static class TaskItemResponse {
        private String id;
        private String description;
        private boolean completed;
    }
}
