package com.devsync.domain.entity;

import com.devsync.domain.enums.TaskStatus;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A task assigned by a TEAM_LEAD to a group member, with an optional checklist.
 *
 * Checklist items (TaskItem) are embedded in the document — not a separate
 * collection.
 * This is an intentional MongoDB design choice: tasks and their items are
 * always
 * read and written together, so embedding avoids extra queries and enables
 * atomic updates.
 *
 * MongoDB collection: "tasks"
 */
@Document(collection = "tasks")
@CompoundIndexes({
        @CompoundIndex(name = "idx_task_group_member", def = "{'group_id': 1, 'assigned_to_id': 1}"),
        @CompoundIndex(name = "idx_task_group_status", def = "{'group_id': 1, 'status': 1}")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Task {

    @Id
    private String id;

    @Indexed
    @Field("group_id")
    private String groupId;

    @Indexed
    @Field("assigned_to_id")
    private String assignedToId;

    /** Denormalized assignee username for list display */
    @Field("assigned_to_username")
    private String assignedToUsername;

    @Field("assigned_by_id")
    private String assignedById;

    @Field("assigned_by_username")
    private String assignedByUsername;

    @Field("title")
    private String title;

    @Field("description")
    private String description;

    @Field("status")
    @Builder.Default
    private TaskStatus status = TaskStatus.OPEN;

    @Field("due_date")
    private Instant dueDate;

    /** Embedded checklist items — always retrieved with the task */
    @Field("items")
    @Builder.Default
    private List<TaskItem> items = new ArrayList<>();

    @CreatedDate
    @Field("created_at")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updated_at")
    private Instant updatedAt;
}
