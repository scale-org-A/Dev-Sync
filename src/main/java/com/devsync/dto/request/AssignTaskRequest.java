package com.devsync.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
public class AssignTaskRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must be under 200 characters")
    private String title;

    private String description;

    /**
     * User ID of the member to assign this task to. Null = unassigned group task.
     */
    private String assignedToId;

    private Instant dueDate;

    @Valid
    private List<TaskItemRequest> items;

    @Data
    public static class TaskItemRequest {
        @NotBlank(message = "Item description is required")
        private String description;
    }
}
