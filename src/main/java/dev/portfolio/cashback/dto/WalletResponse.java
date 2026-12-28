package dev.portfolio.cashback.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record WalletResponse(
        UUID customerId,
        BigDecimal availableBalance,
        BigDecimal totalEarned,
        String currencyLabel,
        String disclaimer
) { }
