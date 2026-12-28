package com.devsync.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class GenerateInviteRequest {

    /** Token validity in hours. Default: 48 hours. */
    @Min(value = 1, message = "TTL must be at least 1 hour")
    @Max(value = 720, message = "TTL must be at most 720 hours (30 days)")
    private int ttlHours = 48;

    /**
     * Maximum number of times this invite can be used.
     * -1 means unlimited.
     */
    private int maxUses = -1;
}
