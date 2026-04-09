package com.verifyflow.util.converter;

import com.verifyflow.entity.Subject;
import com.verifyflow.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StringToSubjectConverter implements Converter<String, Subject> {

    private final SubjectRepository subjectRepository;

    @Override
    public Subject convert(String source) {
        if (source == null || source.isBlank()) return null;
        try {
            Long id = Long.parseLong(source);
            return subjectRepository.findById(id).orElse(null);
        } catch (NumberFormatException e) {
            return subjectRepository.findByCode(source).orElse(null);
        }
    }
}
