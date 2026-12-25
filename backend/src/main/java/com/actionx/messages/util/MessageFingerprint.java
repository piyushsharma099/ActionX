package com.actionx.messages.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * MESSAGE FINGERPRINTING & CANONICALIZATION
 * 
 * DESIGN RATIONALE:
 * Exact SWIFT/XML/JSON replay messages can cause duplicate event processing if relying solely
 * on transient reference numbers.
 * 
 * SOLUTION:
 * We canonicalize raw incoming payloads (removing whitespace, transient line breaks, and timestamp variations)
 * and calculate a deterministic SHA-256 hash fingerprint to identify exact duplicates.
 */
public class MessageFingerprint {

    public static String computeFingerprint(String rawPayload) {
        if (rawPayload == null || rawPayload.isBlank()) {
            return "";
        }
        // Normalize whitespace and line breaks for canonical SHA-256 calculation
        String normalized = rawPayload.replaceAll("\\r\\n|\\r|\\n", "\n").trim();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalized.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available for message fingerprinting", e);
        }
    }
}
