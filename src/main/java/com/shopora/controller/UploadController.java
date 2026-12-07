package com.shopora.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @PostMapping
    public ResponseEntity<Map<String, Object>> uploadBase64(@RequestBody Map<String, String> body) throws Exception {
        String raw = body.get("data");
        if (raw == null || raw.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No image data provided"));
        }

        String ext = ".jpg";
        String base64Part = raw;
        if (raw.startsWith("data:image/")) {
            int commaIdx = raw.indexOf(',');
            if (commaIdx > 0) {
                String meta = raw.substring(11, commaIdx);
                String mimeExt = meta.split(";")[0].trim().toLowerCase();
                ext = "." + ("jpeg".equals(mimeExt) ? "jpg" : mimeExt);
                base64Part = raw.substring(commaIdx + 1);
            }
        }

        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);

        String filename = "product-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6) + ext;
        byte[] bytes = Base64.getDecoder().decode(base64Part);
        Files.write(dir.resolve(filename), bytes);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "url", "/uploads/" + filename,
                "filename", filename
        ));
    }
}
