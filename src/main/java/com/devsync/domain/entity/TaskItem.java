package com.devsync.domain.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * A single checklist item embedded within a Task document.
 * Embedded (not a separate collection) for atomic reads — when you load a task,
 * all its items come with it in one MongoDB round-trip.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskItem {

    /** Local UUID-style ID unique within the task's items list */
    @Field("id")
    private String id;

    @Field("description")
    private String description;

    @Field("completed")
    @Builder.Default
    private boolean completed = false;
}
