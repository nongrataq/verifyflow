package com.verifyflow.util.extractor;

import java.io.IOException;
import java.io.InputStream;

public interface TextExtractor {
    /** Может ли этот экстрактор обработать файл данного типа/имени. */
    boolean supports(String contentType, String filename);

    /** Извлекает чистый текст из потока. */
    String extract(InputStream inputStream) throws IOException;
}
