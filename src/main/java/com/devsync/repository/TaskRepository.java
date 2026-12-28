package com.devsync.repository;

import com.devsync.domain.entity.Task;
import com.devsync.domain.enums.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends MongoRepository<Task, String> {

    Page<Task> findByGroupId(String groupId, Pageable pageable);

    Page<Task> findByGroupIdAndAssignedToId(String groupId, String assignedToId, Pageable pageable);

    Page<Task> findByGroupIdAndStatus(String groupId, TaskStatus status, Pageable pageable);

    Page<Task> findByGroupIdAndAssignedToIdAndStatus(
            String groupId, String assignedToId, TaskStatus status, Pageable pageable);

    List<Task> findByGroupIdAndAssignedToId(String groupId, String assignedToId);

    long countByGroupIdAndStatus(String groupId, TaskStatus status);
}
