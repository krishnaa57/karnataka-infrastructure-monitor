
package com.infrastructure.monitoring;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaTypeFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
public class UploadController {

    private final Path uploadDirectory = Paths.get(
            System.getenv().getOrDefault("UPLOAD_DIR", "uploads")
    ).toAbsolutePath().normalize();

    @GetMapping("/uploads/{fileName:.+}")
    public ResponseEntity<Resource> getPhoto(
            @PathVariable String fileName) throws Exception {

        Path file = uploadDirectory.resolve(fileName).normalize();

        if (!file.startsWith(uploadDirectory)
                || !Files.isRegularFile(file)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Photo not found"
            );
        }

        Resource resource = new UrlResource(file.toUri());

        MediaType contentType = MediaTypeFactory
                .getMediaType(resource)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(contentType)
                .body(resource);
    }
}
