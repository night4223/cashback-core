package dev.portfolio.cashback.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "purchase_orders", uniqueConstraints =
        @UniqueConstraint(name = "uk_order_customer_idempotency", columnNames = {"customer_id", "idempotency_key"}))
public class PurchaseOrder {
    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "cashback_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal cashbackRate;

    @Column(name = "cashback_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal cashbackAmount;

    @Column(name = "idempotency_key", nullable = false, length = 120)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PurchaseOrder() { }

    public PurchaseOrder(Customer customer, BigDecimal amount, BigDecimal cashbackRate,
                         BigDecimal cashbackAmount, String idempotencyKey) {
        this.id = UUID.randomUUID();
        this.customer = customer;
        this.amount = amount;
        this.cashbackRate = cashbackRate;
        this.cashbackAmount = cashbackAmount;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getCashbackRate() { return cashbackRate; }
    public BigDecimal getCashbackAmount() { return cashbackAmount; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
}
