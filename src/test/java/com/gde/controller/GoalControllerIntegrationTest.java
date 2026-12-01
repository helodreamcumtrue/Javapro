package com.gde.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test") // uses target/test-goal_decomposition.db, never the real database
class GoalControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("POST /goal should submit goal and return 201 with decomposed tasks")
    void testSubmitGoalAtRoot() throws Exception {
        String jsonPayload = """
                {
                    "title": "Learn Web Development",
                    "difficulty": "medium"
                }
                """;

        mockMvc.perform(post("/goal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.goalId").isNumber())
                .andExpect(jsonPath("$.title", is("Learn Web Development")))
                .andExpect(jsonPath("$.difficulty", is("medium")))
                .andExpect(jsonPath("$.tasks", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.matchType", is("TOPIC")))
                .andExpect(jsonPath("$.tasks[0].description", is("Learn HTML")));
    }

    @Test
    @DisplayName("POST /api/goal should also work for API compatibility")
    void testSubmitGoalAtApiPrefix() throws Exception {
        String jsonPayload = """
                {
                    "title": "Build a Mobile App",
                    "difficulty": "easy"
                }
                """;

        mockMvc.perform(post("/api/goal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("Build a Mobile App")))
                .andExpect(jsonPath("$.matchType", is("TOPIC")));
    }

    @Test
    @DisplayName("GET /tasks/{goalId} should retrieve previously decomposed goal")
    void testGetTasksForGoal() throws Exception {
        // Create first
        String res = mockMvc.perform(post("/goal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Learn Python\",\"difficulty\":\"medium\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Extract goalId using simple regex
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"goalId\":(\\d+)").matcher(res);
        assertTrue(m.find(), "goalId should be present in response");
        String goalId = m.group(1);

        mockMvc.perform(get("/tasks/" + goalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalId", is(Integer.parseInt(goalId))))
                .andExpect(jsonPath("$.title", is("Learn Python")))
                .andExpect(jsonPath("$.tasks", hasSize(greaterThan(0))));
    }

    @Test
    @DisplayName("GET /goals should return list of all goals")
    void testGetAllGoals() throws Exception {
        mockMvc.perform(get("/goals"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("PATCH /tasks/{taskId}/toggle should invert task completed status")
    void testToggleTaskStatus() throws Exception {
        // Create a goal first to get a real task ID
        String res = mockMvc.perform(post("/goal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Learn Java\",\"difficulty\":\"medium\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"id\":(\\d+)").matcher(res);
        assertTrue(m.find(), "task id should be present");
        String taskId = m.group(1);

        // Toggle to true
        mockMvc.perform(patch("/tasks/" + taskId + "/toggle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId", is(Integer.parseInt(taskId))))
                .andExpect(jsonPath("$.completed", is(true)));

        // Toggle back to false
        mockMvc.perform(patch("/tasks/" + taskId + "/toggle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed", is(false)));
    }

    @Test
    @DisplayName("POST /goal with blank title should return 400 Bad Request")
    void testBlankGoalValidation() throws Exception {
        mockMvc.perform(post("/goal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"   \",\"difficulty\":\"medium\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("empty")));
    }

    @Test
    @DisplayName("POST /goal with depth='in-depth' should return granular multi-tier task children")
    void testSubmitGoalInDepth() throws Exception {
        String jsonPayload = """
                {
                    "title": "Machine Learning",
                    "difficulty": "medium",
                    "depth": "in-depth"
                }
                """;

        mockMvc.perform(post("/goal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.depth", is("in-depth")))
                .andExpect(jsonPath("$.totalSubtaskCount", greaterThan(0)))
                .andExpect(jsonPath("$.tasks[0].children", hasSize(greaterThan(0))));
    }

    @Test
    @DisplayName("POST /goal with depth='standard' should return high-level phases with empty children")
    void testSubmitGoalStandard() throws Exception {
        String jsonPayload = """
                {
                    "title": "Learn Python",
                    "difficulty": "medium",
                    "depth": "standard"
                }
                """;

        mockMvc.perform(post("/goal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.depth", is("standard")))
                .andExpect(jsonPath("$.totalSubtaskCount", is(0)))
                .andExpect(jsonPath("$.tasks[0].children", hasSize(0)));
    }

    // ------------------------------------------------------------------
    // Error handling: client mistakes must be 4xx, never 500
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Malformed JSON body should return 400, not 500")
    void testMalformedJson() throws Exception {
        mockMvc.perform(post("/goal").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("not valid JSON")));
    }

    @Test
    @DisplayName("Empty body should return 400")
    void testEmptyBody() throws Exception {
        mockMvc.perform(post("/goal").contentType(MediaType.APPLICATION_JSON).content(""))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Missing Content-Type should return 415")
    void testUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/goal").content("{\"title\":\"x\"}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    @DisplayName("Non-numeric ids should return 400 on GET, PATCH and DELETE")
    void testNonNumericIds() throws Exception {
        mockMvc.perform(get("/tasks/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("abc")));
        mockMvc.perform(patch("/tasks/abc/toggle")).andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/goals/abc")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Unknown ids should return 404")
    void testUnknownIds() throws Exception {
        mockMvc.perform(get("/tasks/999999")).andExpect(status().isNotFound());
        mockMvc.perform(patch("/tasks/999999/toggle")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/goals/999999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Unsupported HTTP method should return 405")
    void testMethodNotAllowed() throws Exception {
        mockMvc.perform(put("/goal").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\"}"))
                .andExpect(status().isMethodNotAllowed());
    }

    // ------------------------------------------------------------------
    // Input validation
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Invalid difficulty or depth values should return 400")
    void testInvalidEnums() throws Exception {
        mockMvc.perform(post("/goal").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Learn Python\",\"difficulty\":\"EXTREME\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Difficulty")));
        mockMvc.perform(post("/goal").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Learn Python\",\"depth\":\"banana\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Depth")));
    }

    @Test
    @DisplayName("Difficulty/depth are case-insensitive and null falls back to defaults")
    void testEnumNormalization() throws Exception {
        mockMvc.perform(post("/goal").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Learn Python\",\"difficulty\":\"HARD\",\"depth\":\"Standard\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.difficulty", is("hard")))
                .andExpect(jsonPath("$.depth", is("standard")));
        mockMvc.perform(post("/goal").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Learn Python\",\"difficulty\":null,\"depth\":null}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.difficulty", is("medium")))
                .andExpect(jsonPath("$.depth", is("in-depth")));
    }

    @Test
    @DisplayName("Titles longer than 200 characters should return 400")
    void testTitleTooLong() throws Exception {
        mockMvc.perform(post("/goal").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + "a".repeat(201) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("200")));
    }

    // ------------------------------------------------------------------
    // Tree behaviour: dependencies, completion cascade, delete
    // ------------------------------------------------------------------

    private final ObjectMapper om = new ObjectMapper();

    private JsonNode createGoal(String json) throws Exception {
        String body = mockMvc.perform(post("/goal").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return om.readTree(body);
    }

    @Test
    @DisplayName("Each sibling depends on the previous sibling's real database id")
    void testDependencyWiring() throws Exception {
        JsonNode goal = createGoal("{\"title\":\"Learn Web Development\"}");
        JsonNode tasks = goal.get("tasks");
        org.junit.jupiter.api.Assertions.assertTrue(tasks.get(0).get("dependsOnTaskId").isNull());
        org.junit.jupiter.api.Assertions.assertEquals(tasks.get(0).get("id").asLong(), tasks.get(1).get("dependsOnTaskId").asLong());
        JsonNode kids = tasks.get(0).get("children");
        org.junit.jupiter.api.Assertions.assertEquals(kids.get(0).get("id").asLong(), kids.get(1).get("dependsOnTaskId").asLong());
    }

    @Test
    @DisplayName("Ticking a phase ticks all its sub-steps; ticking all sub-steps completes the phase")
    void testCompletionCascade() throws Exception {
        JsonNode goal = createGoal("{\"title\":\"Learn Python\",\"depth\":\"in-depth\"}");
        long goalId = goal.get("goalId").asLong();
        JsonNode phase = goal.get("tasks").get(0);
        int childCount = phase.get("children").size();

        // Phase down -> children
        mockMvc.perform(patch("/tasks/" + phase.get("id").asLong() + "/toggle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed", is(true)))
                .andExpect(jsonPath("$.updated", hasSize(1 + childCount)));
        mockMvc.perform(get("/tasks/" + goalId))
                .andExpect(jsonPath("$.tasks[0].children[*].completed", everyItem(is(true))))
                .andExpect(jsonPath("$.completedTaskCount", is(1 + childCount)));

        // Un-ticking one child re-opens the phase
        long firstChild = phase.get("children").get(0).get("id").asLong();
        mockMvc.perform(patch("/tasks/" + firstChild + "/toggle"))
                .andExpect(jsonPath("$.completed", is(false)));
        mockMvc.perform(get("/tasks/" + goalId))
                .andExpect(jsonPath("$.tasks[0].completed", is(false)));

        // Re-ticking it completes the phase again (children -> parent)
        mockMvc.perform(patch("/tasks/" + firstChild + "/toggle"))
                .andExpect(jsonPath("$.updated", hasSize(2)));
        mockMvc.perform(get("/tasks/" + goalId))
                .andExpect(jsonPath("$.tasks[0].completed", is(true)));
    }

    @Test
    @DisplayName("Deleting a goal removes it and all of its tasks")
    void testDeleteRemovesTasks() throws Exception {
        JsonNode goal = createGoal("{\"title\":\"Learn Java\"}");
        long goalId = goal.get("goalId").asLong();
        long childId = goal.get("tasks").get(0).get("children").get(0).get("id").asLong();

        mockMvc.perform(delete("/goals/" + goalId)).andExpect(status().isOk());
        mockMvc.perform(get("/tasks/" + goalId)).andExpect(status().isNotFound());
        mockMvc.perform(patch("/tasks/" + childId + "/toggle")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /goals returns newest goals first")
    void testGoalsNewestFirst() throws Exception {
        createGoal("{\"title\":\"Order check one\"}");
        JsonNode second = createGoal("{\"title\":\"Order check two\"}");
        mockMvc.perform(get("/goals"))
                .andExpect(jsonPath("$[0].id", is(second.get("goalId").asInt())));
    }

    private static void assertTrue(boolean condition, String msg) {
        org.junit.jupiter.api.Assertions.assertTrue(condition, msg);
    }
}
