package com.verifyflow.config;

import com.verifyflow.util.converter.StringToSubjectConverter;
import com.verifyflow.util.converter.StringToGroupConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final StringToSubjectConverter stringToSubjectConverter;
    private final StringToGroupConverter stringToGroupConverter;

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(stringToSubjectConverter);
        registry.addConverter(stringToGroupConverter);
    }
}
