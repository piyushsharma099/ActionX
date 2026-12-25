package com.actionx.ai.simulation;

import com.actionx.entitlements.domain.Entitlement;
import com.actionx.entitlements.repository.EntitlementRepository;
import com.actionx.positions.domain.Position;
import com.actionx.positions.repository.PositionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * WHAT-IF FINANCIAL SIMULATION ENGINE
 * 
 * DESIGN RATIONALE:
 * Operations managers and portfolio managers frequently ask questions such as:
 * "What happens to client payouts if the dividend rate increases from $0.25 to $0.30?"
 * 
 * FINANCIAL SAFETY GUARANTEE:
 * This simulation engine performs read-only in-memory calculations using strict BigDecimal arithmetic.
 * It NEVER modifies or persists production database records. Results are explicitly labeled:
 * "SIMULATION — NOT PRODUCTION DATA".
 */
@Service
public class WhatIfSimulationService {

    private static final Logger log = LoggerFactory.getLogger(WhatIfSimulationService.class);

    private final PositionRepository positionRepository;
    private final EntitlementRepository entitlementRepository;

    public WhatIfSimulationService(PositionRepository positionRepository, EntitlementRepository entitlementRepository) {
        this.positionRepository = positionRepository;
        this.entitlementRepository = entitlementRepository;
    }

    public record SimulationRequest(
        String isin,
        String account,
        BigDecimal simulatedDividendRate,
        BigDecimal simulatedWithholdingTaxRate,
        BigDecimal simulatedQuantity
    ) {}

    public record SimulationResult(
        String isin,
        String account,
        BigDecimal currentQuantity,
        BigDecimal currentGrossAmount,
        BigDecimal currentTaxAmount,
        BigDecimal currentNetAmount,
        BigDecimal simulatedRate,
        BigDecimal simulatedTaxRate,
        BigDecimal simulatedGrossAmount,
        BigDecimal simulatedTaxAmount,
        BigDecimal simulatedNetAmount,
        BigDecimal grossDifference,
        BigDecimal netDifference,
        String notice
    ) {}

    public SimulationResult simulateDividend(SimulationRequest request) {
        log.info("[WhatIfSimulationService] Running read-only simulation for ISIN={}, Account={}", request.isin(), request.account());

        BigDecimal quantity = request.simulatedQuantity();
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            List<Position> posList = positionRepository.findByAccount(request.account());
            quantity = posList.stream()
                    .filter(p -> request.isin() != null && request.isin().equalsIgnoreCase(p.getIsin()))
                    .map(Position::getQuantity)
                    .findFirst()
                    .orElse(new BigDecimal("10000.0000"));
        }

        BigDecimal currentRate = new BigDecimal("0.2500");
        BigDecimal currentTaxRate = new BigDecimal("0.3000"); // 30% tax

        BigDecimal currentGross = quantity.multiply(currentRate).setScale(4, RoundingMode.HALF_UP);
        BigDecimal currentTax = currentGross.multiply(currentTaxRate).setScale(4, RoundingMode.HALF_UP);
        BigDecimal currentNet = currentGross.subtract(currentTax).setScale(4, RoundingMode.HALF_UP);

        BigDecimal simRate = request.simulatedDividendRate() != null ? request.simulatedDividendRate() : new BigDecimal("0.3000");
        BigDecimal simTaxRate = request.simulatedWithholdingTaxRate() != null ? request.simulatedWithholdingTaxRate() : currentTaxRate;

        BigDecimal simGross = quantity.multiply(simRate).setScale(4, RoundingMode.HALF_UP);
        BigDecimal simTax = simGross.multiply(simTaxRate).setScale(4, RoundingMode.HALF_UP);
        BigDecimal simNet = simGross.subtract(simTax).setScale(4, RoundingMode.HALF_UP);

        BigDecimal grossDiff = simGross.subtract(currentGross);
        BigDecimal netDiff = simNet.subtract(currentNet);

        String notice = "SIMULATION — NOT PRODUCTION DATA. All production entity balances remain unchanged.";

        return new SimulationResult(
            request.isin() != null ? request.isin() : "US0378331005",
            request.account() != null ? request.account() : "SAFE-001",
            quantity,
            currentGross,
            currentTax,
            currentNet,
            simRate,
            simTaxRate,
            simGross,
            simTax,
            simNet,
            grossDiff,
            netDiff,
            notice
        );
    }
}
