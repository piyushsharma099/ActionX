package com.actionx.positions.web;

import com.actionx.positions.domain.Position;
import com.actionx.positions.service.PositionService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST Controller exposing Position Management endpoints.
 * 
 * Implementation Security:
 * - Requires 'ENTITLEMENT_PROCESS' permission for manual creation and XML bulk uploads.
 * - Requires 'ENTITLEMENT_VIEW' or 'ENTITLEMENT_PROCESS' for querying position balances.
 */
@RestController
@RequestMapping("/api/positions")
public class PositionController {

    private final PositionService positionService;

    public PositionController(PositionService positionService) {
        this.positionService = positionService;
    }

    /**
     * Endpoint: POST /api/positions
     * Creates a single manual position balance record.
     */
    @PostMapping
    @PreAuthorize("hasAuthority('ENTITLEMENT_PROCESS')")
    public Position createPosition(@RequestBody Map<String, Object> body, Principal principal) {
        String account = String.valueOf(body.get("account"));
        String isin = String.valueOf(body.get("isin"));
        BigDecimal qty = new BigDecimal(String.valueOf(body.get("eligibleQuantity")));
        String dateStr = (String) body.get("positionDate");
        LocalDate date = dateStr != null && !dateStr.isBlank() ? LocalDate.parse(dateStr) : LocalDate.now();
        String username = principal != null ? principal.getName() : "user";
        return positionService.createManualPosition(account, isin, qty, date, username);
    }

    /**
     * Endpoint: POST /api/positions/upload-xml
     * Accepts position XML file uploads (multipart/form-data) or raw XML body text.
     */
    @PostMapping("/upload-xml")
    @PreAuthorize("hasAuthority('ENTITLEMENT_PROCESS')")
    public Map<String, Object> uploadPositionXml(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestBody(required = false) String rawXml,
            Principal principal) throws Exception {
        String xmlContent = rawXml;
        if (file != null && !file.isEmpty()) {
            xmlContent = new String(file.getBytes());
        }
        if (xmlContent == null || xmlContent.isBlank()) {
            throw new IllegalArgumentException("Position XML payload or file is required.");
        }
        String username = principal != null ? principal.getName() : "user";
        return positionService.ingestPositionXml(xmlContent, username);
    }

    /**
     * Endpoint: GET /api/positions
     * Returns position list filtered optional ISIN.
     */
    @GetMapping
    @PreAuthorize("hasAuthority('ENTITLEMENT_VIEW') or hasAuthority('ENTITLEMENT_PROCESS')")
    public List<Position> getPositions(@RequestParam(value = "isin", required = false) String isin) {
        if (isin != null && !isin.isBlank()) {
            return positionService.getPositionsByIsin(isin);
        }
        return positionService.getAllPositions();
    }
}
