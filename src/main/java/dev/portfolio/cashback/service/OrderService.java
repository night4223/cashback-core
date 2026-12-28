package dev.portfolio.cashback.service;

import dev.portfolio.cashback.config.RabbitConfig;
import dev.portfolio.cashback.domain.CashbackEntry;
import dev.portfolio.cashback.domain.CashbackWallet;
import dev.portfolio.cashback.domain.Customer;
import dev.portfolio.cashback.domain.OutboxEvent;
import dev.portfolio.cashback.domain.PurchaseOrder;
import dev.portfolio.cashback.dto.CreateOrderRequest;
import dev.portfolio.cashback.dto.OrderResponse;
import dev.portfolio.cashback.exception.BusinessRuleException;
import dev.portfolio.cashback.exception.IdempotencyConflictException;
import dev.portfolio.cashback.exception.ResourceNotFoundException;
import dev.portfolio.cashback.repository.CashbackEntryRepository;
import dev.portfolio.cashback.repository.CustomerRepository;
import dev.portfolio.cashback.repository.OrderRepository;
import dev.portfolio.cashback.repository.OutboxRepository;
import dev.portfolio.cashback.repository.WalletRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class OrderService {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private final CustomerRepository customerRepository;
    private final WalletRepository walletRepository;
    private final OrderRepository orderRepository;
    private final CashbackEntryRepository entryRepository;
    private final OutboxRepository outboxRepository;
    private final BigDecimal cashbackRate;

    public OrderService(CustomerRepository customerRepository, WalletRepository walletRepository,
                        OrderRepository orderRepository, CashbackEntryRepository entryRepository,
                        OutboxRepository outboxRepository,
                        @Value("${app.cashback.rate:5.00}") BigDecimal cashbackRate) {
        this.customerRepository = customerRepository;
        this.walletRepository = walletRepository;
        this.orderRepository = orderRepository;
        this.entryRepository = entryRepository;
        this.outboxRepository = outboxRepository;
        if (cashbackRate.signum() < 0 || cashbackRate.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalStateException("CASHBACK_RATE deve estar entre 0 e 100.");
        }
        this.cashbackRate = cashbackRate.setScale(2, RoundingMode.UNNECESSARY);
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        validateAmount(request.amount());
        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw new BusinessRuleException("A chave de idempotência é obrigatória.");
        }

        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));

        // O bloqueio vem antes da consulta da chave: duas chamadas simultâneas do mesmo cliente
        // são serializadas e a segunda consegue reaproveitar o primeiro pedido já confirmado.
        CashbackWallet wallet = walletRepository.findByCustomerIdForUpdate(customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Carteira do cliente não encontrada."));
        String normalizedKey = request.idempotencyKey().trim();
        var previous = orderRepository.findByCustomerIdAndIdempotencyKey(customer.getId(), normalizedKey);
        if (previous.isPresent()) {
            PurchaseOrder existing = previous.get();
            if (existing.getAmount().compareTo(request.amount()) != 0) {
                throw new IdempotencyConflictException("Esta chave de idempotência já foi usada com outro valor.");
            }
            return toResponse(existing, true);
        }

        BigDecimal cashbackAmount = request.amount().multiply(cashbackRate)
                .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
        PurchaseOrder order = orderRepository.save(new PurchaseOrder(customer, request.amount(), cashbackRate,
                cashbackAmount, normalizedKey));

        if (cashbackAmount.signum() > 0) {
            wallet.credit(cashbackAmount);
            entryRepository.save(new CashbackEntry(wallet, order, cashbackAmount,
                    "Cashback fictício do pedido " + order.getId()));
            outboxRepository.save(new OutboxEvent(order.getId(), "CASHBACK_EARNED",
                    RabbitConfig.ROUTING_KEY, notificationPayload(order, cashbackAmount)));
        }
        return toResponse(order, false);
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.scale() > 2 || amount.signum() <= 0) {
            throw new BusinessRuleException("O valor do pedido deve ser positivo e ter no máximo duas casas decimais.");
        }
    }

    private String notificationPayload(PurchaseOrder order, BigDecimal cashback) {
        return "{\"eventId\":\"" + UUID.randomUUID() + "\","
                + "\"eventType\":\"CASHBACK_EARNED\","
                + "\"customerId\":\"" + order.getCustomer().getId() + "\","
                + "\"orderId\":\"" + order.getId() + "\","
                + "\"cashbackAmount\":\"" + cashback.toPlainString() + "\","
                + "\"currency\":\"BRL-DEMO\","
                + "\"notice\":\"SIMULATED_VALUE_ONLY\"}";
    }

    private OrderResponse toResponse(PurchaseOrder order, boolean replayed) {
        return new OrderResponse(order.getId(), order.getCustomer().getId(), order.getAmount(),
                order.getCashbackRate(), order.getCashbackAmount(), "CONFIRMED", replayed,
                order.getCreatedAt(), "BRL-DEMO (valor fictício)");
    }
}
