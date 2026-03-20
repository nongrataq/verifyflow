package com.verifyflow.repository.custom;

import com.verifyflow.dto.StudentErrorStatsDto;

import java.util.List;

public interface UserRepositoryCustom {

    /**
     * Находит студентов со средним количеством орфографических ошибок выше порога.
     * Реализация через CriteriaBuilder + Subquery (требование ТЗ).
     */
    List<StudentErrorStatsDto> findStudentsWithAvgSpellingErrorsAbove(double threshold);
}
