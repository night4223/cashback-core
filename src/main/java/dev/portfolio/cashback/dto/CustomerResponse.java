package dev.portfolio.cashback.dto;

import java.time.Instant;
import java.util.UUID;

public record CustomerResponse(UUID customerId, String fullName, String email, Instant createdAt) { }
