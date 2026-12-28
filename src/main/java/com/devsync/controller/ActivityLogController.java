package com.devsync.controller;

import com.devsync.dto.request.LogActivityRequest;
import com.devsync.dto.response.ActivityLogResponse;
import com.devsync.dto.response.MemberWorkLogResponse;
import com.devsync.security.SecurityUtils;
import com.devsync.service.ActivityLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/activities")
@RequiredArgsConstructor
@Tag(name = "Activities", description = "File-level developer activity logging")
@SecurityRequirement(name = "bearerAuth")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    @PostMapping
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Log a file activity from VS Code extension")
    public ResponseEntity<ActivityLogResponse> logActivity(
            @PathVariable String groupId,
            @Valid @RequestBody LogActivityRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        var log = activityLogService.logActivity(groupId, userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(activityLogService.toResponse(log));
    }

    @GetMapping
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Fetch paginated activity logs with optional filters")
    public ResponseEntity<Page<ActivityLogResponse>> getActivities(
            @PathVariable String groupId,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 30, sort = "loggedAt") Pageable pageable) {
        return ResponseEntity.ok(
                activityLogService.getActivities(groupId, userId, branch, from, to, pageable));
    }

    @GetMapping("/members/{memberId}")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Fetch a specific member's activity logs")
    public ResponseEntity<Page<ActivityLogResponse>> getMemberActivities(
            @PathVariable String groupId,
            @PathVariable String memberId,
            @PageableDefault(size = 30) Pageable pageable) {
        return ResponseEntity.ok(
                activityLogService.getActivities(groupId, memberId, null, null, null, pageable));
    }

    @GetMapping("/work-logs")
    @PreAuthorize("hasRole('TEAM_LEAD') and @groupSecurityService.isOwner(#groupId, authentication)")
    @Operation(summary = "Fetch aggregated daily work logs for all members (TEAM_LEAD only)")
    public ResponseEntity<List<MemberWorkLogResponse>> getWorkLogs(
            @PathVariable String groupId,
            @RequestParam(required = false, defaultValue = "30") int days) {
        Instant since = Instant.now().minus(days, ChronoUnit.DAYS);
        return ResponseEntity.ok(activityLogService.getWorkLogs(groupId, since));
    }
}
