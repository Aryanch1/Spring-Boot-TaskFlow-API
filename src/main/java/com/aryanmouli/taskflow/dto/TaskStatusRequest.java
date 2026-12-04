package com.aryanmouli.taskflow.dto;

import com.aryanmouli.taskflow.model.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record TaskStatusRequest(
        @NotNull(message = "status is required")
        TaskStatus status
) {
}
