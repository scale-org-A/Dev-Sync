package com.devsync.controller;

import com.devsync.domain.entity.Branch;
import com.devsync.dto.request.PredictMergeRequest;
import com.devsync.dto.response.CommitLogResponse;
import com.devsync.dto.response.MergeConflictResponse;
import com.devsync.repository.CommitLogRepository;
import com.devsync.repository.BranchRepository;
import com.devsync.service.MergeConflictService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups/{groupId}")
@RequiredArgsConstructor
@Tag(name = "Git & Merge", description = "Git operations and conflict prediction")
@SecurityRequirement(name = "bearerAuth")
public class GitController {

    private final MergeConflictService mergeConflictService;
    private final CommitLogRepository commitLogRepository;
    private final BranchRepository branchRepository;

    @PostMapping("/git/sync")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Trigger commit sync from remote Git repository")
    public ResponseEntity<Map<String, String>> syncCommits(@PathVariable String groupId) {
        mergeConflictService.syncCommitsForGroup(groupId);
        return ResponseEntity.accepted().body(Map.of("message", "Commit sync completed"));
    }

    @GetMapping("/git/commits")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Paginated commit history for the group's repository")
    public ResponseEntity<Page<CommitLogResponse>> getCommits(
            @PathVariable String groupId,
            @RequestParam(required = false) String branch,
            @PageableDefault(size = 30) Pageable pageable) {

        Page<CommitLogResponse> commits = (branch != null
                ? commitLogRepository.findByGroupIdAndBranchName(groupId, branch, pageable)
                : commitLogRepository.findByGroupId(groupId, pageable))
                .map(c -> CommitLogResponse.builder()
                        .id(c.getId())
                        .userId(c.getUserId())
                        .groupId(c.getGroupId())
                        .commitHash(c.getCommitHash())
                        .shortMessage(c.getShortMessage())
                        .authorName(c.getAuthorName())
                        .authorEmail(c.getAuthorEmail())
                        .branchName(c.getBranchName())
                        .committedAt(c.getCommittedAt())
                        .syncedAt(c.getSyncedAt())
                        .build());
        return ResponseEntity.ok(commits);
    }

    @GetMapping("/git/branches")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "List synced branches for the group's repository")
    public ResponseEntity<List<Branch>> getBranches(@PathVariable String groupId) {
        return ResponseEntity.ok(branchRepository.findByGroupId(groupId));
    }

    @PostMapping("/predictions/analyze")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "Analyze merge conflict risk between two branches (async)")
    public ResponseEntity<Map<String, String>> analyzeMergeConflict(
            @PathVariable String groupId,
            @Valid @RequestBody PredictMergeRequest request) {
        mergeConflictService.predict(groupId, request.getSourceBranch(), request.getTargetBranch());
        return ResponseEntity.accepted().body(
                Map.of("message",
                        "Analysis started. Results will be available shortly via WebSocket or /predictions endpoint."));
    }

    @GetMapping("/predictions")
    @PreAuthorize("@groupSecurityService.isOwnerOrApprovedMember(#groupId, authentication)")
    @Operation(summary = "List past merge conflict predictions for a group")
    public ResponseEntity<Page<MergeConflictResponse>> getPredictions(
            @PathVariable String groupId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(mergeConflictService.getPredictions(groupId, pageable));
    }
}
