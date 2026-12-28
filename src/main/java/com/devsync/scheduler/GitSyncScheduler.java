package com.devsync.scheduler;

import com.devsync.repository.GroupRepository;
import com.devsync.service.MergeConflictService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scheduled tasks for periodic background processing.
 *
 * Auto-prediction:
 * - Runs every N milliseconds (configured via devsync.prediction.interval-ms)
 * - Iterates all groups that have a repository URL
 * - Calls syncCommitsForGroup (Git fetch + commit indexing)
 * - Triggered by @Scheduled(fixedDelayString), so the next run starts
 * AFTER the current one completes (avoids overlapping runs)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class GitSyncScheduler {

    private final GroupRepository groupRepository;
    private final MergeConflictService mergeConflictService;

    /**
     * Sync commits for all groups with a configured repository.
     * fixedDelayString reads the configured interval from application.yml.
     * Initial delay of 60s gives the app time to fully start before first run.
     */
    @Scheduled(fixedDelayString = "${devsync.prediction.interval-ms:7200000}", initialDelay = 60_000)
    public void syncAllGroups() {
        List<String> groupIds = groupRepository.findByRepositoryUrlNotNull()
                .stream()
                .map(g -> g.getId())
                .toList();

        if (groupIds.isEmpty()) {
            log.debug("No groups with repository URLs to sync");
            return;
        }

        log.info("Scheduled Git sync for {} groups", groupIds.size());
        groupIds.forEach(groupId -> {
            try {
                mergeConflictService.syncCommitsForGroup(groupId);
            } catch (Exception e) {
                // Don't let one group failure abort the entire batch
                log.error("Failed to sync group {}: {}", groupId, e.getMessage());
            }
        });
    }
}
