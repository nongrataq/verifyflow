package com.verifyflow.service;

import com.verifyflow.exception.FileStorageException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    private final Path root;

    public FileStorageService(@Value("${verifyflow.storage.path}") String storagePath) {
        this.root = Paths.get(storagePath).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() {
        try {
            Files.createDirectories(root);
            log.info("Storage dir: {}", root);
        } catch (IOException e) {
            throw new FileStorageException("Не удалось создать директорию для файлов", e);
        }
    }

    /** Сохраняет файл, возвращает сгенерированное имя. */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileStorageException("Пустой файл");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        // защита от path-traversal
        if (original.contains("..") || original.contains("/") || original.contains("\\")) {
            throw new FileStorageException("Недопустимое имя файла: " + original);
        }
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot > 0) ext = original.substring(dot);
        String stored = UUID.randomUUID() + ext.toLowerCase();

        try {
            Path target = root.resolve(stored).normalize();
            if (!target.startsWith(root)) {
                throw new FileStorageException("Попытка сохранения вне storage");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return stored;
        } catch (IOException e) {
            throw new FileStorageException("Ошибка сохранения файла", e);
        }
    }

    public Resource load(String storedFilename) {
        try {
            Path file = root.resolve(storedFilename).normalize();
            if (!file.startsWith(root)) {
                throw new FileStorageException("Попытка доступа вне storage");
            }
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new FileStorageException("Файл недоступен: " + storedFilename);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new FileStorageException("Неверный путь: " + storedFilename, e);
        }
    }

    public void delete(String storedFilename) {
        try {
            Path file = root.resolve(storedFilename).normalize();
            if (file.startsWith(root)) Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("Не удалось удалить {}: {}", storedFilename, e.getMessage());
        }
    }
}
