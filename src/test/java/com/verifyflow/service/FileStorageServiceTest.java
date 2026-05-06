package com.verifyflow.service;

import com.verifyflow.exception.FileStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService service;

    @BeforeEach
    void setUp() {
        service = new FileStorageService(tempDir.toString());
        service.init();
    }

    @Test
    void store_validFile_returnsGeneratedName() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.txt", "text/plain", "содержимое".getBytes());

        String stored = service.store(file);

        assertThat(stored).endsWith(".txt");
        assertThat(tempDir.resolve(stored)).exists();
    }

    @Test
    void store_emptyFile_throws() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.txt", "text/plain", new byte[0]);

        assertThatThrownBy(() -> service.store(file))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("Пустой");
    }

    @Test
    void store_nullFile_throws() {
        assertThatThrownBy(() -> service.store(null))
                .isInstanceOf(FileStorageException.class);
    }

    @Test
    void store_pathTraversalInName_throws() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "../../etc/passwd", "text/plain", "x".getBytes());

        assertThatThrownBy(() -> service.store(file))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("Недопустимое имя");
    }

    @Test
    void store_slashInName_throws() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "sub/dir/file.txt", "text/plain", "x".getBytes());

        assertThatThrownBy(() -> service.store(file))
                .isInstanceOf(FileStorageException.class);
    }

    @Test
    void load_existingFile_returnsReadableResource() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "doc.txt", "text/plain", "данные".getBytes());
        String stored = service.store(file);

        Resource resource = service.load(stored);

        assertThat(resource.exists()).isTrue();
        assertThat(resource.isReadable()).isTrue();
    }

    @Test
    void load_missingFile_throws() {
        assertThatThrownBy(() -> service.load("not-exists.txt"))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("недоступен");
    }

    @Test
    void delete_existingFile_removesIt() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "tmp.txt", "text/plain", "x".getBytes());
        String stored = service.store(file);
        assertThat(tempDir.resolve(stored)).exists();

        service.delete(stored);

        assertThat(tempDir.resolve(stored)).doesNotExist();
    }

    @Test
    void delete_missingFile_doesNotThrow() {
        assertThatCode(() -> service.delete("ghost.txt")).doesNotThrowAnyException();
    }
}
