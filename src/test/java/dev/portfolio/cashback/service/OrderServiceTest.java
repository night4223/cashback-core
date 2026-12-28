package dev.portfolio.cashback.service;

import dev.portfolio.cashback.domain.CashbackWallet;
import dev.portfolio.cashback.domain.Customer;
import dev.portfolio.cashback.domain.PurchaseOrder;
import dev.portfolio.cashback.dto.CreateOrderRequest;
import dev.portfolio.cashback.exception.BusinessRuleException;
import dev.portfolio.cashback.exception.IdempotencyConflictException;
import dev.portfolio.cashback.repository.CashbackEntryRepository;
import dev.portfolio.cashback.repository.CustomerRepository;
import dev.portfolio.cashback.repository.OrderRepository;
import dev.portfolio.cashback.repository.OutboxRepository;
import dev.portfolio.cashback.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock CustomerRepository customerRepository;
    @Mock WalletRepository walletRepository;
    @Mock OrderRepository orderRepository;
    @Mock CashbackEntryRepository entryRepository;
    @Mock OutboxRepository outboxRepository;

    private OrderService orderService;
    private Customer customer;
    private CashbackWallet wallet;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(customerRepository, walletRepository, orderRepository,
                entryRepository, outboxRepository, new BigDecimal("5.00"));
        customer = new Customer("Pessoa de Teste", "teste@example.local");
        wallet = new CashbackWallet(customer);
    }

    @Test
    void shouldRejectNegativeOrderAmount() {
        var request = new CreateOrderRequest(customer.getId(), new BigDecimal("-10.00"), "negative-1");
        assertThrows(BusinessRuleException.class, () -> orderService.create(request));
        verifyNoInteractions(customerRepository, walletRepository, orderRepository, entryRepository, outboxRepository);
    }

    @Test
    void shouldRejectZeroOrderAmount() {
        var request = new CreateOrderRequest(customer.getId(), new BigDecimal("0.00"), "zero-1");
        assertThrows(BusinessRuleException.class, () -> orderService.create(request));
        verifyNoInteractions(customerRepository, walletRepository, orderRepository, entryRepository, outboxRepository);
    }

    @Test
    void shouldRejectAmountWithMoreThanTwoDecimalPlaces() {
        var request = new CreateOrderRequest(customer.getId(), new BigDecimal("10.999"), "scale-1");
        assertThrows(BusinessRuleException.class, () -> orderService.create(request));
        verifyNoInteractions(customerRepository, walletRepository, orderRepository, entryRepository, outboxRepository);
    }

    @Test
    void shouldCalculateFivePercentAndCreditWallet() {
        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(orderRepository.findByCustomerIdAndIdempotencyKey(customer.getId(), "order-123"))
                .thenReturn(Optional.empty());
        when(walletRepository.findByCustomerIdForUpdate(customer.getId())).thenReturn(Optional.of(wallet));
        when(orderRepository.save(any(PurchaseOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = orderService.create(new CreateOrderRequest(customer.getId(),
                new BigDecimal("100.00"), "order-123"));

        assertEquals(new BigDecimal("5.00"), response.cashbackAmount());
        assertEquals(new BigDecimal("5.00"), wallet.getAvailableBalance());
        assertEquals(new BigDecimal("5.00"), wallet.getTotalEarned());
        verify(entryRepository).save(any());
        verify(outboxRepository).save(any());
    }

    @Test
    void shouldReturnOriginalOrderWhenSameIdempotencyKeyIsRepeated() {
        PurchaseOrder previous = new PurchaseOrder(customer, new BigDecimal("80.00"),
                new BigDecimal("5.00"), new BigDecimal("4.00"), "same-key");
        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(walletRepository.findByCustomerIdForUpdate(customer.getId())).thenReturn(Optional.of(wallet));
        when(orderRepository.findByCustomerIdAndIdempotencyKey(customer.getId(), "same-key"))
                .thenReturn(Optional.of(previous));

        var response = orderService.create(new CreateOrderRequest(customer.getId(),
                new BigDecimal("80.00"), "same-key"));

        assertTrue(response.replayedRequest());
        assertEquals(new BigDecimal("4.00"), response.cashbackAmount());
        verify(walletRepository).findByCustomerIdForUpdate(customer.getId());
        verifyNoInteractions(entryRepository, outboxRepository);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldRejectReusingIdempotencyKeyWithDifferentAmount() {
        PurchaseOrder previous = new PurchaseOrder(customer, new BigDecimal("80.00"),
                new BigDecimal("5.00"), new BigDecimal("4.00"), "same-key");
        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(walletRepository.findByCustomerIdForUpdate(customer.getId())).thenReturn(Optional.of(wallet));
        when(orderRepository.findByCustomerIdAndIdempotencyKey(customer.getId(), "same-key"))
                .thenReturn(Optional.of(previous));

        assertThrows(IdempotencyConflictException.class, () -> orderService.create(
                new CreateOrderRequest(customer.getId(), new BigDecimal("90.00"), "same-key")));
        verify(walletRepository).findByCustomerIdForUpdate(customer.getId());
        verifyNoInteractions(entryRepository, outboxRepository);
    }
}
