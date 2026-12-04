package com.aryanmouli.taskflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long createProject(String name) throws Exception {
        String content = mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(content).get("id").asLong();
    }

    private long createTask(long projectId, String json) throws Exception {
        String content = mockMvc.perform(post("/api/projects/{id}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(content).get("id").asLong();
    }

    @Test
    void createTaskReturns201WithDefaults() throws Exception {
        long projectId = createProject("Defaults Project");
        mockMvc.perform(post("/api/projects/{id}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Write docs\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andExpect(jsonPath("$.title").value("Write docs"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());
    }

    @Test
    void createTaskWithExplicitFieldsReturns201() throws Exception {
        long projectId = createProject("Explicit Project");
        mockMvc.perform(post("/api/projects/{id}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Ship release\",\"details\":\"Tag and deploy\","
                                + "\"status\":\"IN_PROGRESS\",\"priority\":\"HIGH\",\"dueDate\":\"2026-12-20\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-20"));
    }

    @Test
    void createTaskUnderMissingProjectReturns404() throws Exception {
        mockMvc.perform(post("/api/projects/{id}/tasks", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Orphan task\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Project not found with id 999999"));
    }

    @Test
    void createTaskWithBlankTitleReturns400() throws Exception {
        long projectId = createProject("Validation Project");
        mockMvc.perform(post("/api/projects/{id}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void listTasksForProjectReturnsOnlyThatProjectsTasks() throws Exception {
        long projectA = createProject("Project A");
        long projectB = createProject("Project B");
        createTask(projectA, "{\"title\":\"A1\"}");
        createTask(projectA, "{\"title\":\"A2\"}");
        createTask(projectB, "{\"title\":\"B1\"}");

        mockMvc.perform(get("/api/projects/{id}/tasks", projectA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getTaskByIdReturns200() throws Exception {
        long projectId = createProject("Fetch Project");
        long taskId = createTask(projectId, "{\"title\":\"Fetch me\"}");
        mockMvc.perform(get("/api/projects/{pid}/tasks/{tid}", projectId, taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("Fetch me"));
    }

    @Test
    void getTaskUnderWrongProjectReturns404() throws Exception {
        long projectA = createProject("Owner Project");
        long projectB = createProject("Other Project");
        long taskId = createTask(projectA, "{\"title\":\"Belongs to A\"}");
        mockMvc.perform(get("/api/projects/{pid}/tasks/{tid}", projectB, taskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchTasksFilterByStatus() throws Exception {
        long projectId = createProject("Status Filter Project");
        createTask(projectId, "{\"title\":\"T1\",\"status\":\"TODO\"}");
        createTask(projectId, "{\"title\":\"T2\",\"status\":\"DONE\"}");
        createTask(projectId, "{\"title\":\"T3\",\"status\":\"DONE\"}");

        mockMvc.perform(get("/api/tasks")
                        .param("projectId", String.valueOf(projectId))
                        .param("status", "DONE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void searchTasksFilterByPriority() throws Exception {
        long projectId = createProject("Priority Filter Project");
        createTask(projectId, "{\"title\":\"P1\",\"priority\":\"HIGH\"}");
        createTask(projectId, "{\"title\":\"P2\",\"priority\":\"LOW\"}");
        createTask(projectId, "{\"title\":\"P3\",\"priority\":\"HIGH\"}");

        mockMvc.perform(get("/api/tasks")
                        .param("projectId", String.valueOf(projectId))
                        .param("priority", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void searchTasksFilterByProjectId() throws Exception {
        long projectA = createProject("Filter A");
        long projectB = createProject("Filter B");
        createTask(projectA, "{\"title\":\"Only A\"}");
        createTask(projectB, "{\"title\":\"Only B\"}");

        mockMvc.perform(get("/api/tasks").param("projectId", String.valueOf(projectB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Only B"));
    }

    @Test
    void searchTasksWithInvalidStatusReturns400() throws Exception {
        mockMvc.perform(get("/api/tasks").param("status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchStatusTransitionsTaskThroughWorkflow() throws Exception {
        long projectId = createProject("Workflow Project");
        long taskId = createTask(projectId, "{\"title\":\"Move me\"}");

        mockMvc.perform(patch("/api/projects/{pid}/tasks/{tid}/status", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/projects/{pid}/tasks/{tid}/status", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void patchStatusWithoutStatusReturns400() throws Exception {
        long projectId = createProject("Patch Validation Project");
        long taskId = createTask(projectId, "{\"title\":\"No status\"}");
        mockMvc.perform(patch("/api/projects/{pid}/tasks/{tid}/status", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.status").exists());
    }

    @Test
    void patchStatusOnMissingTaskReturns404() throws Exception {
        long projectId = createProject("Patch Missing Project");
        mockMvc.perform(patch("/api/projects/{pid}/tasks/{tid}/status", projectId, 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateTaskReturns200WithNewValues() throws Exception {
        long projectId = createProject("Update Project");
        long taskId = createTask(projectId, "{\"title\":\"Before\"}");
        mockMvc.perform(put("/api/projects/{pid}/tasks/{tid}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"After\",\"details\":\"changed\",\"status\":\"IN_PROGRESS\","
                                + "\"priority\":\"LOW\",\"dueDate\":\"2027-01-15\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("After"))
                .andExpect(jsonPath("$.details").value("changed"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priority").value("LOW"))
                .andExpect(jsonPath("$.dueDate").value("2027-01-15"));
    }

    @Test
    void deleteTaskReturns204AndTaskIsGone() throws Exception {
        long projectId = createProject("Delete Task Project");
        long taskId = createTask(projectId, "{\"title\":\"Delete me\"}");

        mockMvc.perform(delete("/api/projects/{pid}/tasks/{tid}", projectId, taskId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/projects/{pid}/tasks/{tid}", projectId, taskId))
                .andExpect(status().isNotFound());
    }
}
