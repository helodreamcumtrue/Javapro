package com.gde.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Incoming JSON body for POST /api/goal
 * Example: { "title": "Learn Web Development", "difficulty": "medium", "depth": "in-depth" }
 */
public class GoalRequest {

    public static final int MAX_TITLE_LENGTH = 200;

    @NotBlank(message = "Goal title must not be empty")
    @Size(max = MAX_TITLE_LENGTH, message = "Goal title must be at most " + MAX_TITLE_LENGTH + " characters")
    private String title;

    /** easy | medium | hard  (defaults to "medium" if omitted or null) */
    @Pattern(regexp = "(?i)\\s*(easy|medium|hard)\\s*", message = "Difficulty must be one of: easy, medium, hard")
    private String difficulty = "medium";

    /** standard | in-depth (defaults to "in-depth" if omitted or null) */
    @Pattern(regexp = "(?i)\\s*(standard|in-depth)\\s*", message = "Depth must be one of: standard, in-depth")
    private String depth = "in-depth";

    public GoalRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getDepth() {
        return depth;
    }

    public void setDepth(String depth) {
        this.depth = depth;
    }
}
