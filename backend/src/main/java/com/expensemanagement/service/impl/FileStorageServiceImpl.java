package com.expensemanagement.service.impl;

import com.expensemanagement.exception.BadRequestException;
import com.expensemanagement.exception.FileStorageException;
import com.expensemanagement.exception.ResourceNotFoundException;
import com.expensemanagement.service.FileStorageService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageServiceImpl implements FileStorageService {

    @Value("${app.upload.dir:uploads/receipts}")
    private String uploadDir;

    private Path fileStorageLocation;

    private static final List<String> ALLOWED_EXTENSIONS = List.of("jpg", "jpeg", "png", "pdf");
    private static final Map<String, List<String>> ALLOWED_MIME_TYPES = Map.of(
            "jpg", List.of("image/jpeg", "image/jpg"),
            "jpeg", List.of("image/jpeg", "image/jpg"),
            "png", List.of("image/png"),
            "pdf", List.of("application/pdf")
    );

    @PostConstruct
    public void init() {
        this.fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.fileStorageLocation);
        } catch (Exception ex) {
            throw new FileStorageException("Could not create the directory where the uploaded files will be stored.", ex);
        }
    }

    @Override
    public String storeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file cannot be empty");
        }

        String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "receipt";
        String originalFileName = StringUtils.cleanPath(rawName);

        // Check for invalid path traversal characters
        if (originalFileName.contains("..") || originalFileName.contains("/") || originalFileName.contains("\\")) {
            throw new BadRequestException("Filename contains invalid path sequence");
        }

        // Validate extension
        String fileExtension = "";
        int extIndex = originalFileName.lastIndexOf(".");
        if (extIndex > 0) {
            fileExtension = originalFileName.substring(extIndex + 1).toLowerCase();
        }

        if (!ALLOWED_EXTENSIONS.contains(fileExtension)) {
            throw new BadRequestException("Invalid file type: ." + fileExtension + ". Allowed types: JPG, PNG, PDF.");
        }

        // Validate declared MIME type matches extension
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase().trim() : "";
        List<String> validMimes = ALLOWED_MIME_TYPES.getOrDefault(fileExtension, List.of());
        if (!contentType.isEmpty() && !validMimes.contains(contentType)) {
            throw new BadRequestException("File MIME type '" + contentType + "' does not match ." + fileExtension + " extension.");
        }

        // Validate magic bytes (file signature) to prevent spoofed extensions
        if (!matchesMagicBytes(file, fileExtension)) {
            throw new BadRequestException("File content does not match the declared ." + fileExtension + " format.");
        }

        // Generate unique UUID filename
        String storedFileName = UUID.randomUUID() + "." + fileExtension;

        try {
            Path targetLocation = resolveSafePath(storedFileName);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            }
            return storedFileName;
        } catch (IOException ex) {
            throw new FileStorageException("Could not store uploaded file. Please try again!", ex);
        }
    }

    @Override
    public Resource loadFileAsResource(String fileName) {
        try {
            Path filePath = resolveSafePath(fileName);
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new ResourceNotFoundException("File not found: " + fileName);
            }
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("File not found: " + fileName);
        }
    }

    @Override
    public void deleteFile(String fileName) {
        if (fileName == null || fileName.isBlank()) return;
        try {
            Path filePath = resolveSafePath(fileName);
            Files.deleteIfExists(filePath);
        } catch (IOException | BadRequestException ex) {
            log.warn("Could not delete file {}: {}", fileName, ex.getMessage());
        }
    }

    private Path resolveSafePath(String fileName) {
        if (fileName == null || fileName.isBlank() || fileName.contains("..")) {
            throw new BadRequestException("Invalid file reference");
        }
        Path resolved = this.fileStorageLocation.resolve(fileName).normalize();
        if (!resolved.startsWith(this.fileStorageLocation)) {
            throw new BadRequestException("Access outside upload directory is forbidden");
        }
        return resolved;
    }

    private boolean matchesMagicBytes(MultipartFile file, String extension) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[8];
            int read = is.read(header);
            if (read < 4) return false;

            return switch (extension) {
                case "jpg", "jpeg" -> (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                case "png" -> read >= 8
                        && (header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47
                        && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A;
                case "pdf" -> header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46;
                default -> false;
            };
        } catch (IOException ex) {
            return false;
        }
    }
}
