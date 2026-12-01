package com.gde.controller;

import com.gde.dto.GoalRequest;
import com.gde.dto.GoalResponse;
import com.gde.model.Goal;
import com.gde.model.Task;
import com.gde.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST API for the Goal Decomposition Engine. Every endpoint is reachable at both
 * the root path and the /api prefix.
 *
 *   POST   /goal                 -> submit a goal, get back the decomposed task tree
 *   GET    /tasks/{goalId}       -> fetch the decomposed tasks for an existing goal
 *   GET    /goals                -> list all previously submitted goals (newest first)
 *   PATCH  /tasks/{taskId}/toggle-> flip a task's completed flag (cascades to sub-steps/parents)
 *   DELETE /goals/{goalId}       -> delete a goal and all its tasks
 *
 * Error responses are produced by {@link GlobalExceptionHandler}.
 */
@RestController
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @PostMapping({"/goal", "/api/goal"})
    public ResponseEntity<GoalResponse> submitGoal(@Valid @RequestBody GoalRequest request) {
        GoalResponse response = goalService.createGoalAndDecompose(
                request.getTitle(),
                request.getDifficulty(),
                request.getDepth()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping({"/tasks/{goalId}", "/api/tasks/{goalId}"})
    public ResponseEntity<GoalResponse> getTasks(@PathVariable Long goalId) {
        return ResponseEntity.ok(goalService.getGoalWithTasks(goalId));
    }

    @GetMapping({"/goals", "/api/goals"})
    public ResponseEntity<List<Goal>> getAllGoals() {
        return ResponseEntity.ok(goalService.getAllGoals());
    }

    /**
     * Response: { "taskId": 12, "completed": true,
     *             "updated": [ {"taskId": 12, "completed": true}, {"taskId": 13, ...}, ... ] }
     * "updated" lists every task whose state changed (the task itself, its sub-steps,
     * and any parent phase that became complete/incomplete as a result).
     */
    @PatchMapping({"/tasks/{taskId}/toggle", "/api/tasks/{taskId}/toggle"})
    public ResponseEntity<Map<String, Object>> toggleTask(@PathVariable Long taskId) {
        List<Task> changed = goalService.toggleTask(taskId);
        Task target = changed.get(0);

        List<Map<String, Object>> updated = changed.stream()
                .map(t -> Map.<String, Object>of("taskId", t.getId(), "completed", t.isCompleted()))
                .toList();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("taskId", target.getId());
        body.put("completed", target.isCompleted());
        body.put("updated", updated);
        return ResponseEntity.ok(body);
    }

    @DeleteMapping({"/goals/{goalId}", "/api/goals/{goalId}"})
    public ResponseEntity<Map<String, String>> deleteGoal(@PathVariable Long goalId) {
        goalService.deleteGoal(goalId);
        return ResponseEntity.ok(Map.of("message", "Goal " + goalId + " deleted successfully"));
    }
}
