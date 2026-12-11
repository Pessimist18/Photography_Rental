package com.photography.rental.controller;

import com.photography.rental.common.BusinessException;
import com.photography.rental.service.FileStorageService;
import com.photography.rental.service.FileUploadService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FileUploadControllerTest {

    private static final byte[] PNG =
            new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    @TempDir
    Path tempDir;

    @Test
    void successfulUploadKeepsGeneratedFileAndAssociatesDatabaseRecord() throws IOException {
        FileUploadService databaseService = mock(FileUploadService.class);
        FileStorageService storage = storage();
        FileUploadController controller = new FileUploadController(databaseService, storage);
        MockMultipartFile file = new MockMultipartFile("file", "camera.png", "image/png", PNG);

        String url = controller.upload(file, 11L).getData();

        verify(databaseService).associateImage(11L, url);
        assertThat(Files.list(tempDir).toList()).hasSize(1);
        assertThat(Files.exists(tempDir.resolve(url.substring("/uploads/".length())))).isTrue();
    }

    @Test
    void databaseFailureCompensatesOnlyThisRequestFile() throws IOException {
        FileUploadService databaseService = mock(FileUploadService.class);
        FileStorageService storage = storage();
        FileUploadController controller = new FileUploadController(databaseService, storage);
        Path otherRecordFile = Files.writeString(tempDir.resolve("other-record.png"), "keep");
        doThrow(new BusinessException(404, "器材不存在"))
                .when(databaseService).associateImage(eq(99L), anyString());
        MockMultipartFile file = new MockMultipartFile("file", "camera.png", "image/png", PNG);

        assertThatThrownBy(() -> controller.upload(file, 99L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("器材不存在");

        assertThat(Files.exists(otherRecordFile)).isTrue();
        assertThat(Files.list(tempDir).toList()).containsExactly(otherRecordFile);
    }

    @Test
    void missingEquipmentIdFailsBeforeWritingFile() {
        FileUploadService databaseService = mock(FileUploadService.class);
        FileStorageService storage = storage();
        FileUploadController controller = new FileUploadController(databaseService, storage);
        MockMultipartFile file = new MockMultipartFile("file", "camera.png", "image/png", PNG);

        assertThatThrownBy(() -> controller.upload(file, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("器材ID");
        assertThat(tempDir).isEmptyDirectory();
    }

    private FileStorageService storage() {
        return new FileStorageService(tempDir.toString(), DataSize.ofMegabytes(1));
    }
}
