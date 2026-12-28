package com.devsync.controller;

import com.devsync.domain.enums.TaskStatus;
import com.devsync.dto.request.AssignTaskRequest;
import com.devsync.dto.response.TaskResponse;
import com.devsync.security.SecurityUtils;
import com.devsync.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/groups/{groupId}/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "Task assignment and checklist management")
@SecurityRequirement(name = "bearerAuth")
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    @PreAuthorize("hasRole('TEAM_LEAD') and @groupSecurityService.isOwner(#groupId, authentication)")
    @Operation(summary = "Assign a task to a group member (TEAM_LEAD only)")
    public ResponseEntity<TaskResponse> assignTask(
            @PathVariable String groupId,
            @Valid @RequestBody AssignTaskRequest request) {
        String leadId = SecurityUtils.getCurrentUserId();
        var task = taskService.assignTask(groupId, leadId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.toResponse(task));
    }

    @GetMapping
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "List tasks in this group (filterable)")
    public ResponseEntity<Page<TaskResponse>> getTasks(
            @PathVariable String groupId,
            @RequestParam(required = false) String assignedToId,
            @RequestParam(required = false) TaskStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(taskService.getTasks(groupId, assignedToId, status, pageable));
    }

    @PatchMapping("/{taskId}/status")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Update task status (assigned member or TEAM_LEAD)")
    public ResponseEntity<TaskResponse> updateStatus(
            @PathVariable String groupId,
            @PathVariable String taskId,
            @RequestParam TaskStatus status) {
        String userId = SecurityUtils.getCurrentUserId();
        var task = taskService.updateStatus(groupId, taskId, status, userId);
        return ResponseEntity.ok(taskService.toResponse(task));
    }

    @PatchMapping("/{taskId}/items/{itemId}")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Mark a checklist item as complete or incomplete")
    public ResponseEntity<TaskResponse> updateItem(
            @PathVariable String groupId,
            @PathVariable String taskId,
            @PathVariable String itemId,
            @RequestParam boolean completed) {
        String userId = SecurityUtils.getCurrentUserId();
        var task = taskService.updateItemCompletion(taskId, itemId, completed, userId);
        return ResponseEntity.ok(taskService.toResponse(task));
    }
}
