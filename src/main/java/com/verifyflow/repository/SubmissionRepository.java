package com.verifyflow.repository;

import com.verifyflow.entity.Submission;
import com.verifyflow.repository.custom.SubmissionRepositoryCustom;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long>, SubmissionRepositoryCustom {

    List<Submission> findByStudentId(Long studentId);

    List<Submission> findByTaskId(Long taskId);

    @Query("""
           SELECT s FROM Submission s
             JOIN FETCH s.task t
             JOIN FETCH s.student
             LEFT JOIN FETCH s.checkResult
            WHERE s.id = :id
           """)
    Optional<Submission> findByIdWithDetails(@Param("id") Long id);

    @Query("""
           SELECT s FROM Submission s
            WHERE s.task.author.id = :teacherId
            ORDER BY s.submittedAt DESC
           """)
    Page<Submission> findByTeacherId(@Param("teacherId") Long teacherId, Pageable pageable);

    @Query("""
           SELECT COUNT(s) FROM Submission s
            WHERE s.task.id = :taskId AND s.student.id = :studentId
           """)
    long countByTaskAndStudent(@Param("taskId") Long taskId, @Param("studentId") Long studentId);
}
