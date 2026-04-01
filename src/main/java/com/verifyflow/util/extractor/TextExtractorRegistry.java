package com.verifyflow.util.extractor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TextExtractorRegistry {

    private final List<TextExtractor> extractors;

    /**
     * Извлекает текст из файла, выбирая подходящий экстрактор.
     * Возвращает пустую строку, если ни один экстрактор не поддерживает тип.
     */
    public String extract(String contentType, String filename, InputStream is) {
        for (TextExtractor e : extractors) {
            if (e.supports(contentType, filename)) {
                try {
                    return e.extract(is);
                } catch (IOException ex) {
                    log.warn("Не удалось извлечь текст из {} ({}): {}", filename, contentType, ex.getMessage());
                    return "";
                }
            }
        }
        log.debug("Нет экстрактора для {} ({})", filename, contentType);
        return "";
    }
}
