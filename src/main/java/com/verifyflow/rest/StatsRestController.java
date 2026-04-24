package com.verifyflow.rest;

import com.verifyflow.dto.StudentErrorStatsDto;
import com.verifyflow.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Statistics", description = "Статистика ошибок (Criteria API + Subquery)")
@RestController
@RequestMapping("/api/v1/stats")
@RequiredArgsConstructor
public class StatsRestController {

    private final UserService userService;

    @Operation(summary = "Студенты со средним кол-вом орфо-ошибок выше порога")
    @GetMapping("/students/high-errors")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public List<StudentErrorStatsDto> highErrors(@RequestParam(defaultValue = "0") double threshold) {
        return userService.findStudentsWithHighErrorRate(threshold);
    }
}
