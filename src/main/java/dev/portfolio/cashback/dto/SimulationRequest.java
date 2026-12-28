package dev.portfolio.cashback.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SimulationRequest(
        @Min(1) @Max(50) int bots,
        @Min(1) @Max(20) int ordersPerBot,
        @NotNull @DecimalMin("1.00") @Digits(integer = 8, fraction = 2) BigDecimal minOrderAmount,
        @NotNull @DecimalMin("1.00") @Digits(integer = 8, fraction = 2) BigDecimal maxOrderAmount
) { }
