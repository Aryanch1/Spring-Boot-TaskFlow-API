package com.aryanmouli.taskflow.repository;

import com.aryanmouli.taskflow.model.Task;
import com.aryanmouli.taskflow.model.TaskPriority;
import com.aryanmouli.taskflow.model.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByProjectId(Long projectId);

    @Modifying
    @Query("DELETE FROM Task t WHERE t.project.id = :projectId")
    void deleteByProjectId(@Param("projectId") Long projectId);

    long countByProjectIdAndStatus(Long projectId, TaskStatus status);

    @Query("""
            SELECT t FROM Task t
            WHERE (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:projectId IS NULL OR t.project.id = :projectId)
            ORDER BY t.id
            """)
    List<Task> findWithFilters(@Param("status") TaskStatus status,
                               @Param("priority") TaskPriority priority,
                               @Param("projectId") Long projectId);
}
