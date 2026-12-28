package dev.portfolio.cashback.repository;

import dev.portfolio.cashback.domain.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<PurchaseOrder, UUID> {
    Optional<PurchaseOrder> findByCustomerIdAndIdempotencyKey(UUID customerId, String idempotencyKey);
}
