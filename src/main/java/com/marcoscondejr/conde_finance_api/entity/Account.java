package com.marcoscondejr.conde_finance_api.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Formula;

import java.math.BigDecimal;

@Entity
@Table(name = "account")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bank_id", nullable = false)
    private Bank bank;

    private BigDecimal initialBalance;

    private BigDecimal balance;

    @Formula("(select coalesce(sum(s.balance), 0) from savings s where s.account_id = id)")
    private BigDecimal savingsBalance;

    @Column(nullable = false)
    private boolean active = true;

    public boolean hasInsufficientBalance(BigDecimal amount) {
        return this.balance.compareTo(amount) < 0;
    }

}
