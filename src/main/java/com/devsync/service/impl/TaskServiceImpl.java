package com.devsync.service.impl;

import com.devsync.domain.entity.Task;
import com.devsync.domain.entity.TaskItem;
import com.devsync.domain.entity.User;
import com.devsync.domain.enums.ApprovalStatus;
import com.devsync.domain.enums.TaskStatus;
import com.devsync.dto.request.AssignTaskRequest;
import com.devsync.dto.response.TaskResponse;
import com.devsync.exception.ResourceNotFoundException;
import com.devsync.exception.UnauthorizedException;
import com.devsync.repository.GroupMemberRepository;
import com.devsync.repository.GroupRepository;
import com.devsync.repository.TaskRepository;
import com.devsync.repository.UserRepository;
import com.devsync.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final GroupMemberRepository memberRepository;

    @Override
    public Task assignTask(String groupId, String assignedById, AssignTaskRequest request) {
        groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId));
        User lead = userRepository.findById(assignedById)
                .orElseThrow(() -> new ResourceNotFoundException("User", assignedById));

        String assigneeUsername = null;
        if (request.getAssignedToId() != null) {
            User assignee = userRepository.findById(request.getAssignedToId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", request.getAssignedToId()));
            assigneeUsername = assignee.getUsername();
        }

        List<TaskItem> items = request.getItems() == null ? List.of()
                : request.getItems().stream()
                        .map(i -> TaskItem.builder()
                                .id(UUID.randomUUID().toString())
                                .description(i.getDescription())
                                .completed(false)
                                .build())
                        .collect(Collectors.toList());

        Task task = Task.builder()
                .groupId(groupId)
                .assignedToId(request.getAssignedToId())
                .assignedToUsername(assigneeUsername)
                .assignedById(assignedById)
                .assignedByUsername(lead.getUsername())
                .title(request.getTitle())
                .description(request.getDescription())
                .dueDate(request.getDueDate())
                .items(items)
                .build();

        Task saved = taskRepository.save(task);
        log.info("Task '{}' assigned to {} by {}", saved.getTitle(), assigneeUsername, lead.getUsername());
        return saved;
    }

    @Override
    public Page<TaskResponse> getTasks(String groupId, String assignedToId,
            TaskStatus status, Pageable pageable) {
        Page<Task> page;
        if (assignedToId != null && status != null) {
            page = taskRepository.findByGroupIdAndAssignedToIdAndStatus(
                    groupId, assignedToId, status, pageable);
        } else if (assignedToId != null) {
            page = taskRepository.findByGroupIdAndAssignedToId(groupId, assignedToId, pageable);
        } else if (status != null) {
            page = taskRepository.findByGroupIdAndStatus(groupId, status, pageable);
        } else {
            page = taskRepository.findByGroupId(groupId, pageable);
        }
        return page.map(this::toResponse);
    }

    @Override
    public Task updateStatus(String groupId, String taskId, TaskStatus newStatus,
            String requestingUserId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", taskId));
        if (!task.getGroupId().equals(groupId)) {
            throw new UnauthorizedException("Task does not belong to this group");
        }
        task.setStatus(newStatus);
        return taskRepository.save(task);
    }

    @Override
    public Task updateItemCompletion(String taskId, String itemId,
            boolean completed, String requestingUserId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", taskId));

        task.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("TaskItem", itemId))
                .setCompleted(completed);

        return taskRepository.save(task);
    }

    @Override
    public TaskResponse toResponse(Task task) {
        List<TaskResponse.TaskItemResponse> items = task.getItems().stream()
                .map(i -> TaskResponse.TaskItemResponse.builder()
                        .id(i.getId()).description(i.getDescription()).completed(i.isCompleted())
                        .build())
                .collect(Collectors.toList());

        return TaskResponse.builder()
                .id(task.getId())
                .groupId(task.getGroupId())
                .assignedToId(task.getAssignedToId())
                .assignedToUsername(task.getAssignedToUsername())
                .assignedById(task.getAssignedById())
                .assignedByUsername(task.getAssignedByUsername())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .dueDate(task.getDueDate())
                .items(items)
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }
}
