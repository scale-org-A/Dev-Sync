package com.devsync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LogActivityRequest {

    @NotBlank(message = "File name is required")
    @Size(max = 255, message = "File name too long")
    private String fileName;

    @NotBlank(message = "File path is required")
    @Size(max = 500, message = "File path too long")
    private String filePath;

    @NotBlank(message = "Activity note is required")
    @Size(min = 5, max = 2000, message = "Activity note must be 5–2000 characters")
    private String activityNote;

    @Size(max = 100, message = "Branch name too long")
    private String branchName;
}
