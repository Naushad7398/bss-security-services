package com.bss.security.service;

import com.bss.security.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService newService() {
        return new FileStorageService(
                tempDir.resolve("resumes").toString(),
                tempDir.resolve("photos").toString(),
                tempDir.resolve("docs").toString(),
                "test-encryption-key-256-bit"
        );
    }

    private byte[] createSamplePngBytes() throws Exception {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, 12, 12);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    @Test
    void candidatePhotoIsEncryptedAtRestAndValidatedBySignature() throws Exception {
        FileStorageService service = newService();
        byte[] pngBytes = createSamplePngBytes();

        MockMultipartFile photo = new MockMultipartFile(
                "photo", "candidate.png", "image/png", pngBytes);

        FileStorageService.StoredFileMetadata meta = service.storeCandidatePhoto(photo);

        assertThat(meta.storageReference()).endsWith(".png.enc");
        Path storedPath = tempDir.resolve("photos").resolve(meta.storageReference());
        byte[] diskBytes = Files.readAllBytes(storedPath);
        assertThat(new String(diskBytes, 0, 4, StandardCharsets.UTF_8)).isEqualTo("BENC");
        assertThat(diskBytes).isNotEqualTo(pngBytes);

        Resource loaded = service.loadCandidatePhoto(meta.storageReference());
        assertThat(loaded.getContentAsByteArray()).isEqualTo(pngBytes);
    }

    @Test
    void rejectsExecutableAndSpoofedFiles() {
        FileStorageService service = newService();

        MockMultipartFile spoofedExe = new MockMultipartFile(
                "photo", "malware.jpg", "image/jpeg",
                new byte[]{0x4D, 0x5A, 0x00, 0x01, 0x02});

        assertThatThrownBy(() -> service.storeCandidatePhoto(spoofedExe))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Executable");

        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "identityDocument", "fake.pdf", "application/pdf",
                "Not a real pdf".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.storeVerificationDocument(spoofedPdf, "Identity document"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("valid PDF");
    }

    @Test
    void verificationDocumentEncryptsPdfAndDecryptsAccurately() throws Exception {
        FileStorageService service = newService();
        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF".getBytes(StandardCharsets.UTF_8);

        MockMultipartFile doc = new MockMultipartFile(
                "tenthMarksheet", "marksheet.pdf", "application/pdf", pdfBytes);

        FileStorageService.StoredFileMetadata meta = service.storeVerificationDocument(doc, "10th Marksheet");
        assertThat(meta.storageReference()).endsWith(".pdf.enc");

        Path storedPath = tempDir.resolve("docs").resolve(meta.storageReference());
        byte[] encryptedBytes = Files.readAllBytes(storedPath);
        assertThat(new String(encryptedBytes, StandardCharsets.UTF_8)).doesNotContain("%PDF-1.4");

        Resource decrypted = service.loadVerificationDocument(meta.storageReference());
        assertThat(decrypted.getContentAsByteArray()).isEqualTo(pdfBytes);

        service.deleteVerificationDocument(meta.storageReference());
        assertThat(Files.exists(storedPath)).isFalse();
    }
}
