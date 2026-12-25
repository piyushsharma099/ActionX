package com.actionx.positions.service;

import com.actionx.audit.service.AuditService;
import com.actionx.positions.domain.Position;
import com.actionx.positions.repository.PositionRepository;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Service implementation for managing portfolio positions.
 * 
 * Implementation Highlights:
 * 1. Manual Entry: Allows operators to record account share balances directly for specific ISINs.
 * 2. Bulk XML Ingestion: Parses ISO/custodian XML payloads using standard Java DOM XML parsing.
 * 3. Provenance & Audit: Tags position entries with source metadata ('MANUAL' vs 'XML_UPLOAD')
 *    and logs audit entries in audit_records.
 */
@Service
public class PositionService {
    private static final Logger log = LoggerFactory.getLogger(PositionService.class);

    private final PositionRepository positionRepo;
    private final AuditService audit;

    public PositionService(PositionRepository positionRepo, AuditService audit) {
        this.positionRepo = positionRepo;
        this.audit = audit;
    }

    /**
     * Creates a single manual position balance record.
     *
     * @param account  Target portfolio/custody account number
     * @param isin     Security ISIN code
     * @param qty      Eligible share balance
     * @param date     Position record date
     * @param username Authenticated operator name
     * @return Saved Position entity
     */
    @Transactional
    public Position createManualPosition(String account, String isin, BigDecimal qty, LocalDate date, String username) {
        Position pos = positionRepo.save(new Position(account, isin, qty, date, "MANUAL"));
        
        // Record audit trail entry for manual position creation
        audit.record("POSITION", pos.getId().toString(), "POSITION_CREATED", null,
                String.format("Account: %s, ISIN: %s, Qty: %s", account, isin, qty),
                "Manual position entry", "position-service");
        
        log.info("Created manual position {} for account {} and ISIN {} by user {}", pos.getId(), account, isin, username);
        return pos;
    }

    /**
     * Ingests a bulk Position XML document and creates Position entity records.
     *
     * Expected XML Structure:
     * <positions>
     *   <position>
     *     <account>ACC-101</account>
     *     <isin>US0378331005</isin>
     *     <eligibleQuantity>5000</eligibleQuantity>
     *   </position>
     * </positions>
     *
     * @param xmlContent Raw XML string content or file input
     * @param username   Authenticated user performing the ingestion
     * @return Map containing success flag, count of ingested positions, and position list
     */
    @Transactional
    public Map<String, Object> ingestPositionXml(String xmlContent, String username) {
        List<Position> created = new ArrayList<>();
        int parsedCount = 0;
        try {
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            // Security Best Practice: Disable DTD declarations to prevent XXE attacks
            dbFactory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8)));
            doc.getDocumentElement().normalize();

            // Support case-insensitive position tags (<position> or <Position>)
            NodeList posNodes = doc.getElementsByTagName("position");
            if (posNodes.getLength() == 0) {
                posNodes = doc.getElementsByTagName("Position");
            }

            for (int i = 0; i < posNodes.getLength(); i++) {
                Element elem = (Element) posNodes.item(i);
                String account = getTagValue("account", elem);
                if (account == null) account = getTagValue("Account", elem);
                String isin = getTagValue("isin", elem);
                if (isin == null) isin = getTagValue("Isin", elem);
                String qtyStr = getTagValue("eligibleQuantity", elem);
                if (qtyStr == null) qtyStr = getTagValue("EligibleQuantity", elem);
                if (qtyStr == null) qtyStr = getTagValue("quantity", elem);

                if (account != null && isin != null && qtyStr != null) {
                    BigDecimal qty = new BigDecimal(qtyStr.trim());
                    Position p = positionRepo.save(new Position(account.trim(), isin.trim(), qty, LocalDate.now(), "XML_UPLOAD"));
                    created.add(p);
                    parsedCount++;
                }
            }

            // Log bulk audit entry
            audit.record("POSITION", "BATCH-XML", "POSITIONS_XML_INGESTED", null,
                    String.format("Ingested %d positions from XML payload", parsedCount),
                    "Position XML Bulk Ingestion", "position-service");
            log.info("Ingested {} positions from XML by user {}", parsedCount, username);

        } catch (Exception e) {
            log.error("Failed to parse Position XML payload: {}", e.getMessage());
            throw new IllegalArgumentException("Invalid Position XML structure: " + e.getMessage());
        }

        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("parsedCount", parsedCount);
        res.put("positions", created);
        return res;
    }

    /**
     * Returns all active position records for a given security ISIN.
     */
    @Transactional(readOnly = true)
    public List<Position> getPositionsByIsin(String isin) {
        return positionRepo.findByIsinOrderByPositionDateDesc(isin);
    }

    /**
     * Returns all position records.
     */
    @Transactional(readOnly = true)
    public List<Position> getAllPositions() {
        return positionRepo.findAll();
    }

    /**
     * Utility helper for extracting XML element text content safely.
     */
    private String getTagValue(String tag, Element element) {
        NodeList nodeList = element.getElementsByTagName(tag);
        if (nodeList != null && nodeList.getLength() > 0) {
            return nodeList.item(0).getTextContent();
        }
        return null;
    }
}
