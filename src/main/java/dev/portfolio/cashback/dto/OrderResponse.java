package dev.portfolio.cashback.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID orderId,
        UUID customerId,
        BigDecimal orderAmount,
        BigDecimal cashbackRatePercent,
        BigDecimal cashbackAmount,
        String status,
        boolean replayedRequest,
        Instant createdAt,
        String currencyLabel
) { }
