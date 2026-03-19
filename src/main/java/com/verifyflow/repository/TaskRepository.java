package com.verifyflow.repository;

import com.verifyflow.entity.Task;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    @EntityGraph(attributePaths = {"subject", "submissions"})
    List<Task> findByAuthorId(Long authorId);

    List<Task> findBySubjectId(Long subjectId);

    @Query("""
           SELECT t FROM Task t
            WHERE t.subject.id IN (
                    SELECT s.id FROM User u JOIN u.subjects s WHERE u.id = :userId
                  )
            ORDER BY t.deadline ASC NULLS LAST
           """)
    List<Task> findTasksAvailableToUser(@Param("userId") Long userId);
}
