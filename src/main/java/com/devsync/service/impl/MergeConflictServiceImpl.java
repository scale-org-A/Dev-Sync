package com.devsync.service.impl;

import com.devsync.domain.entity.Branch;
import com.devsync.domain.entity.CommitLog;
import com.devsync.domain.entity.Group;
import com.devsync.domain.entity.MergeConflictPrediction;
import com.devsync.dto.response.MergeConflictResponse;
import com.devsync.exception.GitOperationException;
import com.devsync.exception.ResourceNotFoundException;
import com.devsync.git.JGitClient;
import com.devsync.git.MergeConflictPredictor;
import com.devsync.repository.*;
import com.devsync.service.MergeConflictService;
import com.devsync.websocket.ActivityBroadcaster;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.lib.Repository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MergeConflictServiceImpl implements MergeConflictService {

    private final MergeConflictPredictionRepository predictionRepo;
    private final GroupRepository groupRepo;
    private final BranchRepository branchRepo;
    private final CommitLogRepository commitLogRepo;
    private final UserRepository userRepo;
    private final JGitClient gitClient;
    private final MergeConflictPredictor predictor;
    private final ActivityBroadcaster broadcaster;

    @Value("${devsync.git.repos-base-path}")
    private String reposBasePath;

    @Override
    @Async("gitTaskExecutor")
    public CompletableFuture<MergeConflictPrediction> predict(String groupId,
            String sourceBranch,
            String targetBranch) {
        Group group = groupRepo.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId));

        if (group.getRepositoryUrl() == null) {
            throw new GitOperationException("Group has no repository URL configured");
        }

        String localPath = reposBasePath + "/" + groupId;

        try {
            Repository repo = gitClient.openOrClone(group.getRepositoryUrl(), localPath);
            MergeConflictPredictor.PredictionResult result = predictor.predict(repo, sourceBranch, targetBranch);

            MergeConflictPrediction entity = MergeConflictPrediction.builder()
                    .groupId(groupId)
                    .sourceBranch(sourceBranch)
                    .targetBranch(targetBranch)
                    .conflictProbability(result.getConflictProbability())
                    .severity(result.getSeverity())
                    .overlappingFiles(result.getFileOverlaps())
                    .recommendation(result.getRecommendation())
                    .predictedAt(Instant.now())
                    .build();

            MergeConflictPrediction saved = predictionRepo.save(entity);
            broadcaster.broadcastPrediction(groupId, saved);
            return CompletableFuture.completedFuture(saved);

        } catch (Exception e) {
            log.error("Prediction failed for group {} [{} → {}]", groupId, sourceBranch, targetBranch, e);
            throw new GitOperationException("Prediction failed: " + e.getMessage(), e);
        }
    }

    @Override
    public Page<MergeConflictResponse> getPredictions(String groupId, Pageable pageable) {
        return predictionRepo.findByGroupId(groupId, pageable).map(this::toResponse);
    }

    @Override
    public void syncCommitsForGroup(String groupId) {
        Group group = groupRepo.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId));
        if (group.getRepositoryUrl() == null)
            return;

        String localPath = reposBasePath + "/" + groupId;
        Repository repo = gitClient.openOrClone(group.getRepositoryUrl(), localPath);

        // Sync branches from remote
        List<String> remoteBranches = gitClient.listRemoteBranches(repo);
        for (String branchName : remoteBranches) {
            branchRepo.findByGroupIdAndBranchName(groupId, branchName).orElseGet(() -> {
                Branch b = Branch.builder()
                        .groupId(groupId)
                        .branchName(branchName)
                        .lastUpdated(Instant.now())
                        .build();
                return branchRepo.save(b);
            });

            // Sync commit logs (up to 100 per branch)
            List<JGitClient.CommitInfo> commits = gitClient.getCommitLog(repo, branchName, 100);
            for (JGitClient.CommitInfo ci : commits) {
                if (!commitLogRepo.existsByGroupIdAndCommitHash(groupId, ci.getHash())) {
                    // Try to match author to a registered user
                    String userId = userRepo.findByEmail(ci.getAuthorEmail())
                            .map(u -> u.getId()).orElse(null);

                    commitLogRepo.save(CommitLog.builder()
                            .groupId(groupId)
                            .userId(userId)
                            .commitHash(ci.getHash())
                            .shortMessage(ci.getShortMessage())
                            .authorName(ci.getAuthorName())
                            .authorEmail(ci.getAuthorEmail())
                            .branchName(branchName)
                            .committedAt(ci.getCommittedAt())
                            .syncedAt(Instant.now())
                            .build());
                }
            }
        }
        log.info("Commit sync complete for group {} ({} branches)", groupId, remoteBranches.size());
    }

    @Override
    public MergeConflictResponse toResponse(MergeConflictPrediction p) {
        List<MergeConflictResponse.FileOverlapResponse> overlaps = p.getOverlappingFiles() == null ? List.of()
                : p.getOverlappingFiles().stream()
                        .map(fo -> MergeConflictResponse.FileOverlapResponse.builder()
                                .filePath(fo.getFilePath())
                                .overlapPercent(fo.getOverlapPercent())
                                .build())
                        .collect(Collectors.toList());

        return MergeConflictResponse.builder()
                .id(p.getId())
                .groupId(p.getGroupId())
                .sourceBranch(p.getSourceBranch())
                .targetBranch(p.getTargetBranch())
                .conflictProbability(p.getConflictProbability())
                .severity(p.getSeverity())
                .overlappingFiles(overlaps)
                .recommendation(p.getRecommendation())
                .predictedAt(p.getPredictedAt())
                .build();
    }
}
