package com.example.studentmarketplace.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class FileUploadController {

    private static final Logger log = LoggerFactory.getLogger(FileUploadController.class);

    private static final String UPLOAD_DIR = "/tmp/uploads/";

    @PostMapping
    public ResponseEntity<Map<String, String>> uploadFile(
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Please select a file to upload"));
        }

        String contentType = file.getContentType();

        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Only image files are allowed"));
        }

        try {
            String originalFilename = StringUtils.cleanPath(
                    file.getOriginalFilename() != null
                            ? file.getOriginalFilename()
                            : "image.jpg"
            );

            String extension = "";
            int extIndex = originalFilename.lastIndexOf(".");

            if (extIndex > 0) {
                extension = originalFilename.substring(extIndex);
            }

            String newFilename = UUID.randomUUID() + extension;

            Path uploadPath = Paths.get(UPLOAD_DIR);

            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            Path filePath = uploadPath.resolve(newFilename);

            Files.copy(
                    file.getInputStream(),
                    filePath,
                    StandardCopyOption.REPLACE_EXISTING
            );

            log.info("File uploaded successfully: {}", filePath.toAbsolutePath());

            String fileUrl = "/uploads/" + newFilename;

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(Map.of("url", fileUrl));

        } catch (IOException e) {
            log.error("Failed to store file", e);

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "error",
                            "Could not upload file: " + e.getMessage()
                    ));
        }
    }
}