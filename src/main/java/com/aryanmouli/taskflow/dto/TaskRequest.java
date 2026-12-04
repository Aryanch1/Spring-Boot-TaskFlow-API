package com.aryanmouli.taskflow.dto;

import com.aryanmouli.taskflow.model.TaskPriority;
import com.aryanmouli.taskflow.model.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaskRequest(
        @NotBlank(message = "title is required")
        @Size(max = 150, message = "title must be at most 150 characters")
        String title,

        @Size(max = 1000, message = "details must be at most 1000 characters")
        String details,

        TaskStatus status,

        TaskPriority priority,

        LocalDate dueDate
) {
    public TaskStatus statusOrDefault() {
        return status == null ? TaskStatus.TODO : status;
    }

    public TaskPriority priorityOrDefault() {
        return priority == null ? TaskPriority.MEDIUM : priority;
    }
}
