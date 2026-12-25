package com.actionx.ai.simulation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai/simulate")
public class SimulationController {

    private static final Logger log = LoggerFactory.getLogger(SimulationController.class);

    private final WhatIfSimulationService simulationService;

    public SimulationController(WhatIfSimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('AI_USE') or hasRole('ADMIN') or hasRole('CA_OPERATOR') or hasRole('CA_SUPERVISOR')")
    public WhatIfSimulationService.SimulationResult simulate(@RequestBody WhatIfSimulationService.SimulationRequest request) {
        log.info("[SimulationController] Received simulation request for ISIN={}", request.isin());
        return simulationService.simulateDividend(request);
    }
}
