package com.verifyflow.repository;

import com.verifyflow.entity.CheckResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CheckResultRepository extends JpaRepository<CheckResult, Long> {
    Optional<CheckResult> findBySubmissionId(Long submissionId);
}
