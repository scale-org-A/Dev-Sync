package com.devsync.service;

import com.devsync.domain.entity.FileActivityLog;
import com.devsync.dto.request.LogActivityRequest;
import com.devsync.dto.response.ActivityLogResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

public interface ActivityLogService {
    FileActivityLog logActivity(String groupId, String userId, LogActivityRequest request);

    Page<ActivityLogResponse> getActivities(String groupId, String userId, String branch,
            Instant from, Instant to, Pageable pageable);

    List<com.devsync.dto.response.MemberWorkLogResponse> getWorkLogs(String groupId, Instant since);

    ActivityLogResponse toResponse(FileActivityLog log);
}
