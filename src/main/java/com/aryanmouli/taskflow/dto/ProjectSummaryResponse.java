package com.aryanmouli.taskflow.dto;

public record ProjectSummaryResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        long todo,
        long inProgress,
        long done
) {
}
