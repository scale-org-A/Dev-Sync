package com.devsync.controller;

import com.devsync.dto.request.GenerateInviteRequest;
import com.devsync.dto.response.InviteResponse;
import com.devsync.security.SecurityUtils;
import com.devsync.service.InviteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Invites", description = "Invite link generation and management")
public class InviteController {

    private final InviteService inviteService;

    @PostMapping("/api/groups/{groupId}/invites")
    @PreAuthorize("hasRole('TEAM_LEAD') and @groupSecurityService.isOwner(#groupId, authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Generate a shareable invite link (TEAM_LEAD only)")
    public ResponseEntity<InviteResponse> generateInvite(
            @PathVariable String groupId,
            @Valid @RequestBody GenerateInviteRequest request) {
        String leadId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inviteService.generateInvite(groupId, leadId, request));
    }

    /** Public endpoint — anyone with the link can preview it */
    @GetMapping("/api/invite/{token}")
    @Operation(summary = "Preview invite link (public — no auth required)")
    public ResponseEntity<InviteResponse> previewInvite(@PathVariable String token) {
        return ResponseEntity.ok(inviteService.previewInvite(token));
    }

    @PostMapping("/api/invite/{token}/join")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Use an invite link to request group membership")
    public ResponseEntity<Map<String, String>> joinWithInvite(@PathVariable String token) {
        String userId = SecurityUtils.getCurrentUserId();
        inviteService.useInvite(token, userId);
        return ResponseEntity.ok(Map.of(
                "message", "Join request submitted. Awaiting Team Lead approval.",
                "status", "PENDING"));
    }

    @DeleteMapping("/api/groups/{groupId}/invites/{token}")
    @PreAuthorize("hasRole('TEAM_LEAD') and @groupSecurityService.isOwner(#groupId, authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Revoke an invite link (TEAM_LEAD only)")
    public ResponseEntity<Map<String, Boolean>> revokeInvite(
            @PathVariable String groupId,
            @PathVariable String token) {
        inviteService.revokeInvite(token, groupId);
        return ResponseEntity.ok(Map.of("revoked", true));
    }

    @GetMapping("/api/groups/{groupId}/invites")
    @PreAuthorize("@groupSecurityService.isOwner(#groupId, authentication)")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "List all invites for a group (TEAM_LEAD only)")
    public ResponseEntity<List<InviteResponse>> listInvites(@PathVariable String groupId) {
        return ResponseEntity.ok(inviteService.getGroupInvites(groupId));
    }
}
