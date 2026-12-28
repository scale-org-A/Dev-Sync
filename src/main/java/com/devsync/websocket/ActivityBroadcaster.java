package com.devsync.websocket;

import com.devsync.domain.entity.FileActivityLog;
import com.devsync.domain.entity.MergeConflictPrediction;
import com.devsync.dto.response.ActivityLogResponse;
import com.devsync.dto.response.MergeConflictResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Broadcasts real-time events to WebSocket subscribers via STOMP topics.
 * All methods are intentionally void — fire-and-forget semantics.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ActivityBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    /** Pushes a new file activity log to all group subscribers */
    public void broadcastActivity(String groupId, FileActivityLog activityLog) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "ACTIVITY_LOGGED");
            payload.put("payload", Map.of(
                    "id", activityLog.getId(),
                    "userId", activityLog.getUserId(),
                    "username", activityLog.getUsername(),
                    "fileName", activityLog.getFileName(),
                    "activityNote", activityLog.getActivityNote(),
                    "branchName", activityLog.getBranchName() != null ? activityLog.getBranchName() : "",
                    "loggedAt", activityLog.getLoggedAt().toString()));
            messagingTemplate.convertAndSend("/topic/groups/" + groupId + "/activities", payload);
            log.debug("Broadcast activity to /topic/groups/{}/activities", groupId);
        } catch (Exception e) {
            log.warn("Failed to broadcast activity: {}", e.getMessage());
        }
    }

    /** Notifies group subscribers that a member has been approved */
    public void broadcastMemberApproved(String groupId, String userId, String username) {
        try {
            messagingTemplate.convertAndSend("/topic/groups/" + groupId + "/members",
                    Map.of("type", "MEMBER_APPROVED", "userId", userId, "username", username));
        } catch (Exception e) {
            log.warn("Failed to broadcast member approval: {}", e.getMessage());
        }
    }

    /** Notifies group subscribers of a new merge conflict prediction */
    public void broadcastPrediction(String groupId, MergeConflictPrediction prediction) {
        try {
            messagingTemplate.convertAndSend("/topic/groups/" + groupId + "/predictions",
                    Map.of("type", "PREDICTION_READY",
                            "sourceBranch", prediction.getSourceBranch(),
                            "targetBranch", prediction.getTargetBranch(),
                            "severity", prediction.getSeverity().name(),
                            "probability", prediction.getConflictProbability()));
        } catch (Exception e) {
            log.warn("Failed to broadcast prediction: {}", e.getMessage());
        }
    }
}
