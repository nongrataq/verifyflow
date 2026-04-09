package com.verifyflow.util.converter;

import com.verifyflow.entity.Attachment;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Конвертирует MultipartFile в пустой Attachment (без привязки к Submission).
 * Физическое сохранение файла выполняется в FileStorageService.
 */
@Component
public class MultipartFileToAttachmentConverter implements Converter<MultipartFile, Attachment> {

    @Override
    public Attachment convert(MultipartFile file) {
        if (file == null || file.isEmpty()) return null;
        return Attachment.builder()
                .originalFilename(file.getOriginalFilename())
                .contentType(file.getContentType())
                .sizeBytes(file.getSize())
                .build();
    }
}
