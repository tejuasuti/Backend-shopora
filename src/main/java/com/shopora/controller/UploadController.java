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

        int comma = raw.indexOf(',');
        if (comma < 0 || raw.length() > 7_000_000) {
            return ResponseEntity.badRequest().body(Map.of("error", "Select a JPEG or PNG under 5 MB."));
        }
        String format = switch (raw.substring(0, comma)) {
            case "data:image/jpeg;base64" -> "jpg";
            case "data:image/png;base64" -> "png";
            default -> null;
        };
        if (format == null) return ResponseEntity.badRequest().body(Map.of("error", "Select a JPEG or PNG."));
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(raw.substring(comma + 1));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid image data."));
        }
        java.awt.image.BufferedImage image;
        try (var input = javax.imageio.ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(bytes))) {
            var readers = javax.imageio.ImageIO.getImageReaders(input);
            if (!readers.hasNext()) return ResponseEntity.badRequest().body(Map.of("error", "Invalid image data."));
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String actualFormat = reader.getFormatName();
                if ((!format.equals("jpg") || !actualFormat.equalsIgnoreCase("jpeg"))
                        && !format.equalsIgnoreCase(actualFormat) || bytes.length > 5_242_880
                        || (long) reader.getWidth(0) * reader.getHeight(0) > 12_000_000) {
                    return ResponseEntity.badRequest().body(Map.of("error", "Invalid image type or size."));
                }
                image = reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (java.io.IOException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid image data."));
        }

        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String filename = "product-" + UUID.randomUUID() + "." + format;
        try (var output = Files.newOutputStream(dir.resolve(filename), java.nio.file.StandardOpenOption.CREATE_NEW)) {
            if (!javax.imageio.ImageIO.write(image, format, output)) throw new java.io.IOException("Image encoder unavailable.");
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "url", "/uploads/" + filename,
                "filename", filename
        ));
    }
}
