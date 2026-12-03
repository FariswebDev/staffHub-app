package com.staffhub.controller;

import com.staffhub.dto.ScanOutcome;
import com.staffhub.service.ScanService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Entry point for a real fingerprint device or gateway.
 * It is protected by a secret key (header X-Device-Key) instead of the admin login, and it is switched off
 * until the key is set with the DEVICE_API_KEY environment variable.
 *
 * Example:  POST /api/scan   header  X-Device-Key: <key>   body  {"fingerprintId":"FP-1001"}
 */
@RestController
@RequestMapping("/api")
public class ScanApiController {

    private final ScanService scanService;
    private final String deviceApiKey;

    public ScanApiController(ScanService scanService,
                             @Value("${staffhub.device.api-key:}") String deviceApiKey) {
        this.scanService = scanService;
        this.deviceApiKey = deviceApiKey == null ? "" : deviceApiKey;
    }

    @PostMapping("/scan")
    public ResponseEntity<Map<String, Object>> scan(
            @RequestHeader(value = "X-Device-Key", required = false) String key,
            @RequestBody(required = false) Map<String, Object> body) {

        if (deviceApiKey.isBlank()) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "The device API is switched off. Set DEVICE_API_KEY to enable it.");
        }
        if (key == null || !MessageDigest.isEqual(
                key.getBytes(StandardCharsets.UTF_8), deviceApiKey.getBytes(StandardCharsets.UTF_8))) {
            return error(HttpStatus.UNAUTHORIZED, "Missing or wrong X-Device-Key.");
        }
        Object raw = body == null ? null : body.get("fingerprintId");
        String fingerprintId = raw == null ? "" : raw.toString();
        if (fingerprintId.isBlank()) {
            return error(HttpStatus.BAD_REQUEST, "fingerprintId is required.");
        }

        ScanOutcome outcome = scanService.processScan(fingerprintId, "Device");
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", outcome.result().isSuccess());
        response.put("result", outcome.result().name());
        response.put("message", outcome.message());
        response.put("employee", outcome.employee() == null ? null : outcome.employee().getFullName());
        response.put("time", outcome.time().toString());
        return ResponseEntity.ok(response);
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", false);
        response.put("error", message);
        return ResponseEntity.status(status).body(response);
    }
}
