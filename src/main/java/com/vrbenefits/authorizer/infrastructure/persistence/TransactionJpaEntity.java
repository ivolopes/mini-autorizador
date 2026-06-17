package com.vrbenefits.authorizer.infrastructure.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transactions")
public class TransactionJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_number", nullable = false, length = 16)
    private String cardNumber;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TransactionStatus status;

    @Column(name = "denial_reason", length = 30)
    private String denialReason;

    @Column(name = "balance_before", precision = 19, scale = 2)
    private BigDecimal balanceBefore;

    @Column(name = "balance_after", precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(name = "client_ip", nullable = false, length = 45)
    private String clientIp;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "idempotency_key", length = 255)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TransactionJpaEntity() {}

    private TransactionJpaEntity(Builder builder) {
        this.cardNumber    = builder.cardNumber;
        this.amount        = builder.amount;
        this.status        = builder.status;
        this.denialReason  = builder.denialReason;
        this.balanceBefore = builder.balanceBefore;
        this.balanceAfter  = builder.balanceAfter;
        this.clientIp      = builder.clientIp;
        this.userAgent     = builder.userAgent;
        this.idempotencyKey = builder.idempotencyKey;
        this.createdAt     = Instant.now();
    }

    public static Builder builder() { return new Builder(); }

    public Long getId()              { return id; }
    public String getCardNumber()    { return cardNumber; }
    public BigDecimal getAmount()    { return amount; }
    public TransactionStatus getStatus() { return status; }
    public String getDenialReason()  { return denialReason; }
    public BigDecimal getBalanceBefore() { return balanceBefore; }
    public BigDecimal getBalanceAfter()  { return balanceAfter; }
    public String getClientIp()      { return clientIp; }
    public String getUserAgent()     { return userAgent; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt()    { return createdAt; }

    public static final class Builder {
        private String cardNumber;
        private BigDecimal amount;
        private TransactionStatus status;
        private String denialReason;
        private BigDecimal balanceBefore;
        private BigDecimal balanceAfter;
        private String clientIp;
        private String userAgent;
        private String idempotencyKey;

        public Builder cardNumber(String v)      { this.cardNumber = v; return this; }
        public Builder amount(BigDecimal v)      { this.amount = v; return this; }
        public Builder status(TransactionStatus v) { this.status = v; return this; }
        public Builder denialReason(String v)    { this.denialReason = v; return this; }
        public Builder balanceBefore(BigDecimal v) { this.balanceBefore = v; return this; }
        public Builder balanceAfter(BigDecimal v)  { this.balanceAfter = v; return this; }
        public Builder clientIp(String v)        { this.clientIp = v; return this; }
        public Builder userAgent(String v)       { this.userAgent = v; return this; }
        public Builder idempotencyKey(String v)  { this.idempotencyKey = v; return this; }

        public TransactionJpaEntity build() { return new TransactionJpaEntity(this); }
    }
}
