package dev.portfolio.cashback.repository;

import dev.portfolio.cashback.domain.CashbackEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CashbackEntryRepository extends JpaRepository<CashbackEntry, UUID> {
    List<CashbackEntry> findTop100ByWalletCustomerIdOrderByCreatedAtDesc(UUID customerId);
}
