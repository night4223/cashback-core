package dev.portfolio.cashback.controller;

import dev.portfolio.cashback.dto.SimulationRequest;
import dev.portfolio.cashback.dto.SimulationResponse;
import dev.portfolio.cashback.exception.UnauthorizedSimulationException;
import dev.portfolio.cashback.service.BotSimulationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/api/v1/demo/simulations")
public class SimulationController {
    private final BotSimulationService simulationService;
    private final String expectedToken;

    public SimulationController(BotSimulationService simulationService,
                                @Value("${app.simulator.token}") String expectedToken) {
        this.simulationService = simulationService;
        this.expectedToken = expectedToken;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SimulationResponse run(@RequestHeader(name = "X-Simulator-Token", required = false) String token,
                                  @Valid @RequestBody SimulationRequest request) {
        if (token == null || !MessageDigest.isEqual(expectedToken.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8))) {
            throw new UnauthorizedSimulationException("Token de simulação inválido ou ausente.");
        }
        return simulationService.run(request);
    }
}
