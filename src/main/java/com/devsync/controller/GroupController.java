package com.devsync.controller;

import com.devsync.domain.enums.ApprovalStatus;
import com.devsync.dto.request.CreateGroupRequest;
import com.devsync.dto.response.GroupResponse;
import com.devsync.dto.response.MemberResponse;
import com.devsync.security.SecurityUtils;
import com.devsync.service.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
@Tag(name = "Groups", description = "Group management and member approval")
@SecurityRequirement(name = "bearerAuth")
public class GroupController {

    private final GroupService groupService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List all groups the current user belongs to")
    public ResponseEntity<Page<GroupResponse>> getMyGroups(
            @PageableDefault(size = 20) Pageable pageable) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(groupService.getGroupsForUser(userId, pageable));
    }

    @PostMapping
    @PreAuthorize("hasRole('TEAM_LEAD')")
    @Operation(summary = "Create a new collaboration group (TEAM_LEAD only)")
    public ResponseEntity<GroupResponse> createGroup(
            @Valid @RequestBody CreateGroupRequest request) {
        String leadId = SecurityUtils.getCurrentUserId();
        var group = groupService.createGroup(request, leadId);
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.toResponse(group));
    }

    @GetMapping("/{groupId}")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Get group details")
    public ResponseEntity<GroupResponse> getGroup(@PathVariable String groupId) {
        return ResponseEntity.ok(groupService.toResponse(groupService.getGroupById(groupId)));
    }

    @GetMapping("/{groupId}/members")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "List group members by approval status")
    public ResponseEntity<Page<MemberResponse>> getMembers(
            @PathVariable String groupId,
            @RequestParam(defaultValue = "APPROVED") ApprovalStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(groupService.getMembers(groupId, status, pageable));
    }

    @PutMapping("/{groupId}/members/{userId}/status")
    @PreAuthorize("hasRole('TEAM_LEAD') and @groupSecurityService.isOwner(#groupId, authentication)")
    @Operation(summary = "Approve or reject a member join request (TEAM_LEAD only)")
    public ResponseEntity<Void> updateMemberStatus(
            @PathVariable String groupId,
            @PathVariable String userId,
            @RequestBody MemberStatusRequest request) {
        groupService.updateMemberStatus(groupId, userId, request.getStatus());
        return ResponseEntity.ok().build();
    }

    /** Inline DTO for member status update to avoid a separate file */
    @Data
    static class MemberStatusRequest {
        private ApprovalStatus status;
    }
}
