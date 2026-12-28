package com.devsync.service.impl;

import com.devsync.domain.entity.FileActivityLog;
import com.devsync.domain.entity.Group;
import com.devsync.domain.entity.User;
import com.devsync.dto.request.LogActivityRequest;
import com.devsync.dto.response.ActivityLogResponse;
import com.devsync.dto.response.MemberWorkLogResponse;
import com.devsync.exception.ResourceNotFoundException;
import com.devsync.repository.FileActivityLogRepository;
import com.devsync.repository.GroupRepository;
import com.devsync.repository.UserRepository;
import com.devsync.service.ActivityLogService;
import com.devsync.websocket.ActivityBroadcaster;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityLogServiceImpl implements ActivityLogService {

    private final FileActivityLogRepository logRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final ActivityBroadcaster broadcaster;
    private final MongoTemplate mongoTemplate;

    @Override
    public FileActivityLog logActivity(String groupId, String userId, LogActivityRequest request) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", groupId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        FileActivityLog entry = FileActivityLog.builder()
                .groupId(groupId)
                .userId(userId)
                .username(user.getUsername())
                .fileName(request.getFileName())
                .filePath(request.getFilePath())
                .activityNote(request.getActivityNote())
                .branchName(request.getBranchName())
                .loggedAt(Instant.now())
                .build();

        FileActivityLog saved = logRepository.save(entry);
        log.debug("Activity logged: {} by {} in group {}", request.getFileName(), user.getUsername(), groupId);

        // Non-blocking WebSocket broadcast
        broadcastAsync(groupId, saved);

        return saved;
    }

    @Override
    public Page<ActivityLogResponse> getActivities(String groupId, String userId,
            String branch, Instant from, Instant to,
            Pageable pageable) {
        // Dynamic query using MongoTemplate (Spring Data derived methods don't support
        // optional params well)
        Criteria criteria = Criteria.where("group_id").is(groupId);

        if (userId != null)
            criteria = criteria.and("user_id").is(userId);
        if (branch != null)
            criteria = criteria.and("branch_name").is(branch);
        if (from != null)
            criteria = criteria.and("logged_at").gte(from);
        if (to != null)
            criteria = criteria.and("logged_at").lte(to);

        Query query = new Query(criteria).with(pageable);
        List<FileActivityLog> logs = mongoTemplate.find(query, FileActivityLog.class);

        // Map domain entities to response DTOs before constructing the Page
        List<ActivityLogResponse> responses = logs.stream().map(this::toResponse).toList();
        return PageableExecutionUtils.getPage(
                responses, pageable,
                () -> mongoTemplate.count(Query.of(query).limit(-1).skip(-1), FileActivityLog.class));
    }

    @Override
    public List<MemberWorkLogResponse> getWorkLogs(String groupId, Instant since) {
        Criteria criteria = Criteria.where("group_id").is(groupId);
        if (since != null) {
            criteria = criteria.and("logged_at").gte(since);
        }

        Query query = new Query(criteria);
        List<FileActivityLog> rawLogs = mongoTemplate.find(query, FileActivityLog.class);

        // Group by user and then by local date
        Map<String, Map<LocalDate, List<FileActivityLog>>> groupedLogs = rawLogs.stream()
                .collect(Collectors.groupingBy(
                        FileActivityLog::getUserId,
                        Collectors.groupingBy(log -> log.getLoggedAt().atZone(ZoneId.systemDefault()).toLocalDate())));

        List<MemberWorkLogResponse> workLogs = new ArrayList<>();

        groupedLogs.forEach((userId, dateMap) -> {
            dateMap.forEach((date, dailyLogs) -> {
                if (dailyLogs.isEmpty())
                    return;

                String username = dailyLogs.get(0).getUsername();

                dailyLogs.sort(Comparator.comparing(FileActivityLog::getLoggedAt));
                Instant first = dailyLogs.get(0).getLoggedAt();
                Instant last = dailyLogs.get(dailyLogs.size() - 1).getLoggedAt();

                // If they only did one thing, give them a baseline of 15 minutes of "work"
                long minutes = ChronoUnit.MINUTES.between(first, last);
                if (minutes < 15) {
                    minutes = 15;
                }

                workLogs.add(MemberWorkLogResponse.builder()
                        .userId(userId)
                        .username(username)
                        .date(date)
                        .firstActivityAt(first)
                        .lastActivityAt(last)
                        .activeMinutes(minutes)
                        .build());
            });
        });

        // Return sorted by date descending, then name
        workLogs.sort(Comparator.comparing(MemberWorkLogResponse::getDate).reversed()
                .thenComparing(MemberWorkLogResponse::getUsername));

        return workLogs;
    }

    @Override
    public ActivityLogResponse toResponse(FileActivityLog log) {
        return ActivityLogResponse.builder()
                .id(log.getId())
                .userId(log.getUserId())
                .username(log.getUsername())
                .groupId(log.getGroupId())
                .fileName(log.getFileName())
                .filePath(log.getFilePath())
                .activityNote(log.getActivityNote())
                .branchName(log.getBranchName())
                .loggedAt(log.getLoggedAt())
                .build();
    }

    @Async("appTaskExecutor")
    public void broadcastAsync(String groupId, FileActivityLog log) {
        broadcaster.broadcastActivity(groupId, log);
    }
}
