package com.aryanmouli.taskflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long createProject(String name) throws Exception {
        String content = mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"description\":\"desc\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(content).get("id").asLong();
    }

    private long createTask(long projectId, String title, String status) throws Exception {
        String content = mockMvc.perform(post("/api/projects/{id}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"status\":\"" + status + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(content).get("id").asLong();
    }

    @Test
    void createProjectReturns201WithBody() throws Exception {
        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Billing Platform\",\"description\":\"Invoices and payments\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Billing Platform"))
                .andExpect(jsonPath("$.description").value("Invoices and payments"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void createProjectWithBlankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"description\":\"no name\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void createProjectWithTooLongNameReturns400() throws Exception {
        String longName = "x".repeat(101);
        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + longName + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void getProjectByIdReturns200() throws Exception {
        long id = createProject("Data Pipeline");
        mockMvc.perform(get("/api/projects/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Data Pipeline"));
    }

    @Test
    void getMissingProjectReturns404WithErrorBody() throws Exception {
        mockMvc.perform(get("/api/projects/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Project not found with id 999999"))
                .andExpect(jsonPath("$.path").value("/api/projects/999999"));
    }

    @Test
    void listProjectsReturnsSeededProjects() throws Exception {
        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(2)));
    }

    @Test
    void updateProjectReturns200WithNewValues() throws Exception {
        long id = createProject("Old Name");
        mockMvc.perform(put("/api/projects/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New Name\",\"description\":\"updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New Name"))
                .andExpect(jsonPath("$.description").value("updated"));
    }

    @Test
    void updateMissingProjectReturns404() throws Exception {
        mockMvc.perform(put("/api/projects/{id}", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Nope\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteProjectReturns204AndProjectIsGone() throws Exception {
        long id = createProject("To Delete");
        mockMvc.perform(delete("/api/projects/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/projects/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteProjectAlsoDeletesItsTasks() throws Exception {
        long projectId = createProject("Cascade Project");
        createTask(projectId, "Task one", "TODO");
        createTask(projectId, "Task two", "DONE");

        mockMvc.perform(delete("/api/projects/{id}", projectId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tasks").param("projectId", String.valueOf(projectId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void summaryReturnsCountsByStatus() throws Exception {
        long projectId = createProject("Summary Project");
        createTask(projectId, "A", "TODO");
        createTask(projectId, "B", "TODO");
        createTask(projectId, "C", "IN_PROGRESS");
        createTask(projectId, "D", "DONE");

        mockMvc.perform(get("/api/projects/{id}/summary", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andExpect(jsonPath("$.projectName").value("Summary Project"))
                .andExpect(jsonPath("$.totalTasks").value(4))
                .andExpect(jsonPath("$.todo").value(2))
                .andExpect(jsonPath("$.inProgress").value(1))
                .andExpect(jsonPath("$.done").value(1));
    }

    @Test
    void summaryForMissingProjectReturns404() throws Exception {
        mockMvc.perform(get("/api/projects/{id}/summary", 999999))
                .andExpect(status().isNotFound());
    }
}
