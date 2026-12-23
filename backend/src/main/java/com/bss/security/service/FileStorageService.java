package com.bss.security.service;

import com.bss.security.exception.BadRequestException;
import com.bss.security.exception.FileStorageException;
import com.bss.security.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024; // 5 MB
    private static final List<String> ALLOWED_RESUME_EXTENSIONS = Arrays.asList(".pdf", ".doc", ".docx");
    private static final List<String> ALLOWED_PHOTO_EXTENSIONS = Arrays.asList(".jpg", ".jpeg", ".png");
    private static final List<String> ALLOWED_DOCUMENT_EXTENSIONS = Arrays.asList(".pdf", ".jpg", ".jpeg", ".png");

    private static final List<String> ALLOWED_IMAGE_MIMES = Arrays.asList("image/jpeg", "image/jpg", "image/png");
    private static final List<String> ALLOWED_DOCUMENT_MIMES = Arrays.asList("application/pdf", "image/jpeg", "image/jpg", "image/png");

    private static final byte[] ENCRYPTED_MAGIC = new byte[]{'B', 'E', 'N', 'C'};
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;

    private final Path resumeLocation;
    private final Path photoLocation;
    private final Path documentLocation;
    private final SecretKey encryptionKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public record StoredFileMetadata(String storageReference, String originalFilename, String mimeType, long fileSize) {
    }

    public FileStorageService(
            @Value("${app.upload.resume-dir:${app.upload.dir:uploads/resumes}}") String resumeUploadDir,
            @Value("${app.upload.photo-dir:uploads/private/photos}") String photoUploadDir,
            @Value("${app.upload.document-dir:uploads/private/documents}") String documentUploadDir,
            @Value("${app.storage.encryption-key:bss-dev-only-change-in-production-aes256-key}") String rawKey) {

        this.resumeLocation = initDirectory(resumeUploadDir, "resume");
        this.photoLocation = initDirectory(photoUploadDir, "photo");
        this.documentLocation = initDirectory(documentUploadDir, "document");
        this.encryptionKey = deriveAes256Key(rawKey);
    }

    private Path initDirectory(String dir, String label) {
        Path path = Paths.get(dir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(path);
            return path;
        } catch (IOException ex) {
            throw new FileStorageException("Could not initialize private " + label + " storage directory", ex);
        }
    }

    private SecretKey deriveAes256Key(String rawKey) {
        if (!StringUtils.hasText(rawKey)) {
            throw new FileStorageException("Document storage encryption key must not be empty");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(keyBytes, "AES");
        } catch (NoSuchAlgorithmException ex) {
            throw new FileStorageException("Unable to initialize AES-256 encryption key", ex);
        }
    }

    public String storeResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Resume file is required");
        }
        validateMaxSize(file, "Resume");
        String extension = extractValidatedExtension(file, ALLOWED_RESUME_EXTENSIONS, ".pdf, .doc, .docx");
        validateResumeSignature(file, extension);

        String storedFileName = UUID.randomUUID() + extension;
        Path targetLocation = resolveSafePath(this.resumeLocation, storedFileName);
        try {
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            return storedFileName;
        } catch (IOException ex) {
            throw new FileStorageException("Failed to store resume file", ex);
        }
    }

    public Resource loadResumeAsResource(String storedFileName) {
        Path filePath = resolveSafePath(this.resumeLocation, storedFileName);
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new ResourceNotFoundException("Resume file not found on disk");
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Resume file not found: " + ex.getMessage());
        }
    }

    public StoredFileMetadata storeCandidatePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Full size photograph is required");
        }
        validateMaxSize(file, "Photograph");
        String extension = extractValidatedExtension(file, ALLOWED_PHOTO_EXTENSIONS, ".jpg, .jpeg, .png");
        String mimeType = validateMimeType(file, ALLOWED_IMAGE_MIMES, "JPG, JPEG, or PNG image");

        byte[] bytes = readBytes(file);
        validateBinarySafety(bytes);
        validateImageContent(bytes, extension);

        String storageRef = storeEncryptedBytes(this.photoLocation, bytes, extension);
        return new StoredFileMetadata(storageRef, sanitizeFilename(file.getOriginalFilename(), "photo" + extension), mimeType, bytes.length);
    }

    public Resource loadCandidatePhoto(String storageRef) {
        byte[] decrypted = loadDecryptedBytes(this.photoLocation, storageRef, "Candidate photograph");
        return new ByteArrayResource(decrypted);
    }

    public void deleteCandidatePhoto(String storageRef) {
        secureDelete(this.photoLocation, storageRef);
    }

    public StoredFileMetadata storeVerificationDocument(MultipartFile file, String label) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(label + " file is required");
        }
        validateMaxSize(file, label);
        String extension = extractValidatedExtension(file, ALLOWED_DOCUMENT_EXTENSIONS, ".pdf, .jpg, .jpeg, .png");
        String mimeType = validateMimeType(file, ALLOWED_DOCUMENT_MIMES, "PDF, JPG, JPEG, or PNG");

        byte[] bytes = readBytes(file);
        validateBinarySafety(bytes);
        if (".pdf".equals(extension)) {
            validatePdfBytes(bytes);
        } else {
            validateImageContent(bytes, extension);
        }

        String storageRef = storeEncryptedBytes(this.documentLocation, bytes, extension);
        return new StoredFileMetadata(storageRef, sanitizeFilename(file.getOriginalFilename(), "document" + extension), mimeType, bytes.length);
    }

    public Resource loadVerificationDocument(String storageRef) {
        byte[] decrypted = loadDecryptedBytes(this.documentLocation, storageRef, "Verification document");
        return new ByteArrayResource(decrypted);
    }

    public void deleteVerificationDocument(String storageRef) {
        secureDelete(this.documentLocation, storageRef);
    }

    public String detectPhotoMimeType(String storageRef) {
        if (storageRef != null && storageRef.toLowerCase().contains(".png")) {
            return "image/png";
        }
        return "image/jpeg";
    }

    private String storeEncryptedBytes(Path directory, byte[] plaintext, String extension) {
        String storedFileName = UUID.randomUUID() + extension + ".enc";
        Path targetLocation = resolveSafePath(directory, storedFileName);

        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext);

            byte[] payload = new byte[ENCRYPTED_MAGIC.length + GCM_IV_LENGTH + ciphertext.length];
            System.arraycopy(ENCRYPTED_MAGIC, 0, payload, 0, ENCRYPTED_MAGIC.length);
            System.arraycopy(iv, 0, payload, ENCRYPTED_MAGIC.length, GCM_IV_LENGTH);
            System.arraycopy(ciphertext, 0, payload, ENCRYPTED_MAGIC.length + GCM_IV_LENGTH, ciphertext.length);

            Files.write(targetLocation, payload);
            return storedFileName;
        } catch (GeneralSecurityException | IOException ex) {
            throw new FileStorageException("Failed to encrypt and store private file", ex);
        }
    }

    private byte[] loadDecryptedBytes(Path directory, String storageRef, String label) {
        Path filePath = resolveSafePath(directory, storageRef);
        if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
            throw new ResourceNotFoundException(label + " not found in private storage");
        }
        try {
            byte[] storedBytes = Files.readAllBytes(filePath);
            if (storedBytes.length > ENCRYPTED_MAGIC.length + GCM_IV_LENGTH
                    && storedBytes[0] == ENCRYPTED_MAGIC[0]
                    && storedBytes[1] == ENCRYPTED_MAGIC[1]
                    && storedBytes[2] == ENCRYPTED_MAGIC[2]
                    && storedBytes[3] == ENCRYPTED_MAGIC[3]) {

                byte[] iv = Arrays.copyOfRange(storedBytes, ENCRYPTED_MAGIC.length, ENCRYPTED_MAGIC.length + GCM_IV_LENGTH);
                byte[] ciphertext = Arrays.copyOfRange(storedBytes, ENCRYPTED_MAGIC.length + GCM_IV_LENGTH, storedBytes.length);

                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
                return cipher.doFinal(ciphertext);
            }
            return storedBytes;
        } catch (GeneralSecurityException | IOException ex) {
            throw new FileStorageException("Failed to read " + label.toLowerCase(), ex);
        }
    }

    private void secureDelete(Path directory, String storageRef) {
        if (!StringUtils.hasText(storageRef)) {
            return;
        }
        try {
            Path filePath = resolveSafePath(directory, storageRef);
            if (Files.exists(filePath)) {
                long size = Files.size(filePath);
                if (size > 0 && size <= MAX_FILE_SIZE + 1024) {
                    Files.write(filePath, new byte[(int) size]);
                }
                Files.deleteIfExists(filePath);
            }
        } catch (Exception ignored) {
            // Best-effort secure delete without leaking storage reference
        }
    }

    private Path resolveSafePath(Path baseDir, String storageRef) {
        if (!StringUtils.hasText(storageRef) || storageRef.contains("..") || storageRef.contains("/") || storageRef.contains("\\")) {
            throw new BadRequestException("Invalid file storage reference");
        }
        Path resolved = baseDir.resolve(storageRef).normalize();
        if (!resolved.startsWith(baseDir)) {
            throw new BadRequestException("Invalid file path outside private storage");
        }
        return resolved;
    }

    private void validateMaxSize(MultipartFile file, String label) {
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException(label + " file size exceeds the maximum allowed limit of 5MB");
        }
    }

    private String extractValidatedExtension(MultipartFile file, List<String> allowed, String allowedDisplay) {
        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "");
        if (originalFilename.contains("..")) {
            throw new BadRequestException("Invalid filename containing path traversal sequence");
        }
        int lastDotIndex = originalFilename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            throw new BadRequestException("File must have a valid extension (" + allowedDisplay + ")");
        }
        String extension = originalFilename.substring(lastDotIndex).toLowerCase();
        if (!allowed.contains(extension)) {
            throw new BadRequestException("Invalid file type: " + extension + ". Only " + allowedDisplay + " files are allowed");
        }
        return extension;
    }

    private String validateMimeType(MultipartFile file, List<String> allowedMimes, String expectedDesc) {
        String contentType = file.getContentType();
        if (!StringUtils.hasText(contentType)) {
            throw new BadRequestException("File content type could not be verified. Expected " + expectedDesc);
        }
        String normalizedMime = contentType.split(";")[0].trim().toLowerCase();
        if (!allowedMimes.contains(normalizedMime)) {
            throw new BadRequestException("Invalid MIME type '" + normalizedMime + "'. Expected " + expectedDesc);
        }
        return "image/jpg".equals(normalizedMime) ? "image/jpeg" : normalizedMime;
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 4) {
                throw new BadRequestException("Corrupted or empty file provided");
            }
            return bytes;
        } catch (IOException ex) {
            throw new BadRequestException("Could not read uploaded file for validation");
        }
    }

    private void validateBinarySafety(byte[] bytes) {
        if (bytes.length >= 2 && bytes[0] == 0x4D && bytes[1] == 0x5A) {
            throw new BadRequestException("Executable files (.exe) are strictly prohibited");
        }
        if (bytes.length >= 4 && bytes[0] == 0x7F && bytes[1] == 0x45 && bytes[2] == 0x4C && bytes[3] == 0x46) {
            throw new BadRequestException("Executable binary files are strictly prohibited");
        }
    }

    private void validateImageContent(byte[] bytes, String extension) {
        if (".jpg".equals(extension) || ".jpeg".equals(extension)) {
            if ((bytes[0] & 0xFF) != 0xFF || (bytes[1] & 0xFF) != 0xD8 || (bytes[2] & 0xFF) != 0xFF) {
                throw new BadRequestException("File content does not match a valid JPEG image signature");
            }
        } else if (".png".equals(extension)) {
            if (bytes.length < 8
                    || (bytes[0] & 0xFF) != 0x89 || bytes[1] != 0x50 || bytes[2] != 0x4E || bytes[3] != 0x47
                    || bytes[4] != 0x0D || bytes[5] != 0x0A || bytes[6] != 0x1A || bytes[7] != 0x0A) {
                throw new BadRequestException("File content does not match a valid PNG image signature");
            }
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw new BadRequestException("Uploaded image file could not be decoded as a valid picture");
            }
        } catch (IOException ex) {
            throw new BadRequestException("Uploaded image file is invalid or corrupted");
        }
    }

    private void validatePdfBytes(byte[] bytes) {
        if (bytes.length < 5
                || bytes[0] != 0x25 || bytes[1] != 0x50 || bytes[2] != 0x44 || bytes[3] != 0x46 || bytes[4] != 0x2D) {
            throw new BadRequestException("File content does not match a valid PDF format");
        }
    }

    private void validateResumeSignature(MultipartFile file, String extension) {
        byte[] header = new byte[8];
        try (InputStream inputStream = file.getInputStream()) {
            int bytesRead = inputStream.read(header);
            if (bytesRead < 4) {
                throw new BadRequestException("Corrupted or empty file provided");
            }
            validateBinarySafety(header);
            if (".pdf".equals(extension)) {
                if (header[0] != 0x25 || header[1] != 0x50 || header[2] != 0x44 || header[3] != 0x46) {
                    throw new BadRequestException("File content does not match a valid PDF format");
                }
            } else if (".docx".equals(extension)) {
                if (header[0] != 0x50 || header[1] != 0x4B || header[2] != 0x03 || header[3] != 0x04) {
                    throw new BadRequestException("File content does not match a valid DOCX document");
                }
            } else if (".doc".equals(extension)) {
                if ((header[0] & 0xFF) != 0xD0 || (header[1] & 0xFF) != 0xCF || (header[2] & 0xFF) != 0x11 || (header[3] & 0xFF) != 0xE0) {
                    throw new BadRequestException("File content does not match a valid DOC document");
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("Could not read file for validation: " + ex.getMessage());
        }
    }

    private String sanitizeFilename(String raw, String fallback) {
        if (!StringUtils.hasText(raw)) {
            return fallback;
        }
        String base = Paths.get(raw).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        return base.length() > 120 ? base.substring(base.length() - 120) : base;
    }
}
