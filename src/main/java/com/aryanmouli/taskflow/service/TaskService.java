package com.aryanmouli.taskflow.service;

import com.aryanmouli.taskflow.dto.TaskRequest;
import com.aryanmouli.taskflow.exception.ResourceNotFoundException;
import com.aryanmouli.taskflow.model.Project;
import com.aryanmouli.taskflow.model.Task;
import com.aryanmouli.taskflow.model.TaskPriority;
import com.aryanmouli.taskflow.model.TaskStatus;
import com.aryanmouli.taskflow.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectService projectService;

    public TaskService(TaskRepository taskRepository, ProjectService projectService) {
        this.taskRepository = taskRepository;
        this.projectService = projectService;
    }

    /**
     * Business rule: a task can only be created under a project that exists.
     * ProjectService.getProject throws ResourceNotFoundException (404) otherwise.
     */
    public Task createTask(Long projectId, TaskRequest request) {
        Project project = projectService.getProject(projectId);
        Task task = new Task(
                project,
                request.title(),
                request.details(),
                request.statusOrDefault(),
                request.priorityOrDefault(),
                request.dueDate()
        );
        return taskRepository.save(task);
    }

    @Transactional(readOnly = true)
    public List<Task> listTasksForProject(Long projectId) {
        projectService.getProject(projectId);
        return taskRepository.findByProjectId(projectId);
    }

    @Transactional(readOnly = true)
    public Task getTask(Long projectId, Long taskId) {
        projectService.getProject(projectId);
        return taskRepository.findById(taskId)
                .filter(task -> task.getProject().getId().equals(projectId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Task not found with id " + taskId + " in project " + projectId));
    }

    public Task updateTask(Long projectId, Long taskId, TaskRequest request) {
        Task task = getTask(projectId, taskId);
        task.setTitle(request.title());
        task.setDetails(request.details());
        task.setStatus(request.statusOrDefault());
        task.setPriority(request.priorityOrDefault());
        task.setDueDate(request.dueDate());
        return taskRepository.save(task);
    }

    public Task changeStatus(Long projectId, Long taskId, TaskStatus status) {
        Task task = getTask(projectId, taskId);
        task.setStatus(status);
        return taskRepository.save(task);
    }

    public void deleteTask(Long projectId, Long taskId) {
        Task task = getTask(projectId, taskId);
        taskRepository.delete(task);
    }

    @Transactional(readOnly = true)
    public List<Task> searchTasks(TaskStatus status, TaskPriority priority, Long projectId) {
        return taskRepository.findWithFilters(status, priority, projectId);
    }
}
