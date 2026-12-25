package com.actionx.ai.service;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class SupabaseStorageService {
    private static final Logger log = LoggerFactory.getLogger(SupabaseStorageService.class);

    @Value("${actionx.supabase.url:}")
    private String supabaseUrl;

    @Value("${actionx.supabase.service-key:}")
    private String serviceKey;

    @Value("${actionx.supabase.storage-bucket:actionx-documents}")
    private String bucket;

    private final RestTemplate restTemplate = new RestTemplate();

    public String uploadFile(String filename, byte[] bytes, String contentType) {
        if (supabaseUrl != null && !supabaseUrl.isBlank() && !supabaseUrl.contains("your-project")
                && serviceKey != null && !serviceKey.isBlank() && !serviceKey.contains("replace-with")) {
            try {
                String uploadUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + filename;
                HttpHeaders headers = new HttpHeaders();
                headers.set("Authorization", "Bearer " + serviceKey);
                headers.setContentType(MediaType.parseMediaType(contentType != null ? contentType : "application/pdf"));
                HttpEntity<byte[]> requestEntity = new HttpEntity<>(bytes, headers);
                ResponseEntity<String> response = restTemplate.exchange(uploadUrl, HttpMethod.POST, requestEntity, String.class);
                if (response.getStatusCode().is2xxSuccessful()) {
                    log.info("Successfully uploaded file to Supabase Storage: {}", filename);
                    return bucket + "/" + filename;
                }
            } catch (Exception e) {
                log.warn("Supabase Storage upload failed ({}), falling back to local storage: {}", e.getMessage(), filename);
            }
        }
        // Fallback local storage
        try {
            Path dir = Paths.get("target", "uploads");
            Files.createDirectories(dir);
            Path filePath = dir.resolve(filename);
            try (FileOutputStream fos = new FileOutputStream(filePath.toFile())) {
                fos.write(bytes);
            }
            log.info("Saved file locally at: {}", filePath.toAbsolutePath());
            return filePath.toAbsolutePath().toString();
        } catch (Exception e) {
            log.error("Failed local file storage fallback", e);
            return "local/" + filename;
        }
    }

    public boolean deleteFile(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) return false;
        
        if (supabaseUrl != null && !supabaseUrl.isBlank() && !supabaseUrl.contains("your-project")
                && serviceKey != null && !serviceKey.isBlank() && !serviceKey.contains("replace-with")) {
            try {
                String deleteUrl = supabaseUrl + "/storage/v1/object/" + storagePath;
                HttpHeaders headers = new HttpHeaders();
                headers.set("Authorization", "Bearer " + serviceKey);
                HttpEntity<Void> requestEntity = new HttpEntity<>(headers);
                ResponseEntity<String> response = restTemplate.exchange(deleteUrl, HttpMethod.DELETE, requestEntity, String.class);
                if (response.getStatusCode().is2xxSuccessful()) {
                    log.info("Successfully deleted file from Supabase Storage: {}", storagePath);
                    return true;
                }
            } catch (Exception e) {
                log.warn("Supabase Storage file deletion failed: {}", e.getMessage());
            }
        }
        // Local fallback file deletion
        try {
            Path path = Paths.get(storagePath);
            if (Files.exists(path)) {
                Files.delete(path);
                log.info("Deleted local storage file: {}", path.toAbsolutePath());
                return true;
            }
        } catch (Exception e) {
            log.error("Failed deleting local file: {}", storagePath, e);
        }
        return false;
    }
}
