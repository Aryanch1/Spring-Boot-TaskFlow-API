package com.aryanmouli.taskflow.service;

import com.aryanmouli.taskflow.dto.ProjectRequest;
import com.aryanmouli.taskflow.dto.ProjectSummaryResponse;
import com.aryanmouli.taskflow.exception.ResourceNotFoundException;
import com.aryanmouli.taskflow.model.Project;
import com.aryanmouli.taskflow.model.TaskStatus;
import com.aryanmouli.taskflow.repository.ProjectRepository;
import com.aryanmouli.taskflow.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    public ProjectService(ProjectRepository projectRepository, TaskRepository taskRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    public Project createProject(ProjectRequest request) {
        Project project = new Project(request.name(), request.description());
        return projectRepository.save(project);
    }

    @Transactional(readOnly = true)
    public List<Project> listProjects() {
        return projectRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Project getProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id " + id));
    }

    public Project updateProject(Long id, ProjectRequest request) {
        Project project = getProject(id);
        project.setName(request.name());
        project.setDescription(request.description());
        return projectRepository.save(project);
    }

    /**
     * Deletes the project together with all of its tasks. The tasks are
     * removed explicitly here (the cascade mapping on Project.tasks is a
     * second safety net), so the rule holds regardless of how the project
     * entity was loaded.
     */
    public void deleteProject(Long id) {
        Project project = getProject(id);
        taskRepository.deleteByProjectId(project.getId());
        projectRepository.delete(project);
    }

    @Transactional(readOnly = true)
    public ProjectSummaryResponse getSummary(Long projectId) {
        Project project = getProject(projectId);
        long todo = taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.TODO);
        long inProgress = taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.IN_PROGRESS);
        long done = taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.DONE);
        return new ProjectSummaryResponse(
                project.getId(),
                project.getName(),
                todo + inProgress + done,
                todo,
                inProgress,
                done
        );
    }
}
