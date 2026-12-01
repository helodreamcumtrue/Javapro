package com.gde.repository;

import com.gde.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repository for Task entities, with derived query methods used to rebuild
 * the task tree for a given goal.
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByGoalIdOrderByOrderIndexAsc(Long goalId);

    /**
     * Single bulk DELETE statement. (A derived deleteByGoalId() would first SELECT every
     * task and then delete them one row at a time.)
     */
    @Modifying
    @Query("DELETE FROM Task t WHERE t.goalId = :goalId")
    int deleteByGoalId(@Param("goalId") Long goalId);
}
