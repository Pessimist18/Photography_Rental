package com.photography.rental.service;

import com.photography.rental.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class FileStorageServiceTest {

    private static final byte[] PNG =
            new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    @TempDir
    Path tempDir;

    @Test
    void normalUploadUsesRandomNameInsideConfiguredRoot() throws IOException {
        FileStorageService service = service(tempDir, DataSize.ofMegabytes(1));
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "unsafe-original-name.png",
                "image/png",
                PNG
        );

        FileStorageService.StoredFile stored = service.store(file);

        assertThat(stored.path()).startsWith(tempDir);
        assertThat(stored.path().getFileName().toString())
                .matches("[0-9a-f]{32}\\.png")
                .doesNotContain("unsafe-original-name");
        assertThat(stored.url()).isEqualTo("/uploads/" + stored.path().getFileName());
        assertThat(Files.readAllBytes(stored.path())).isEqualTo(PNG);
    }

    @Test
    void renamedNonImageFileIsRejectedByMagicHeader() {
        FileStorageService service = service(tempDir, DataSize.ofMegabytes(1));
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "fake.jpg",
                "image/jpeg",
                "not an image".getBytes()
        );

        assertThatThrownBy(() -> service.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("文件内容与图片格式不匹配");
        assertThat(tempDir).isEmptyDirectory();
    }

    @Test
    void unsupportedExtensionIsRejected() {
        FileStorageService service = service(tempDir, DataSize.ofMegabytes(1));
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "camera.webp",
                "image/webp",
                PNG
        );

        assertThatThrownBy(() -> service.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("只支持");
        assertThat(tempDir).isEmptyDirectory();
    }

    @Test
    void oversizedFileIsRejected() {
        FileStorageService service = service(tempDir, DataSize.ofBytes(5));
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "camera.png",
                "image/png",
                PNG
        );

        assertThatThrownBy(() -> service.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("大小");
        assertThat(tempDir).isEmptyDirectory();
    }

    @Test
    void saveFailureLeavesNoPartialFile() throws IOException {
        Path notDirectory = tempDir.resolve("upload-root-is-a-file");
        Files.writeString(notDirectory, "occupied");
        FileStorageService service = new FileStorageService(
                notDirectory.toString(),
                DataSize.ofMegabytes(1)
        );
        MockMultipartFile file = new MockMultipartFile("file", "camera.png", "image/png", PNG);

        assertThatThrownBy(() -> service.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("文件保存失败");
        assertThat(Files.readString(notDirectory)).isEqualTo("occupied");
    }

    @Test
    void pathTraversalFilenameIsRejected() {
        FileStorageService service = service(tempDir, DataSize.ofMegabytes(1));
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "../../outside.png",
                "image/png",
                PNG
        );

        assertThatThrownBy(() -> service.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("文件名不合法");
        assertThat(tempDir).isEmptyDirectory();
    }

    @Test
    void deleteFailureIsLoggedAndDoesNotThrow(CapturedOutput output) throws IOException {
        Path nonEmptyDirectory = Files.createDirectory(tempDir.resolve("non-empty"));
        Files.writeString(nonEmptyDirectory.resolve("existing.txt"), "keep");
        FileStorageService service = service(tempDir, DataSize.ofMegabytes(1));

        service.deleteQuietly(new FileStorageService.StoredFile(nonEmptyDirectory, "/uploads/non-empty"));

        assertThat(Files.exists(nonEmptyDirectory.resolve("existing.txt"))).isTrue();
        assertThat(output).contains("Uploaded file compensation delete failed");
    }

    @Test
    void deleteOutsideUploadRootIsRefused() throws IOException {
        Path safeRoot = Files.createDirectory(tempDir.resolve("safe-root"));
        Path outsideFile = Files.writeString(tempDir.resolve("other-record.png"), "keep");
        FileStorageService service = service(safeRoot, DataSize.ofMegabytes(1));

        service.deleteQuietly(new FileStorageService.StoredFile(outsideFile, "/uploads/other-record.png"));

        assertThat(outsideFile).exists();
    }

    private FileStorageService service(Path root, DataSize maxSize) {
        return new FileStorageService(root.toString(), maxSize);
    }
}
