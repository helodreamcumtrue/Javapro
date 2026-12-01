package com.gde.service;

import com.gde.dto.GoalResponse;
import com.gde.dto.TaskNode;
import com.gde.model.Goal;
import com.gde.model.Task;
import com.gde.repository.GoalRepository;
import com.gde.repository.TaskRepository;
import com.gde.service.DecompositionService.TaskBuildResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Orchestrates: Goal creation -> rule-based decomposition -> persistence -> tree response.
 */
@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final TaskRepository taskRepository;
    private final DecompositionService decompositionService;

    public GoalService(GoalRepository goalRepository,
                        TaskRepository taskRepository,
                        DecompositionService decompositionService) {
        this.goalRepository = goalRepository;
        this.taskRepository = taskRepository;
        this.decompositionService = decompositionService;
    }

    /**
     * Creates a new Goal, runs the rule-based engine, and persists the
     * resulting task tree with real DB-generated parent/dependency ids.
     */
    @Transactional
    public GoalResponse createGoalAndDecompose(String title, String difficulty) {
        return createGoalAndDecompose(title, difficulty, "in-depth");
    }

    @Transactional
    public GoalResponse createGoalAndDecompose(String title, String difficulty, String depth) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Goal title must not be empty");
        }
        title = title.trim();
        difficulty = normalizeChoice(difficulty, "medium", ALLOWED_DIFFICULTIES, "Difficulty");
        depth = normalizeChoice(depth, "in-depth", ALLOWED_DEPTHS, "Depth");

        DecompositionService.DecompositionPlan plan = decompositionService.decomposePlan(title, difficulty, depth);

        Goal goal = new Goal(title, difficulty,
                plan.matchType, plan.matchedKeyword, plan.explanation, plan.depth);
        goal = goalRepository.save(goal);

        // Persist top-down so children can reference the real (saved) parent id,
        // and each sibling can reference the real id of its predecessor for dependsOnTaskId.
        persistTree(plan.tasks, goal.getId(), null);

        return getGoalWithTasks(goal.getId());
    }

    /** Recursively saves a tree of TaskBuildResult nodes, wiring real DB ids for parent/dependency links. */
    private void persistTree(List<TaskBuildResult> nodes, Long goalId, Long parentId) {
        Map<TaskBuildResult, Long> savedIds = new IdentityHashMap<>();

        for (TaskBuildResult node : nodes) {
            Task entity = node.toEntity(goalId);
            entity.setParentId(parentId);

            if (node.dependsOnPrevious != null) {
                Long dependsOnId = savedIds.get(node.dependsOnPrevious);
                entity.setDependsOnTaskId(dependsOnId);
            }

            Task saved = taskRepository.save(entity);
            savedIds.put(node, saved.getId());

            if (!node.children.isEmpty()) {
                persistTree(node.children, goalId, saved.getId());
            }
        }
    }

    /** Fetches an existing goal + rebuilds its task tree from flat DB rows. */
    @Transactional(readOnly = true)
    public GoalResponse getGoalWithTasks(Long goalId) {
        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new NoSuchElementException("Goal not found with id: " + goalId));

        List<Task> flatTasks = taskRepository.findByGoalIdOrderByOrderIndexAsc(goalId);
        List<TaskNode> tree = buildTreeFromFlatList(flatTasks, null);

        int totalDays = flatTasks.stream()
                .filter(t -> t.getParentId() == null) // count only top-level so nested project sub-days aren't double counted
                .mapToInt(Task::getEstimatedDays)
                .sum();

        int totalTasks = flatTasks.size();
        int completedTasks = (int) flatTasks.stream().filter(Task::isCompleted).count();
        int totalPhases = (int) flatTasks.stream().filter(t -> t.getParentId() == null).count();
        int totalSubtasks = totalTasks - totalPhases;

        GoalResponse response = new GoalResponse(goal.getId(), goal.getTitle(), goal.getDifficulty(),
                goal.getCreatedAt(), totalDays, totalTasks, completedTasks,
                goal.getMatchType(), goal.getMatchedKeyword(), goal.getExplanation(),
                goal.getDepth() != null ? goal.getDepth() : "in-depth", tree);
        response.setTotalPhaseCount(totalPhases);
        response.setTotalSubtaskCount(totalSubtasks);
        return response;
    }

    /**
     * Flips a task's completed flag and keeps the tree consistent:
     *  - every sub-step (descendant) gets the same new state;
     *  - every ancestor phase becomes completed only when all of its children are completed.
     *
     * @return every task whose state changed; the toggled task is always first.
     */
    @Transactional
    public List<Task> toggleTask(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new NoSuchElementException("Task not found with id: " + taskId));

        // One query loads the goal's whole tree; then index it in memory.
        List<Task> all = taskRepository.findByGoalIdOrderByOrderIndexAsc(task.getGoalId());
        Map<Long, Task> byId = new HashMap<>();
        Map<Long, List<Task>> childrenByParent = new HashMap<>();
        for (Task t : all) {
            byId.put(t.getId(), t);
            if (t.getParentId() != null) {
                childrenByParent.computeIfAbsent(t.getParentId(), k -> new ArrayList<>()).add(t);
            }
        }
        Task target = byId.getOrDefault(taskId, task);
        boolean newState = !target.isCompleted();

        // LinkedHashSet: no duplicates, and keeps the toggled task first in the result.
        Set<Task> changed = new LinkedHashSet<>();
        target.setCompleted(newState);
        changed.add(target);

        // 1) Cascade down (iterative DFS with a Deque used as a stack).
        Deque<Task> stack = new ArrayDeque<>(childrenByParent.getOrDefault(target.getId(), List.of()));
        while (!stack.isEmpty()) {
            Task child = stack.pop();
            if (child.isCompleted() != newState) {
                child.setCompleted(newState);
                changed.add(child);
            }
            stack.addAll(childrenByParent.getOrDefault(child.getId(), List.of()));
        }

        // 2) Re-evaluate ancestors bottom-up.
        Long parentId = target.getParentId();
        while (parentId != null) {
            Task parent = byId.get(parentId);
            if (parent == null) break;
            boolean allDone = childrenByParent.getOrDefault(parent.getId(), List.of())
                    .stream().allMatch(Task::isCompleted);
            if (parent.isCompleted() == allDone) break; // nothing changes further up
            parent.setCompleted(allDone);
            changed.add(parent);
            parentId = parent.getParentId();
        }

        taskRepository.saveAll(changed);
        return new ArrayList<>(changed);
    }

    @Transactional
    public void deleteGoal(Long goalId) {
        if (!goalRepository.existsById(goalId)) {
            throw new NoSuchElementException("Goal not found with id: " + goalId);
        }
        taskRepository.deleteByGoalId(goalId);
        goalRepository.deleteById(goalId);
    }

    @Transactional(readOnly = true)
    public List<Goal> getAllGoals() {
        return goalRepository.findAllByOrderByCreatedAtDescIdDesc();
    }

    private static final Set<String> ALLOWED_DIFFICULTIES = Set.of("easy", "medium", "hard");
    private static final Set<String> ALLOWED_DEPTHS = Set.of("standard", "in-depth");

    /** Null/blank -> default; otherwise trimmed + lower-cased and checked against the allowed set. */
    private static String normalizeChoice(String value, String defaultValue, Set<String> allowed, String fieldName) {
        if (value == null || value.isBlank()) return defaultValue;
        String v = value.trim().toLowerCase(Locale.ROOT);
        if (!allowed.contains(v)) {
            throw new IllegalArgumentException(fieldName + " must be one of: " + String.join(", ", new TreeSet<>(allowed)));
        }
        return v;
    }

    /**
     * Converts a flat Task list (already sorted by orderIndex) into a nested TaskNode tree.
     * Groups rows by parentId once (O(n)) instead of rescanning the whole list for every node (O(n^2)).
     * The null key in the HashMap holds the top-level phases.
     */
    private List<TaskNode> buildTreeFromFlatList(List<Task> flatTasks, Long rootParentId) {
        Map<Long, List<Task>> byParent = new HashMap<>();
        for (Task t : flatTasks) {
            byParent.computeIfAbsent(t.getParentId(), k -> new ArrayList<>()).add(t);
        }
        return toNodes(byParent, rootParentId);
    }

    private List<TaskNode> toNodes(Map<Long, List<Task>> byParent, Long parentId) {
        List<TaskNode> result = new ArrayList<>();
        for (Task t : byParent.getOrDefault(parentId, List.of())) {
            TaskNode node = new TaskNode();
            node.setId(t.getId());
            node.setDescription(t.getDescription());
            node.setPriority(t.getPriority());
            node.setEstimatedDays(t.getEstimatedDays());
            node.setDependsOnTaskId(t.getDependsOnTaskId());
            node.setScore(t.getScore());
            node.setCompleted(t.isCompleted());
            node.setChildren(toNodes(byParent, t.getId()));
            result.add(node);
        }
        return result;
    }
}
