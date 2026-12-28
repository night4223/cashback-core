package dev.portfolio.cashback.service;

import dev.portfolio.cashback.dto.CreateCustomerRequest;
import dev.portfolio.cashback.dto.CreateOrderRequest;
import dev.portfolio.cashback.dto.SimulationRequest;
import dev.portfolio.cashback.dto.SimulationResponse;
import dev.portfolio.cashback.exception.BusinessRuleException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class BotSimulationService {
    private final CustomerService customerService;
    private final OrderService orderService;
    private final Executor botExecutor;
    private final int maxBots;
    private final int maxOrdersPerBot;
    private final BigDecimal cashbackRate;

    public BotSimulationService(CustomerService customerService, OrderService orderService,
                                @Qualifier("botExecutor") Executor botExecutor,
                                @Value("${app.simulator.max-bots:50}") int maxBots,
                                @Value("${app.simulator.max-orders-per-bot:20}") int maxOrdersPerBot,
                                @Value("${app.cashback.rate:5.00}") BigDecimal cashbackRate) {
        this.customerService = customerService;
        this.orderService = orderService;
        this.botExecutor = botExecutor;
        this.maxBots = maxBots;
        this.maxOrdersPerBot = maxOrdersPerBot;
        this.cashbackRate = cashbackRate;
    }

    public SimulationResponse run(SimulationRequest request) {
        if (request.minOrderAmount().compareTo(request.maxOrderAmount()) > 0) {
            throw new BusinessRuleException("O valor mínimo não pode ser maior que o valor máximo.");
        }
        if (request.bots() > maxBots || request.ordersPerBot() > maxOrdersPerBot) {
            throw new BusinessRuleException("A simulação excede os limites configurados.");
        }

        UUID simulationId = UUID.randomUUID();
        List<CompletableFuture<BotResult>> tasks = new ArrayList<>();
        for (int botNumber = 1; botNumber <= request.bots(); botNumber++) {
            int currentBot = botNumber;
            tasks.add(CompletableFuture.supplyAsync(() -> runSingleBot(currentBot, request, simulationId), botExecutor));
        }

        int orders = 0;
        BigDecimal cashbackGenerated = BigDecimal.ZERO.setScale(2);
        for (CompletableFuture<BotResult> task : tasks) {
            BotResult result = task.join();
            orders += result.orders();
            cashbackGenerated = cashbackGenerated.add(result.cashback());
        }
        return new SimulationResponse(simulationId, request.bots(), orders,
                cashbackGenerated.setScale(2, RoundingMode.HALF_UP), Instant.now(),
                "SIMULAÇÃO LOCAL: usuários, pedidos e saldos são inteiramente fictícios.");
    }

    private BotResult runSingleBot(int botNumber, SimulationRequest request, UUID simulationId) {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        var customer = customerService.create(new CreateCustomerRequest(
                "Bot Demonstrativo " + botNumber,
                "bot-" + simulationId + "-" + botNumber + "-" + unique + "@cashback.local"));
        BigDecimal cashbackTotal = BigDecimal.ZERO.setScale(2);
        for (int orderNumber = 1; orderNumber <= request.ordersPerBot(); orderNumber++) {
            BigDecimal amount = randomAmount(request.minOrderAmount(), request.maxOrderAmount());
            var order = orderService.create(new CreateOrderRequest(customer.customerId(), amount,
                    "sim-" + simulationId + "-" + botNumber + "-" + orderNumber));
            cashbackTotal = cashbackTotal.add(order.cashbackAmount());
        }
        return new BotResult(request.ordersPerBot(), cashbackTotal);
    }

    private BigDecimal randomAmount(BigDecimal min, BigDecimal max) {
        long minCents = min.movePointRight(2).longValueExact();
        long maxCents = max.movePointRight(2).longValueExact();
        long cents = ThreadLocalRandom.current().nextLong(minCents, maxCents + 1);
        return BigDecimal.valueOf(cents, 2);
    }

    private record BotResult(int orders, BigDecimal cashback) { }
}
