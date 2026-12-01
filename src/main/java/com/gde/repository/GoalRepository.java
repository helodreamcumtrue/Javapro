package com.gde.repository;

import com.gde.model.Goal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Standard Spring Data JPA repository for Goal entities.
 * Gives us save(), findById(), findAll() etc. for free.
 */
public interface GoalRepository extends JpaRepository<Goal, Long> {

    /** Newest goals first; sorting is done by the database (ORDER BY), not in Java memory. */
    List<Goal> findAllByOrderByCreatedAtDescIdDesc();
}
