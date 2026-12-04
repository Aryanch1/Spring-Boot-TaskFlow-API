package com.aryanmouli.taskflow.controller;

import com.aryanmouli.taskflow.dto.TaskRequest;
import com.aryanmouli.taskflow.dto.TaskResponse;
import com.aryanmouli.taskflow.dto.TaskStatusRequest;
import com.aryanmouli.taskflow.model.TaskPriority;
import com.aryanmouli.taskflow.model.TaskStatus;
import com.aryanmouli.taskflow.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> createTask(@PathVariable Long projectId,
                                                     @Valid @RequestBody TaskRequest request) {
        TaskResponse response = TaskResponse.fromEntity(taskService.createTask(projectId, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/projects/{projectId}/tasks")
    public List<TaskResponse> listTasksForProject(@PathVariable Long projectId) {
        return taskService.listTasksForProject(projectId).stream()
                .map(TaskResponse::fromEntity)
                .toList();
    }

    @GetMapping("/projects/{projectId}/tasks/{taskId}")
    public TaskResponse getTask(@PathVariable Long projectId, @PathVariable Long taskId) {
        return TaskResponse.fromEntity(taskService.getTask(projectId, taskId));
    }

    @PutMapping("/projects/{projectId}/tasks/{taskId}")
    public TaskResponse updateTask(@PathVariable Long projectId, @PathVariable Long taskId,
                                   @Valid @RequestBody TaskRequest request) {
        return TaskResponse.fromEntity(taskService.updateTask(projectId, taskId, request));
    }

    @PatchMapping("/projects/{projectId}/tasks/{taskId}/status")
    public TaskResponse changeStatus(@PathVariable Long projectId, @PathVariable Long taskId,
                                     @Valid @RequestBody TaskStatusRequest request) {
        return TaskResponse.fromEntity(taskService.changeStatus(projectId, taskId, request.status()));
    }

    @DeleteMapping("/projects/{projectId}/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long projectId, @PathVariable Long taskId) {
        taskService.deleteTask(projectId, taskId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tasks")
    public List<TaskResponse> searchTasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long projectId) {
        return taskService.searchTasks(status, priority, projectId).stream()
                .map(TaskResponse::fromEntity)
                .toList();
    }
}
