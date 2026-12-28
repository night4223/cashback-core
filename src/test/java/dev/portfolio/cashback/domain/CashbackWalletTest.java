package dev.portfolio.cashback.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class CashbackWalletTest {
    @Test
    void shouldAccumulateCreditsExactlyUsingBigDecimal() {
        var wallet = new CashbackWallet(new Customer("Teste", "wallet@example.local"));
        wallet.credit(new BigDecimal("0.10"));
        wallet.credit(new BigDecimal("0.20"));
        assertEquals(new BigDecimal("0.30"), wallet.getAvailableBalance());
    }

    @Test
    void shouldRejectZeroOrNegativeCredits() {
        var wallet = new CashbackWallet(new Customer("Teste", "wallet2@example.local"));
        assertThrows(IllegalArgumentException.class, () -> wallet.credit(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> wallet.credit(new BigDecimal("-1.00")));
    }
}
