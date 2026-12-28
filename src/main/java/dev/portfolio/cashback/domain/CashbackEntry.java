package dev.portfolio.cashback.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cashback_entries")
public class CashbackEntry {
    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private CashbackWallet wallet;

    @OneToOne(optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private PurchaseOrder order;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "entry_type", nullable = false, length = 20)
    private String entryType;

    @Column(nullable = false, length = 180)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CashbackEntry() { }

    public CashbackEntry(CashbackWallet wallet, PurchaseOrder order, BigDecimal amount, String description) {
        this.id = UUID.randomUUID();
        this.wallet = wallet;
        this.order = order;
        this.amount = amount;
        this.entryType = "CREDIT";
        this.description = description;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public String getEntryType() { return entryType; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getOrderId() { return order.getId(); }
}
