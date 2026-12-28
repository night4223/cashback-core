package dev.portfolio.cashback.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateOrderRequest(
        @NotNull UUID customerId,
        @NotNull @DecimalMin(value = "0.01", message = "O valor do pedido deve ser maior que zero.")
        @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 120) String idempotencyKey
) { }
