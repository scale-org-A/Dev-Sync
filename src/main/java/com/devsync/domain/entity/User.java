package com.devsync.domain.entity;

import com.devsync.domain.enums.Role;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * Core user document. Roles determine what actions are permitted:
 * - TEAM_LEAD can create groups, approve members, assign tasks, generate
 * invites.
 * - MEMBER can join groups via invite and log file-level activity.
 *
 * MongoDB collection: "users"
 * Unique indexes on email and username protect data integrity at the DB level.
 */
@Document(collection = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("email")
    private String email;

    @Indexed(unique = true)
    @Field("username")
    private String username;

    @Field("password_hash")
    private String passwordHash;

    @Field("role")
    private Role role;

    @CreatedDate
    @Field("created_at")
    private Instant createdAt;

    @LastModifiedDate
    @Field("updated_at")
    private Instant updatedAt;
}
