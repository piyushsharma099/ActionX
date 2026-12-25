package com.actionx.ai.simulation;

import com.actionx.entitlements.repository.EntitlementRepository;
import com.actionx.positions.repository.PositionRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class WhatIfSimulationTest {

    private PositionRepository positionRepository;
    private EntitlementRepository entitlementRepository;
    private WhatIfSimulationService simulationService;

    @BeforeEach
    void setUp() {
        positionRepository = Mockito.mock(PositionRepository.class);
        entitlementRepository = Mockito.mock(EntitlementRepository.class);
        simulationService = new WhatIfSimulationService(positionRepository, entitlementRepository);
    }

    @Test
    void testWhatIfSimulationCalculations() {
        WhatIfSimulationService.SimulationRequest request = new WhatIfSimulationService.SimulationRequest(
            "US0378331005", "SAFE-001", new BigDecimal("0.3000"), new BigDecimal("0.3000"), new BigDecimal("10000.0000")
        );

        WhatIfSimulationService.SimulationResult result = simulationService.simulateDividend(request);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(new BigDecimal("10000.0000"), result.currentQuantity());
        Assertions.assertEquals(new BigDecimal("2500.0000"), result.currentGrossAmount());
        Assertions.assertEquals(new BigDecimal("3000.0000"), result.simulatedGrossAmount());
        Assertions.assertEquals(new BigDecimal("500.0000"), result.grossDifference());
        Assertions.assertTrue(result.notice().contains("SIMULATION — NOT PRODUCTION DATA"));
    }
}
