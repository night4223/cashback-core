package dev.portfolio.cashback.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "cashback_wallets")
public class CashbackWallet {
    @Id
    private UUID id;

    @OneToOne(optional = false)
    @JoinColumn(name = "customer_id", nullable = false, unique = true)
    private Customer customer;

    @Column(name = "available_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal availableBalance;

    @Column(name = "total_earned", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalEarned;

    @Version
    private long version;

    protected CashbackWallet() { }

    public CashbackWallet(Customer customer) {
        this.id = UUID.randomUUID();
        this.customer = customer;
        this.availableBalance = new BigDecimal("0.00");
        this.totalEarned = new BigDecimal("0.00");
    }

    public void credit(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("O crédito deve ser maior que zero.");
        }
        this.availableBalance = this.availableBalance.add(amount);
        this.totalEarned = this.totalEarned.add(amount);
    }

    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public BigDecimal getTotalEarned() { return totalEarned; }
}
