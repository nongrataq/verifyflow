package com.verifyflow.repository.custom;

import com.verifyflow.dto.StudentErrorStatsDto;
import com.verifyflow.entity.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Реализация сложного запроса через CriteriaBuilder + Subquery.
 *
 * Запрос (ТЗ, п.4):
 *   "Найти студентов, у которых среднее количество орфографических ошибок
 *    на работу превышает заданный порог"
 *
 * Логически SQL:
 *   SELECT u.id, u.username, ..., AVG(cr.spelling_errors), AVG(cr.total_errors),
 *          COUNT(s.id)
 *     FROM users u
 *     JOIN submissions s ON s.student_id = u.id
 *     JOIN check_results cr ON cr.submission_id = s.id
 *    WHERE u.id IN (
 *            -- SUBQUERY: студенты с ролью STUDENT
 *            SELECT u2.id FROM users u2 JOIN u2.roles r WHERE r.name = 'ROLE_STUDENT'
 *          )
 *    GROUP BY u.id
 *   HAVING AVG(cr.spelling_errors) > :threshold
 */
@Slf4j
@Repository
public class UserRepositoryCustomImpl implements UserRepositoryCustom {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<StudentErrorStatsDto> findStudentsWithAvgSpellingErrorsAbove(double threshold) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<StudentErrorStatsDto> cq = cb.createQuery(StudentErrorStatsDto.class);

        // FROM users u
        Root<User> user = cq.from(User.class);

        // JOIN submissions + check_results
        Join<User, Submission> submission = user.join("submissions", JoinType.INNER);
        Join<Submission, CheckResult> checkResult = submission.join("checkResult", JoinType.INNER);
        Join<User, Group> group = user.join("group", JoinType.LEFT);

        // SUBQUERY — только студенты
        Subquery<Long> studentSubquery = cq.subquery(Long.class);
        Root<User> subUser = studentSubquery.from(User.class);
        Join<User, Role> subRole = subUser.join("roles");
        studentSubquery.select(subUser.get("id"))
                .where(cb.equal(subRole.get("name"), Role.ROLE_STUDENT));

        // AVG выражения (должны быть объявлены до использования в HAVING)
        Expression<Double> avgSpelling = cb.avg(checkResult.get("spellingErrors"));
        Expression<Double> avgTotal    = cb.avg(checkResult.get("totalErrors"));
        Expression<Long>   cnt         = cb.count(submission.get("id"));

        // Конкатенация ФИО (last_name + ' ' + first_name)
        Expression<String> fullName = cb.concat(
                cb.concat(
                        cb.coalesce(user.<String>get("lastName"),  cb.literal("")),
                        cb.literal(" ")
                ),
                cb.coalesce(user.<String>get("firstName"), cb.literal(""))
        );

        cq.select(cb.construct(
                StudentErrorStatsDto.class,
                user.get("id"),
                user.get("username"),
                fullName,
                group.get("name"),
                cnt,
                avgSpelling,
                avgTotal
        ));

        cq.where(user.get("id").in(studentSubquery));
        cq.groupBy(user.get("id"), user.get("username"),
                user.get("firstName"), user.get("lastName"),
                group.get("name"));
        cq.having(cb.greaterThan(avgSpelling, threshold));
        cq.orderBy(cb.desc(avgSpelling));

        List<StudentErrorStatsDto> result = em.createQuery(cq).getResultList();
        log.debug("Найдено {} студентов со средним кол-вом орфо-ошибок > {}", result.size(), threshold);
        return result;
    }
}
