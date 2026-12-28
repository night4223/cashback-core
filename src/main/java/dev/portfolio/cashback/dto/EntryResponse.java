package dev.portfolio.cashback.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EntryResponse(UUID entryId, UUID orderId, String type, BigDecimal amount,
                            String description, Instant createdAt) { }
