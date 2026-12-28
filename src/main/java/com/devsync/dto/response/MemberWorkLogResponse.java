package com.devsync.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
public class MemberWorkLogResponse {
    private String userId;
    private String username;
    private LocalDate date;
    private Instant firstActivityAt;
    private Instant lastActivityAt;
    private long activeMinutes;
}
