package dev.portfolio.cashback.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SimulationResponse(UUID simulationId, int botsCreated, int ordersCreated,
                                 BigDecimal cashbackGenerated, Instant completedAt,
                                 String disclaimer) { }
