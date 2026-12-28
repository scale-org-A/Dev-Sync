package com.devsync.service;

import com.devsync.domain.entity.Task;
import com.devsync.domain.enums.TaskStatus;
import com.devsync.dto.request.AssignTaskRequest;
import com.devsync.dto.response.TaskResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TaskService {
    Task assignTask(String groupId, String assignedById, AssignTaskRequest request);

    Page<TaskResponse> getTasks(String groupId, String assignedToId, TaskStatus status, Pageable pageable);

    Task updateStatus(String groupId, String taskId, TaskStatus newStatus, String requestingUserId);

    Task updateItemCompletion(String taskId, String itemId, boolean completed, String requestingUserId);

    TaskResponse toResponse(Task task);
}
