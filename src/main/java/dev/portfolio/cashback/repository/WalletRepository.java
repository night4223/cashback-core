package dev.portfolio.cashback.repository;

import dev.portfolio.cashback.domain.CashbackWallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<CashbackWallet, UUID> {
    Optional<CashbackWallet> findByCustomerId(UUID customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from CashbackWallet w where w.customer.id = :customerId")
    Optional<CashbackWallet> findByCustomerIdForUpdate(@Param("customerId") UUID customerId);
}
