package com.example.studentmarketplace.controller;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
public class ImageController {

    private static final Path UPLOAD_DIR =
            Paths.get("/tmp/uploads/").toAbsolutePath().normalize();

    @GetMapping("/uploads/{filename:.+}")
    public ResponseEntity<Resource> getImage(
            @PathVariable String filename) {

        try {
            Path filePath = UPLOAD_DIR.resolve(filename).normalize();

            // Security: prevent path traversal
            if (!filePath.startsWith(UPLOAD_DIR)) {
                return ResponseEntity.badRequest().build();
            }

            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }

            String contentType = "application/octet-stream";

            String filenameLower = filename.toLowerCase();

            if (filenameLower.endsWith(".jpg")
                    || filenameLower.endsWith(".jpeg")) {
                contentType = "image/jpeg";
            } else if (filenameLower.endsWith(".png")) {
                contentType = "image/png";
            } else if (filenameLower.endsWith(".gif")) {
                contentType = "image/gif";
            } else if (filenameLower.endsWith(".webp")) {
                contentType = "image/webp";
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + filename + "\""
                    )
                    .body(resource);

        } catch (MalformedURLException e) {
            return ResponseEntity.notFound().build();
        }
    }
}