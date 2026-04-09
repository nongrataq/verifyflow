package com.verifyflow.util.converter;

import com.verifyflow.entity.Group;
import com.verifyflow.repository.GroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StringToGroupConverter implements Converter<String, Group> {

    private final GroupRepository groupRepository;

    @Override
    public Group convert(String source) {
        if (source == null || source.isBlank()) return null;
        try {
            Long id = Long.parseLong(source);
            return groupRepository.findById(id).orElse(null);
        } catch (NumberFormatException e) {
            return groupRepository.findByName(source).orElse(null);
        }
    }
}
